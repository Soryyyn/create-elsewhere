package io.github.soryyyn.elsewhere.gametest;

import com.mojang.blaze3d.vertex.PoseStack;
import java.io.File;
import java.io.IOException;
import java.io.Writer;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.SharedConstants;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.LayerDefinitions;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.AnimationState;
import org.joml.Vector3f;

/**
 * Writes entity models as Minecraft builds and poses them, as JSON, for {@code tools/entity_preview.py}: it runs the
 * game's own model code (the layer definitions and the model's {@code setupAnim}) without starting the game. Run it
 * through Gradle: {@code bash gradlew -q exportEntityModel --args="..."}.
 *
 * <pre>
 * --list                              every vanilla model layer, one a line
 * --layer minecraft:bee#main          a vanilla model layer ("#main" may be left out)
 * --definition a.b.SomeModel#method   a model layer from code: a static method giving the LayerDefinition
 * --model a.b.SomeModel               the model class that poses it (found from the layer's name if left out)
 * --frames 40 --fps 20                how many poses to write, how many a second
 * --walk 0.8                          how fast it walks (the walk animation's speed, 0 to 1)
 * --set field=value                   a field of the render state, every frame (e.g. isAngry=true)
 * --start field                       an AnimationState of the render state to run (e.g. idleAnimationState)
 * --out file.json                     where to write it (else printed)
 * </pre>
 *
 * The JSON: {layer, model, state, frames: [[[[nx, ny, nz], [x, y, z, u, v] x4] for each face] for each frame]}: the
 * face's normal, then its corners in blocks (model space as the renderer gets it: y down, the feet at y 1.5) with
 * u, v from 0 to 1 of the texture.
 */
public final class EntityModelExport {
    private static final Field CUBES = field("cubes"), CHILDREN = field("children");

    private EntityModelExport() {
    }

