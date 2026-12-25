package io.github.soryyyn.elsewhere.client.depths;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.Depth;
import io.github.soryyyn.elsewhere.depths.DepthLight;
import io.github.soryyyn.elsewhere.depths.dome.Domes;
import io.github.soryyyn.elsewhere.depths.dome.Domes.Dome;
import io.github.soryyyn.elsewhere.depths.dome.VoidDomeBlockEntity;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

/**
 * The banks of mist over the depths, made like Minecraft's clouds: hills of plain cells, drawn with what is solid, and thin wisps that
 * drift over them. Who sinks into one sees less and less far, by the game's own fog, and so never sees that it is hollow.
 */
public final class VoidMist {
    /** Blocks a cell is wide, cells until the hills start over, blocks a step of a hill is high, and how many steps there are. */
    private static final int CELL = 8, TILE = 256, STEP = 4, STEPS = 3;
    /**
     * How far the lowest hills stand over the middle of their bank, and the wisps. Not whole blocks, like Minecraft's clouds at 192.33: at the
     * height of a block's top the two flicker through each other.
     */
    private static final float FLOOR = 2.4f, WISPS = 13.4f;
    /** From how far over the hills the mist closes in. */
    private static final float CLOSES = 13;
    /** How far from the highest hills on what is past them is drawn: so far that it is loaded before one is through. */
    private static final float AHEAD = 16;
    /** How far one sees in it. */
    private static final float SIGHT = 9;
    /** Blocks a tick. */
    private static final double DRIFT = 0.015;
    /** A cell is one byte in the buffer of the faces. */
    private static final int MOST_CELLS = 125, FACE = 4;
    /** The one face that is no side of a cell: the mist beyond the hills. */
    private static final int FLAT = 0;

    /** The mist reaches this much farther than the blocks one sees, and melts into the sky there. Its hills end sooner: from there it is flat. */
    private static final float BEYOND = 2.6f, HILLY = 1.5f;
    /** The hills end at whole steps of this many cells: how far one sees changes all the time, and each step builds them anew. */
    private static final int RINGS = 4;

    /** Its hills from the lowest to the highest, what is in it, and what hangs under it, from where light comes through to the lowest. */
    private record Bank(int y, int low, int high, int inside, int thin, int thick) {
    }

    private static final List<Bank> BANKS = List.of(new Bank(DepthLight.FEET, 0x09080F, 0x2C2739, 0x07060B, 0x2C4D70, 0x0B1C2E),
        new Bank(Depth.LIGHTLESS.top, 0x03070D, 0x0E2036, 0x020508, 0x1B122E, 0x07040D), new Bank(Depth.EVENT_HORIZON.top, 0x050308, 0x170F26, 0x030204, 0x4E0B25, 0x14030C));

    /** So many of the bubbles joined to the one the eye is in keep the mist out, the nearest ones. The same number is in {@code mist.glsl}. */
    private static final int BUBBLES = 8;
    /** One sees as far in the mist as from the middle of the widest bubble, however many are joined: farther off its hills would look hollow. */
    private static final float CLEAREST = VoidDomeBlockEntity.SMALLEST + 256f / VoidDomeBlockEntity.RPM_PER_BLOCK;

