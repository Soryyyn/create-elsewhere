package io.github.soryyyn.elsewhere.client.depths.pressure.station;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zurrtum.create.content.trains.entity.CarriageContraptionEntity;
import io.github.soryyyn.elsewhere.depths.pressure.station.Step;
import io.github.soryyyn.elsewhere.depths.pressure.station.WagonPlace;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What someone sees who rides in a train that an Unstable Station sends: Unstable Matter grows over the outside of their wagon until every window is
 * full of it, then they are in it themselves, also while the game loads the other world, and it all opens again once that and their seat are there.
 */
public final class RiderView {
    /** The ticks of the way at which the matter begins to grow over the wagon and at which the view begins to close, and how long each takes. */
    static final int GROWS_AT = 24, GROWS = 46, SHUTS_AT = 74, SHUTS = 10;
    /** The same for the way back, from when it opens. */
    private static final int OPENS = 10, FALLS_AT = 4, FALLS = 40;
    /** Ticks in which it goes away if the train stays after all. */
    private static final int FADES = 6;
    /** Ticks in the seat after which it opens however little of the world is there, and those after which it opens in any case. */
    private static final int PATIENCE = 40, LONGEST = Step.BETWEEN.ticks + 100;
    /** Ticks after which it opens for someone who is not in the wagon any more. */
    private static final int AWAY = 20;
    private static final int INSIDE = 0x0F0C18, SPECKS = 40;
    /** How much darker the wagon gets with nothing but matter before its windows. */
    private static final float DIM = 0.45F;
    /** How far off the wagon's blocks the matter is, in blocks. */
    private static final double OFF = 0.14;
    /** Pieces along each edge of a block. */
    private static final int PIECES = 16;
    /** How much of its time is for creeping up from the wagon's floor to its roof, and how much for patches of it that grow together; the rest is left to chance. */
    private static final float CREEPS = 0.65F, PATCHES = 0.25F;
    /** How big those patches are, in blocks. */
    private static final float PATCH = 0.28F, TONGUES = 2.5F;
    private static Phase phase = Phase.NONE;
    private static @Nullable UUID train;
    private static int tick, clock, seated, away;
    /** How much of it there was as it began to fade. */
    private static float shellThen, coverThen;

    private enum Phase { NONE, CLOSES, HOLDS, OPENS, FADES }

    private RiderView() {
    }

    /** The train the player rides in is that far on its way. */
    static void closes(UUID id, int now) {
        if (phase == Phase.HOLDS || phase == Phase.OPENS)
            return;
        train = id;
        phase = Phase.CLOSES;
        tick = now;
    }

    /** It went, with the player in it. */
    static void holds() {
        phase = Phase.HOLDS;
        tick = 0;
        seated = 0;
        away = 0;
    }

    /** That train doesn't go, or the player got off. */
    static void fades(UUID id) {
        if (phase != Phase.CLOSES || !id.equals(train))
            return;
        shellThen = shell(0);
        coverThen = cover(0);
        phase = Phase.FADES;
        tick = 0;
    }

    static void clear() {
        phase = Phase.NONE;
    }

    static void tick(Minecraft mc) {
        clock++;
        if (phase == Phase.NONE || phase == Phase.CLOSES)
            return;
        tick++;
        if (phase == Phase.HOLDS && (tick > LONGEST || isThere(mc))) {
            phase = Phase.OPENS;
            tick = 0;
            if (mc.player != null)
                mc.level.playLocalSound(mc.player.getX(), mc.player.getEyeY(), mc.player.getZ(), ElsewhereSounds.UNSTABLE_STATION_OPEN, SoundSource.BLOCKS, 0.6F, 1, false);
        }
        if (phase == Phase.OPENS && tick > FALLS_AT + FALLS || phase == Phase.FADES && tick > FADES)
            phase = Phase.NONE;
    }

