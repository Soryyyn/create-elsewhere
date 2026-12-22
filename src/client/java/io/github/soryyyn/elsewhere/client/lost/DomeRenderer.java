package io.github.soryyyn.elsewhere.client.lost;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.soryyyn.elsewhere.client.unstablematter.UnstableMatterRenderTypes;
import io.github.soryyyn.elsewhere.lost.Domes;
import io.github.soryyyn.elsewhere.lost.Place;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import java.util.HashSet;
import java.util.Set;

/** The bubbles of Void Domes, also those on contraptions: made of whole blocks, clear in the middle and bright at the rim, like soap. */
public final class DomeRenderer {
    private static final int COLOUR = 0x8BDCF7, RIM = 0xB48CFF;
    private static final float FAINT = 0.05f, BRIGHT = 0.3f;
    /** Off the faces of the blocks beside it, which would flicker through. */
    private static final float INSIDE = 0.01f;

    /** Grass and water in these spots are drawn in the colours of a bubble's place. */
    private static Set<Coloured> coloured = Set.of();

    private record Coloured(int x, int y, int z, int reach, Place place) {
    }

    private record Colours(int film, int rim) {
    }

    private DomeRenderer() {
    }

    public static void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(DomeRenderer::draw);
        ClientTickEvents.END_LEVEL_TICK.register(DomeRenderer::recolour);
    }

    private static void recolour(ClientLevel level) {
        Set<Coloured> now = new HashSet<>();
        for (Domes.Dome dome : Domes.in(level))
            if (dome.place() != null)
                now.add(new Coloured(Mth.floor(dome.middle().x), Mth.floor(dome.middle().y), Mth.floor(dome.middle().z), Domes.reach(dome.radius(), 0, 0), dome.place()));
        if (now.equals(coloured))
            return;
        Set<Coloured> changed = new HashSet<>(now);
        changed.addAll(coloured);
        changed.removeIf(bubble -> now.contains(bubble) && coloured.contains(bubble));
        coloured = now;
        level.clearTintCaches();
        for (Coloured bubble : changed) {
            int far = bubble.reach + 2;
            level.setSectionRangeDirty(SectionPos.blockToSectionCoord(bubble.x - far), SectionPos.blockToSectionCoord(bubble.y - far), SectionPos.blockToSectionCoord(bubble.z - far),
                SectionPos.blockToSectionCoord(bubble.x + far), SectionPos.blockToSectionCoord(bubble.y + far), SectionPos.blockToSectionCoord(bubble.z + far));
        }
    }

    private static Colours colours(Domes.Dome dome) {
        Place place = dome.place();
        if (place == null)
            return new Colours(COLOUR, RIM);
        Biome biome = place.biome().value();
        if (place.biome().is(BiomeTags.IS_NETHER))
            return new Colours(0xFFA05A, 0xFF4A38);
        if (place.biome().is(BiomeTags.IS_END))
            return new Colours(0xE9E7B0, 0xC08CFF);
        if (place.biome().is(Biomes.MUSHROOM_FIELDS))
            return new Colours(0xF2C9C9, 0xD07A8C);
        if (biome.getBaseTemperature() < 0.15f)
            return new Colours(0xFFFFFF, 0x9FD8FF);
        return new Colours(biome.getWaterColor(), biome.getGrassColor(0, 0));
    }

    private static void draw(LevelRenderContext context) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null)
            return;
        float partial = context.levelState().worldPartialTicks;
        float time = (minecraft.level.getGameTime() % 24000 + partial) * 0.05f;
        Vec3 camera = context.levelState().cameraRenderState.pos;
        for (Domes.Dome dome : Domes.in(minecraft.level)) {
            if (dome.law() != null)
                continue;
            Vec3 middle = dome.before().lerp(dome.middle(), partial).subtract(camera);
            float radius = (float) Mth.lerp(partial, dome.radiusBefore(), dome.radius());
            Colours colours = colours(dome);
            if (radius > 0.01f)
                context.submitNodeCollector().submitCustomGeometry(context.poseStack(), UnstableMatterRenderTypes.BLOCKS_OF_LIGHT,
                    (pose, buffer) -> shell(pose, buffer, middle, radius, time, colours));
        }
    }

    private static void shell(PoseStack.Pose pose, VertexConsumer buffer, Vec3 middle, double radius, float time, Colours colours) {
        int far = Domes.reach(radius, 0, 0);
        for (int u = -far; u <= far; u++)
            for (int v = -far; v <= far; v++) {
                int reach = Domes.reach(radius, u, v);
                if (reach < 0)
                    continue;
                for (Direction.Axis axis : Direction.Axis.VALUES)
                    for (int side = -1; side <= 1; side += 2)
                        for (int corner = 0; corner < 4; corner++) {
                            float a = corner == 1 || corner == 2 ? 1 : 0, b = corner / 2;
                            point(pose, buffer, middle, axis, (reach + 0.5f - INSIDE) * side, u - 0.5f + a, v - 0.5f + b, a, b, time, colours);
                        }
            }
    }

    private static void point(PoseStack.Pose pose, VertexConsumer buffer, Vec3 middle, Direction.Axis axis, float out, float u, float v,
        float a, float b, float time, Colours colours) {
        float x = axis == Direction.Axis.X ? out : u, y = axis == Direction.Axis.Y ? out : axis == Direction.Axis.X ? u : v, z = axis == Direction.Axis.Z ? out : v;
        float far = Mth.sqrt(x * x + y * y + z * z), nx = x / far, ny = y / far, nz = z / far;
        x += (float) middle.x;
        y += (float) middle.y;
        z += (float) middle.z;
        float edge = 1 - Math.abs(x * nx + y * ny + z * nz) / Math.max(0.01f, Mth.sqrt(x * x + y * y + z * z));
        float pitch = (float) Math.acos(Mth.clamp(ny, -1, 1)), yaw = (float) Mth.atan2(nz, nx);
        float film = 0.5f + 0.5f * Mth.sin(pitch * 8 - time + 1.6f * Mth.sin(yaw * 3 + time * 0.6f));
        float shimmer = 0.5f + 2.5f * film * film * film * film;
        buffer.addVertex(pose, x, y, z).setColor(ARGB.color(FAINT * shimmer + BRIGHT * edge * edge * edge, ARGB.srgbLerp(edge, colours.film, colours.rim)))
            .setUv(a, b).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, nx, ny, nz);
    }
}