    private static final RenderPipeline HILLS = pipeline("void_mist", DepthStencilState.DEFAULT);
    private static final RenderPipeline WISP = pipeline("void_mist_wisps", new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), false));
    private static final int INFO = new Std140SizeCalculator().putVec4().get() * (5 + BUBBLES);

    private static final List<Sheet> SHEETS = BANKS.stream().flatMap(bank -> Stream.of(new Sheet(bank, false), new Sheet(bank, true))).toList();
    private static byte @Nullable [][] hills;
    /** How far a Pressure Wind has carried the mist, in blocks, now and a tick ago. */
    private static double blownX, blownZ, blownXBefore, blownZBefore;
    /** How deep in the mist the eye is, from 0 to 1, and how far it sees. */
    private static float close, sight;

    private VoidMist() {
    }

    private static RenderPipeline pipeline(String name, DepthStencilState depth) {
        return RenderPipelines.register(RenderPipeline.builder().withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS).withBindGroupLayout(BindGroupLayouts.FOG)
            .withBindGroupLayout(BindGroupLayout.builder().withUniform("MistInfo", UniformType.UNIFORM_BUFFER)
                .withUniform("MistFaces", UniformType.TEXEL_BUFFER, GpuFormat.RGBA8_SINT).build())
            .withLocation(CreateElsewhere.asResource("pipeline/" + name))
            .withVertexShader(CreateElsewhere.asResource("core/void_mist")).withFragmentShader(CreateElsewhere.asResource("core/void_mist"))
            .withShaderDefine("CELL", (float) CELL).withPrimitiveTopology(PrimitiveTopology.QUADS).withDepthStencilState(depth)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT)).build());
    }

    /** Registers the shaders: called once, before they load. */
    public static void init() {
    }

    /** A Pressure Wind carries the mist along: a block a tick in a gust. Called every tick. */
    public static void blow(Vec3 wind) {
        blownXBefore = blownX;
        blownZBefore = blownZ;
        blownX += wind.x;
        blownZ += wind.z;
    }

    private static boolean isHere() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && level.dimension() == Level.END;
    }

    /** How deep in the mist the eye is, from 0 to 1. */
    public static float closeness() {
        return isHere() ? close : 0;
    }

    /** Draws the fog in where one is in the mist, but not into the bubble of a dome. */
    public static void closeIn(FogData fog, Vec3 camera, float renderDistance) {
        close = 0;
        sight = fog.environmentalEnd;
        if (!isHere())
            return;
        Bank bank = BANKS.stream().min((a, b) -> Double.compare(Math.abs(camera.y - a.y), Math.abs(camera.y - b.y))).orElseThrow();
        float up = (float) (camera.y - bank.y);
        Vec3 moved = moved(Minecraft.getInstance().level.getGameTime(), Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false), false);
        float over = Math.abs(up) - FLOOR - STEP * height(hills()[up > 0 ? 0 : 1], (camera.x - moved.x) / CELL, (camera.z - moved.z) / CELL);
        close = 1 - Mth.smoothstep(Mth.clamp(over / CLOSES, 0, 1));
        if (close == 0)
            return;
        float clear = (float) Math.min(CLEAREST, around(camera).stream().mapToDouble(dome -> Math.max(dome.radius(), dome.middle().distanceTo(camera))).max().orElse(0));
        Vector4f colour = rgb(bank.inside, 1).lerp(up > 0 ? rgb(bank.high, 1) : rgb(bank.thin, 1).lerp(rgb(bank.thick, 1), 0.5f), Mth.smoothstep(Mth.clamp((Math.abs(up) - 2) / 18, 0, 1)));
        fog.color.lerp(colour, close);
        fog.environmentalStart = Mth.lerp(close, Math.min(fog.environmentalStart, renderDistance), clear);
        fog.environmentalEnd = closer(fog.environmentalEnd, renderDistance, clear + SIGHT, close);
        sight = fog.environmentalEnd;
        fog.skyEnd = closer(fog.skyEnd, renderDistance, clear + SIGHT, close);
        fog.cloudEnd = closer(fog.cloudEnd, renderDistance, clear + SIGHT, close);
    }

    /** By the same factor each moment, so that it doesn't all happen at the end. */
    private static float closer(float end, float renderDistance, float sight, float close) {
        float from = Mth.clamp(end, sight, Math.max(sight, renderDistance));
        return from * (float) Math.pow(sight / from, close);
    }

    private static List<Dome> around(Vec3 camera) {
        return Domes.around(Minecraft.getInstance().level, camera);
    }

    /** What can be seen of the End from there: its hills hide all that lies past the next bank below and above. */
    public static Sight sightFrom(Vec3 eye) {
        double low = Double.NEGATIVE_INFINITY, high = Double.POSITIVE_INFINITY;
        if (!isHere())
            return new Sight(low, high);
        List<Dome> domes = around(eye);
        double open = FLOOR + STEP * STEPS;
        for (Bank bank : BANKS) {
            if (Math.abs(eye.y - bank.y) < open + AHEAD || domes.stream().anyMatch(dome -> Math.abs(dome.middle().y - bank.y) < open + dome.radius()))
                continue;
            if (eye.y > bank.y)
                low = Math.max(low, bank.y);
            else
                high = Math.min(high, bank.y);
        }
        return new Sight(low, high);
    }

    /** From how low to how high one sees. */
    public record Sight(double low, double high) {
        public boolean isHidden(double minY, double maxY) {
            return maxY <= low || minY >= high;
        }

        public boolean isWhole(double minY, double maxY) {
            return minY >= low && maxY <= high;
        }
    }

    /** Before the pass that draws it: buffers can't be filled in one. */
    public static void prepare(LevelRenderState state, int renderDistance) {
        SHEETS.forEach(sheet -> sheet.faces = 0);
        if (!isHere())
            return;
        Vec3 camera = state.cameraRenderState.pos;
        float partial = state.worldPartialTicks, reach = BEYOND * renderDistance;
        int most = Math.min(Mth.ceil(HILLY * renderDistance / CELL / RINGS) * RINGS, MOST_CELLS / RINGS * RINGS);
        int radius = Math.min(most, Mth.ceil((sight + CELL) / CELL / RINGS) * RINGS);
        List<Dome> bubbles = around(camera).stream().map(dome -> dome.from(camera, partial))
            .sorted(Comparator.comparingDouble(dome -> dome.middle().length() - dome.radius())).limit(BUBBLES).toList();
        for (Sheet sheet : SHEETS)
            if (Math.abs(camera.y - sheet.bank.y) < reach && !behindAnother(sheet.bank, camera.y))
                sheet.prepare(camera, moved(state.gameTime, partial, sheet.wisps), reach, radius, most, bubbles);
    }

    private static boolean behindAnother(Bank bank, double y) {
        return BANKS.stream().anyMatch(other -> other != bank && (other.y > bank.y) == (y > other.y) && (y > bank.y) == (y > other.y));
    }

    /** The hills go first: what they hide is then not drawn. The wisps go over what is solid. */
    public static void draw(RenderPass pass, boolean wisps) {
        for (Sheet sheet : SHEETS)
            if (sheet.wisps == wisps && sheet.faces > 0)
                sheet.draw(pass);
    }

    /** How far the mist has drifted, and the wind has carried it. */
    private static Vec3 moved(long gameTime, float partial, boolean wisps) {
        double time = (gameTime + (double) partial) * DRIFT;
        return new Vec3(Mth.lerp(partial, blownXBefore, blownX) + (wisps ? -2.3 * time : time), 0, Mth.lerp(partial, blownZBefore, blownZ) + (wisps ? time : 0));
    }

    /** The hills of a bank, those under it, and the wisps. */
    private static byte[][] hills() {
        if (hills == null)
            hills = new byte[][] {hills(1.7f, 0.3f, 0.6f, 0.85f), hills(41.3f, 0.3f, 0.6f, 0.85f), hills(77.9f, 0.6f)};
        return hills;
    }

    /** How high the mist stands in each cell, in steps, with this share of the cells under each step. The tile fits to itself on all sides. */
    private static byte[] hills(float seed, float... shares) {
        float[] heights = new float[TILE * TILE];
        for (int z = 0; z < TILE; z++)
            for (int x = 0; x < TILE; x++) {
                float weight = 1;
                for (int size = 8; size >= 2; size /= 2, weight *= 0.45f)
                    heights[x + z * TILE] += weight * smooth((float) x / size, (float) z / size, TILE / size, seed + size);
            }
        float[] sorted = heights.clone();
        Arrays.sort(sorted);
        byte[] tile = new byte[heights.length];
        for (int i = 0; i < tile.length; i++)
            for (float share : shares)
                if (heights[i] >= sorted[(int) (share * sorted.length)])
                    tile[i]++;
        return tile;
    }

    /** How high the hills stand there, in steps, without edges, and never lower than they are drawn. */
    private static float height(byte[] tile, double x, double z) {
        int x0 = Mth.floor(x), z0 = Mth.floor(z);
        float u = Mth.smoothstep((float) (x - x0)), v = Mth.smoothstep((float) (z - z0));
        return Mth.lerp(v, Mth.lerp(u, corner(tile, x0, z0), corner(tile, x0 + 1, z0)), Mth.lerp(u, corner(tile, x0, z0 + 1), corner(tile, x0 + 1, z0 + 1)));
    }

    /** The highest of the four cells round a corner. */
    private static int corner(byte[] tile, int x, int z) {
        return Math.max(Math.max(at(tile, x, z), at(tile, x - 1, z)), Math.max(at(tile, x, z - 1), at(tile, x - 1, z - 1)));
    }

    private static int at(byte[] tile, int x, int z) {
        return tile[(x & TILE - 1) + (z & TILE - 1) * TILE];
    }

    private static float smooth(float x, float z, int period, float seed) {
        int x0 = (int) x, z0 = (int) z;
        float u = Mth.smoothstep(x - x0), v = Mth.smoothstep(z - z0);
        return Mth.lerp(v, Mth.lerp(u, random(x0, z0, period, seed), random(x0 + 1, z0, period, seed)),
            Mth.lerp(u, random(x0, z0 + 1, period, seed), random(x0 + 1, z0 + 1, period, seed)));
    }

    private static float random(int x, int z, int period, float seed) {
        return Mth.frac(Mth.sin((x % period) * 127.1f + (z % period) * 311.7f + seed * 74.7f) * 43758.547f);
    }

    private static Vector4f rgb(int colour, float alpha) {
        return new Vector4f(ARGB.vector3fFromRGB24(colour), alpha);
    }

    /** The hills of one bank, or its wisps, as seen from one side of it. */
    private static final class Sheet {
        private final Bank bank;
        private final boolean wisps;
        private @Nullable MappableRingBuffer info, cells;
        private int faces, built, radius, cellX, cellZ;
        private boolean above;

        private Sheet(Bank bank, boolean wisps) {
            this.bank = bank;
            this.wisps = wisps;
        }

        private void prepare(Vec3 camera, Vec3 moved, float reach, int cellsSeen, int most, List<Dome> bubbles) {
            double up = camera.y - bank.y;
            double x = camera.x - moved.x, z = camera.z - moved.z;
            int atX = Mth.floor(x / CELL), atZ = Mth.floor(z / CELL), size = (2 * most + 2) * (2 * most + 2) * 3 * FACE;
            if (cells == null || cells.size() != size) {
                if (cells != null)
                    cells.close();
                cells = new MappableRingBuffer(() -> "Void mist, faces", 258, size);
                radius = 0;
            }
            if (info == null)
                info = new MappableRingBuffer(() -> "Void mist", 130, INFO);
            if (atX != cellX || atZ != cellZ || above != up > 0 || radius != cellsSeen) {
                radius = cellsSeen;
                cellX = atX;
                cellZ = atZ;
                above = up > 0;
                cells.rotate();
                try (GpuBufferSlice.MappedView view = cells.currentBuffer().map(false, true)) {
                    build(view.data(), hills()[wisps ? 2 : above ? 0 : 1]);
                    built = view.data().position() / FACE;
                }
            }
            faces = built;
            RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).requestIndexCount(6 * faces);
            info.rotate();
            Vector4f low = rgb(above ? wisps ? bank.high : bank.low : bank.thin, 1), high = rgb(above ? bank.high : wisps ? bank.thin : bank.thick, wisps ? 0.35f : 1);
            try (GpuBufferSlice.MappedView view = info.currentBuffer().map(false, true)) {
                Std140Builder into = Std140Builder.intoBuffer(view.data())
                    .putVec4(low).putVec4(high).putVec4(wisps ? new Vector4f(high.x, high.y, high.z, 0) : new Vector4f(low).lerp(high, 0.4f))
                    .putVec4(new Vector4f((float) (atX * (double) CELL - x), (float) -up + (above ? 1 : -1) * (wisps ? WISPS : FLOOR), (float) (atZ * (double) CELL - z), radius * CELL))
                    .putVec4(new Vector4f(above ? 1 : -1, wisps ? 3 : STEP, wisps ? 1 : STEPS, reach));
                for (int i = 0; i < BUBBLES; i++)
                    into.putVec4(i < bubbles.size() ? new Vector4f(bubbles.get(i).middle().toVector3f(), (float) bubbles.get(i).radius()) : new Vector4f(-1));
            }
        }

        /** The top of each cell, and its sides towards the eye where its neighbour is lower. */
        private void build(ByteBuffer into, byte[] tile) {
            for (int z = -radius; z <= radius; z++)
                for (int x = -radius; x <= radius; x++) {
                    if (x * x + z * z > radius * radius)
                        continue;
                    int high = at(tile, cellX + x, cellZ + z);
                    if (wisps && high == 0)
                        continue;
                    face(into, x, z, 1, high, high);
                    if (z >= 0)
                        side(into, x, z, 2, at(tile, cellX + x, cellZ + z - 1), high);
                    if (z <= 0)
                        side(into, x, z, 3, at(tile, cellX + x, cellZ + z + 1), high);
                    if (x >= 0)
                        side(into, x, z, 4, at(tile, cellX + x - 1, cellZ + z), high);
                    if (x <= 0)
                        side(into, x, z, 5, at(tile, cellX + x + 1, cellZ + z), high);
                }
            if (!wisps)
                face(into, 0, 0, FLAT, 0, 0);
        }

        private static void side(ByteBuffer into, int x, int z, int side, int low, int high) {
            if (low < high)
                face(into, x, z, side, low, high);
        }

        private static void face(ByteBuffer into, int x, int z, int side, int low, int high) {
            into.put((byte) x).put((byte) z).put((byte) side).put((byte) (low | high << 3));
        }

        private void draw(RenderPass pass) {
            RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
            pass.setPipeline(RenderSystem.getCompiledPipeline(wisps ? WISP : HILLS));
            pass.setUniform("DynamicTransforms", RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy()));
            pass.setIndexBuffer(indices.getBuffer(), indices.type());
            pass.setVertexBuffer(0, null);
            pass.setUniform("MistInfo", info.currentBuffer());
            pass.setUniform("MistFaces", cells.currentBuffer());
            pass.drawIndexed(6 * faces, 1, 0, 0, 0);
        }
    }
}