    /** Whether the player sits in the wagon again, sees it, and sees the world around it, or got off. */
    private static boolean isThere(Minecraft mc) {
        if (mc.level == null || mc.player == null || mc.gui.screen() instanceof LevelLoadingScreen)
            return false;
        if (!mc.player.isAlive())
            return true;
        CarriageContraptionEntity wagon = PassageView.wagon(mc.player);
        if (wagon == null || !wagon.trainId.equals(train)) {
            away = PassageView.isUnderway(train) ? 0 : away + 1;
            return away > AWAY;
        }
        if (PassageView.hides(wagon))
            return false;
        seated++;
        return seated > PATIENCE || seated > 3 && mc.levelRenderer.hasRenderedAllSections()
            && mc.levelRenderer.isSectionCompiledAndVisible(mc.gameRenderer.mainCamera().blockPosition(), 0);
    }

    /** How much of the wagon's outside is grown over. */
    private static float shell(float partial) {
        float now = tick + partial;
        return switch (phase) {
            case NONE -> 0;
            case CLOSES -> Mth.clamp((now - GROWS_AT) / GROWS, 0, 1);
            case HOLDS -> 1;
            case OPENS -> 1 - Mth.clamp((now - FALLS_AT) / FALLS, 0, 1);
            case FADES -> shellThen * (1 - smooth(now / FADES));
        };
    }

    /** How much of the whole view is. */
    private static float cover(float partial) {
        float now = tick + partial;
        return switch (phase) {
            case NONE -> 0;
            case CLOSES -> smooth((now - SHUTS_AT) / SHUTS);
            case HOLDS -> 1;
            case OPENS -> 1 - smooth(now / OPENS);
            case FADES -> coverThen * (1 - smooth(now / FADES));
        };
    }

    private static float smooth(float part) {
        float in = Mth.clamp(part, 0, 1);
        return in * in * (3 - 2 * in);
    }

    /** Whether the player is inside of it, whatever the game loads meanwhile. */
    public static boolean holdsAll() {
        return phase == Phase.HOLDS;
    }