    public static void main(String[] args) throws Exception {
        List<String> layers = new ArrayList<>(), sets = new ArrayList<>(), starts = new ArrayList<>();
        String definition = null, modelName = null, out = null;
        int frames = 1;
        float fps = 20, walk = 0;
        boolean list = false;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--list" -> list = true;
                case "--layer" -> layers.add(args[++i]);
                case "--definition" -> definition = args[++i];
                case "--model" -> modelName = args[++i];
                case "--frames" -> frames = Integer.parseInt(args[++i]);
                case "--fps" -> fps = Float.parseFloat(args[++i]);
                case "--walk" -> walk = Float.parseFloat(args[++i]);
                case "--set" -> sets.add(args[++i]);
                case "--start" -> starts.add(args[++i]);
                case "--out" -> out = args[++i];
                default -> throw new IllegalArgumentException("unknown option " + args[i]);
            }
        }
        // the game sends what is printed through its log once it is started: keep the plain output
        java.io.PrintStream stdout = System.out;
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        Map<ModelLayerLocation, LayerDefinition> roots = LayerDefinitions.createRoots();
        if (list) {
            roots.keySet().stream().map(ModelLayerLocation::toString).sorted().forEach(stdout::println);
            return;
        }

        String name;
        LayerDefinition layer;
        if (definition != null) {
            name = definition;
            layer = fromCode(definition);
        } else if (layers.size() == 1) {
            name = layers.getFirst().contains("#") ? layers.getFirst() : layers.getFirst() + "#main";
            String wanted = name.contains(":") ? name : "minecraft:" + name;
            layer = roots.entrySet().stream().filter(e -> e.getKey().toString().equals(wanted)).map(Map.Entry::getValue)
                .findFirst().orElseThrow(() -> new IllegalArgumentException("no model layer " + wanted
                    + " (--list shows them all)"));
            name = wanted;
        } else
            throw new IllegalArgumentException("give one --layer or a --definition");

        ModelPart root = layer.bakeRoot();
        Class<?> modelClass = modelName != null ? Class.forName(modelName)
            : definition != null ? Class.forName(definition.split("#")[0]) : guessModel(name);
        Model<Object> model = modelClass == null ? null : model(modelClass, root);
        if (modelClass != null && model == null)
            System.err.println(modelClass.getName() + " can't be made from a ModelPart: drawn standing still");
        if (modelClass == null)
            System.err.println("no model class found for " + name + ": drawn standing still (--model names one)");
        Object state = model == null ? null : state(model.getClass());
        if (state != null) {
            for (String start : starts) {
                Field f = find(state.getClass(), start);
                if (f == null || !AnimationState.class.isAssignableFrom(f.getType()))
                    throw new IllegalArgumentException("no AnimationState " + start + " in " + state.getClass());
                ((AnimationState) f.get(state)).start(0);
            }
        }

        StringBuilder json = new StringBuilder();
        json.append("{\"layer\":\"").append(name).append("\",\"model\":\"")
            .append(model == null ? "" : model.getClass().getName()).append("\",\"state\":\"")
            .append(state == null ? "" : state.getClass().getName()).append("\",\"frames\":[");
        for (int frame = 0; frame < frames; frame++) {
            float age = frame * 20 / fps;
            if (model != null && state != null) {
                model.resetPose();
                if (state instanceof EntityRenderState entity)
                    entity.ageInTicks = age;
                if (state instanceof LivingEntityRenderState living) {
                    living.walkAnimationPos = age * walk;
                    living.walkAnimationSpeed = walk;
                }
                for (String set : sets)
                    set(state, set);
                model.setupAnim(state);
            }
            List<float[][]> faces = new ArrayList<>();
            visit(model != null ? model.root() : root, new PoseStack(), faces);
            json.append(frame == 0 ? "[" : ",[");
            for (int i = 0; i < faces.size(); i++) {
                json.append(i == 0 ? "[" : ",[");
                float[][] face = faces.get(i);
                // the normal first, then the corners
                for (int k = 0; k < face.length; k++) {
                    float[] values = face[(k + face.length - 1) % face.length];
                    json.append(k == 0 ? "[" : ",[");
                    for (int c = 0; c < values.length; c++)
                        json.append(c == 0 ? "" : ",").append(String.format(Locale.ROOT, "%.5f", values[c]));
                    json.append(']');
                }
                json.append(']');
            }
            json.append(']');
        }
        json.append("]}");
        if (out == null)
            stdout.println(json);
        else
            try (Writer writer = Files.newBufferedWriter(Path.of(out), StandardCharsets.UTF_8)) {
                writer.write(json.toString());
            }
    }

    /** Every face of {@code part} and the parts in it, where the game draws them: as {@link ModelPart#render} does. */
    @SuppressWarnings("unchecked")
    private static void visit(ModelPart part, PoseStack stack, List<float[][]> faces) throws IllegalAccessException {
        if (!part.visible)
            return;
        List<ModelPart.Cube> cubes = (List<ModelPart.Cube>) CUBES.get(part);
        Map<String, ModelPart> children = (Map<String, ModelPart>) CHILDREN.get(part);
        if (cubes.isEmpty() && children.isEmpty())
            return;
        stack.pushPose();
        part.translateAndRotate(stack);
        if (!part.skipDraw)
            for (ModelPart.Cube cube : cubes)
                for (ModelPart.Polygon polygon : cube.polygons) {
                    ModelPart.Vertex[] vertices = polygon.vertices();
                    float[][] face = new float[vertices.length + 1][];
                    Vector3f n = stack.last().transformNormal(polygon.normal(), new Vector3f());
                    face[vertices.length] = new float[]{n.x, n.y, n.z};
                    for (int i = 0; i < vertices.length; i++) {
                        ModelPart.Vertex v = vertices[i];
                        Vector3f p = stack.last().pose().transformPosition(v.worldX(), v.worldY(), v.worldZ(),
                            new Vector3f());
                        face[i] = new float[]{p.x, p.y, p.z, v.u(), v.v()};
                    }
                    faces.add(face);
                }
        for (ModelPart child : children.values())
            visit(child, stack, faces);
        stack.popPose();
    }

    private static LayerDefinition fromCode(String definition) throws ReflectiveOperationException {
        String[] parts = definition.split("#");
        Class<?> owner = Class.forName(parts[0]);
        String method = parts.length > 1 ? parts[1] : "createBodyLayer";
        for (Method m : owner.getDeclaredMethods()) {
            if (!m.getName().equals(method) || !Modifier.isStatic(m.getModifiers())
                || !LayerDefinition.class.isAssignableFrom(m.getReturnType()))
                continue;
            m.setAccessible(true);
            if (m.getParameterCount() == 0)
                return (LayerDefinition) m.invoke(null);
            if (m.getParameterCount() == 1 && m.getParameterTypes()[0] == CubeDeformation.class)
                return (LayerDefinition) m.invoke(null, CubeDeformation.NONE);
        }
        throw new IllegalArgumentException("no static LayerDefinition " + method + "() in " + owner.getName());
    }

    @SuppressWarnings("unchecked")
    private static Model<Object> model(Class<?> type, ModelPart root) {
        if (!Model.class.isAssignableFrom(type) || Modifier.isAbstract(type.getModifiers()))
            return null;
        try {
            Constructor<?> constructor = type.getDeclaredConstructor(ModelPart.class);
            constructor.setAccessible(true);
            return (Model<Object>) constructor.newInstance(root);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    /** A new render state of the kind {@code model} poses from: the type it is an {@link EntityModel} of. */
    private static Object state(Class<?> model) {
        for (Class<?> type = model; type != null && type != Object.class; type = type.getSuperclass()) {
            Type parent = type.getGenericSuperclass();
            Type argument = parent instanceof ParameterizedType generic && generic.getRawType() instanceof Class<?> raw
                && Model.class.isAssignableFrom(raw) ? generic.getActualTypeArguments()[0] : null;
            // ZombieModel<S extends ZombieRenderState> extends HumanoidModel<S>: the bound is the state it poses from
            if (argument instanceof java.lang.reflect.TypeVariable<?> variable
                && variable.getBounds()[0] instanceof Class<?> bound)
                argument = bound;
            if (argument instanceof Class<?> s) {
                try {
                    Constructor<?> constructor = s.getDeclaredConstructor();
                    constructor.setAccessible(true);
                    return constructor.newInstance();
                } catch (ReflectiveOperationException e) {
                    System.err.println("can't make a " + s.getName() + ": drawn standing still");
                    return null;
                }
            }
        }
        return null;
    }

    /**
     * The model class for a vanilla layer, from its name: {@code minecraft:bee#main} is drawn by
     * {@code AdultBeeModel}, {@code minecraft:bee_baby#main} by {@code BabyBeeModel}, {@code minecraft:cow#main} by
     * {@code CowModel}.
     */
    private static Class<?> guessModel(String layer) throws IOException, URISyntaxException {
        String key = layer.substring(layer.indexOf(':') + 1).split("#")[0].replace("_", "").toLowerCase(Locale.ROOT);
        boolean baby = key.contains("baby");
        String plain = key.replace("baby", "");
        List<String> wanted = baby ? List.of(key, "baby" + plain, plain + "baby", plain)
            : List.of(key, "adult" + key);
        File jar = new File(LayerDefinitions.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        List<String> names = new ArrayList<>();
        if (jar.isDirectory())
            try (Stream<Path> files = Files.walk(jar.toPath())) {
                files.map(p -> jar.toPath().relativize(p).toString()).forEach(names::add);
            }
        else
            try (ZipFile zip = new ZipFile(jar)) {
                for (Enumeration<? extends ZipEntry> e = zip.entries(); e.hasMoreElements(); )
                    names.add(e.nextElement().getName());
            }
        for (String want : wanted)
            for (String entry : names) {
                if (!entry.startsWith("net/minecraft/client/model/") || !entry.endsWith("Model.class")
                    || entry.contains("$"))
                    continue;
                String simple = entry.substring(entry.lastIndexOf('/') + 1, entry.length() - "Model.class".length());
                if (!simple.toLowerCase(Locale.ROOT).equals(want))
                    continue;
                try {
                    Class<?> type = Class.forName(entry.replace('/', '.').replace(".class", ""));
                    if (EntityModel.class.isAssignableFrom(type) && !Modifier.isAbstract(type.getModifiers()))
                        return type;
                } catch (ClassNotFoundException | LinkageError ignored) {
                }
            }
        return null;
    }

    private static void set(Object state, String assignment) throws IllegalAccessException {
        String[] kv = assignment.split("=", 2);
        Field f = find(state.getClass(), kv[0]);
        if (f == null)
            throw new IllegalArgumentException("no field " + kv[0] + " in " + state.getClass().getName());
        Class<?> t = f.getType();
        String v = kv.length > 1 ? kv[1] : "true";
        if (t == float.class)
            f.setFloat(state, Float.parseFloat(v));
        else if (t == double.class)
            f.setDouble(state, Double.parseDouble(v));
        else if (t == int.class)
            f.setInt(state, Integer.parseInt(v));
        else if (t == boolean.class)
            f.setBoolean(state, Boolean.parseBoolean(v));
        else if (t.isEnum())
            f.set(state, enumValue(t, v));
        else
            throw new IllegalArgumentException(kv[0] + " is a " + t.getName() + ": only numbers, true/false, enums");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object enumValue(Class<?> type, String name) {
        return Enum.valueOf((Class) type, name.toUpperCase(Locale.ROOT));
    }

    private static Field find(Class<?> type, String name) {
        for (Class<?> c = type; c != null; c = c.getSuperclass())
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
            }
        return null;
    }

    private static Field field(String name) {
        try {
            Field f = ModelPart.class.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (NoSuchFieldException e) {
            throw new IllegalStateException(e);
        }
    }
}