    /** Over everything on the screen: dark, with specks of the matter drifting past. */
    public static void drawCover(GuiGraphicsExtractor graphics, float partial) {
        float cover = cover(partial), dim = Math.max(cover, DIM * shell(partial));
        if (dim <= 0)
            return;
        int wide = graphics.guiWidth(), high = graphics.guiHeight();
        graphics.nextStratum();
        graphics.fill(0, 0, wide, high, ARGB.color(dim, INSIDE));
        if (cover <= 0)
            return;
        RandomSource random = RandomSource.createThreadLocalInstance(train == null ? 0 : train.getLeastSignificantBits());
        for (int i = 0; i < SPECKS; i++) {
            float near = random.nextFloat(), x = random.nextFloat(), y = random.nextFloat(), swing = random.nextFloat() * Mth.TWO_PI;
            float seconds = (clock + partial) / 20, up = Mth.frac(y - seconds * (0.03F + near * near * 0.16F));
            int size = Math.max(1, Math.round(high * (0.006F + near * near * 0.02F)));
            float fades = Mth.clamp(Math.min(up, 1 - up) * 8, 0, 1);
            graphics.nextStratum();
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, Swarm.sprite(i % 4 == 0, random), Math.round((x + Mth.sin(seconds * 0.4F + swing) * 0.02F) * wide),
                Math.round(up * (high + size)) - size, size, size, ARGB.color(cover * fades, 0xFFFFFF));
        }
    }

    /** Around the wagon, only for eyes inside of it. */
    static void drawShell(LevelRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        float partial = context.levelState().worldPartialTicks, shell = shell(partial);
        CarriageContraptionEntity wagon = shell <= 0 || cover(partial) >= 1 || mc.player == null ? null : PassageView.wagon(mc.player);
        if (wagon == null || wagon.getContraption() == null)
            return;
        Vec3 camera = context.levelState().cameraRenderState.pos;
        WagonPlace place = WagonPlace.of(wagon, partial);
        AABB around = place.box().inflate(OFF);
        if (!around.contains(place.local(camera)))
            return;
        context.submitNodeCollector().submitCustomGeometry(context.poseStack(), MatterQuads.SHINES, (pose, buffer) -> {
            Vec3 low = around.getMinPosition(), high = around.getMaxPosition();
            Vec3 x = new Vec3(high.x - low.x, 0, 0), y = new Vec3(0, high.y - low.y, 0), z = new Vec3(0, 0, high.z - low.z);
            Side side = new Side(pose, buffer, place, camera, shell);
            side.draw(low, x, y, 1);
            side.draw(low.add(z), x, y, 2);
            side.draw(low, z, y, 3);
            side.draw(low.add(x), z, y, 4);
            side.draw(low, x, z, 5);
            side.draw(low.add(y), x, z, 6);
        });
    }

    /** One side of it. Its pieces are there from one moment to the next, those at the bottom first. */
    private record Side(PoseStack.Pose pose, VertexConsumer buffer, WagonPlace wagon, Vec3 camera, float shell) {
        void draw(Vec3 corner, Vec3 along, Vec3 up, int seed) {
            int wide = Math.max(1, (int) Math.round(along.length())), high = Math.max(1, (int) Math.round(up.length()));
            Vec3 zero = wagon.place(corner.x, corner.y, corner.z).subtract(camera);
            Vec3 right = wagon.place(corner.x + along.x, corner.y + along.y, corner.z + along.z).subtract(camera).subtract(zero).scale(1.0 / wide);
            Vec3 above = wagon.place(corner.x + up.x, corner.y + up.y, corner.z + up.z).subtract(camera).subtract(zero).scale(1.0 / high);
            Vec3 small = right.scale(1.0 / PIECES), rise = above.scale(1.0 / PIECES);
            for (int i = 0; i < wide; i++)
                for (int j = 0; j < high; j++) {
                    int block = Mth.murmurHash3Mixer(seed * 31 + i * 1009 + j * 9176);
                    Vec3 at = zero.add(right.scale(i)).add(above.scale(j));
                    TextureAtlasSprite matter = MatterQuads.matter(block);
                    if (shell >= 1) {
                        MatterQuads.quad(pose, buffer, matter, at, right, above, 0, 0, 1, 1, -1, -1);
                        continue;
                    }
                    for (int y = 0; y < PIECES; y++) {
                        float height = up.y == 0 ? corner.y > wagon.box().getCenter().y ? 1 : 0 : (j + (float) y / PIECES) / high;
                        for (int x = 0, from = 0; x <= PIECES; x++) {
                            if (x < PIECES && shell > late(seed, height, i + (float) x / PIECES, j + (float) y / PIECES, block + (x + y * PIECES) * 7919))
                                continue;
                            if (x > from)
                                MatterQuads.quad(pose, buffer, matter, at.add(small.scale(from)).add(rise.scale(y)), small.scale(x - from), rise,
                                    (float) from / PIECES, (float) y / PIECES, (float) x / PIECES, (y + 1F) / PIECES, -1, -1);
                            from = x + 1;
                        }
                    }
                }
        }

        /** The part of the time after which a piece is there. */
        private static float late(int seed, float height, float x, float y, int piece) {
            return CREEPS * height + PATCHES * patch(seed, x, y / TONGUES) + (1 - CREEPS - PATCHES) * chance(piece);
        }

        private static float patch(int seed, float x, float y) {
            int left = Mth.floor(x / PATCH), low = Mth.floor(y / PATCH);
            float right = smooth(x / PATCH - left), up = smooth(y / PATCH - low);
            return Mth.lerp(up, Mth.lerp(right, corner(seed, left, low), corner(seed, left + 1, low)), Mth.lerp(right, corner(seed, left, low + 1), corner(seed, left + 1, low + 1)));
        }

        private static float corner(int seed, int x, int y) {
            return chance(seed * 131 + x * 6151 + y * 12289);
        }

        private static float chance(int seed) {
            return (Mth.murmurHash3Mixer(seed) & 0xFFFF) / 65536F;
        }
    }
}
