package io.github.soryyyn.elsewhere.client.gloam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zurrtum.create.client.AllFluidConfigs;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.gel.GelContents;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * A Gel Cube as an item: its fluid (the fluid's own texture and tint) up to how full the cube is, inside a
 * see-through slime skin with copper bars on its edges. It is as big as its size (like a slime: small, medium, large;
 * an empty one is small). Out of the inventory ({@code world}) it sits on its bottom and wobbles.
 */
public class GelCubeRenderer implements SpecialModelRenderer<GelContents> {
    public static final Identifier ID = CreateElsewhere.asResource("gel_cube");

    /** The skin, in sixteenths of the item's block: 2 to 14. The bars sit on its edges, the fluid inside. */
    private static final float SKIN_LO = 2 / 16f;
    private static final float SKIN_HI = 14 / 16f;
    private static final float BAR = 1 / 16f;
    private static final float FLUID_LO = 3 / 16f;
    private static final float FLUID_HI = 13 / 16f;
    /** How far it squishes and how long one wobble takes, in ticks. */
    private static final float WOBBLE = 0.06f;
    private static final float WOBBLE_TICKS = 36;

    private static final SpriteId SKIN = new SpriteId(TextureAtlas.LOCATION_BLOCKS,
        CreateElsewhere.asResource("block/gel_cube_skin"));
    private static final SpriteId COPPER = new SpriteId(TextureAtlas.LOCATION_BLOCKS,
        Identifier.fromNamespaceAndPath("create", "block/copper_casing"));

    /** Looked up as it draws: the atlases are not ready while models bake. */
    private final SpriteGetter sprites;
    private final boolean world;

    GelCubeRenderer(SpriteGetter sprites, boolean world) {
        this.sprites = sprites;
        this.world = world;
    }

    public static float scale(@Nullable GelContents contents) {
        if (contents == null)
            return 0.6f;
        return switch (contents.size()) {
            case SMALL -> 0.6f;
            case MEDIUM -> 0.8f;
            case LARGE -> 1f;
        };
    }

    /** How full the cube is for its size: a medium cube with 2 of its 4 buckets is half full. */
    public static float level(GelContents contents) {
        int room = switch (contents.size()) {
            case SMALL -> 1;
            case MEDIUM -> 4;
            case LARGE -> GelContents.MAX_BUCKETS;
        };
        return Math.min(1, contents.buckets() / (float) room);
    }

    @Override
    public @Nullable GelContents extractArgument(ItemStack stack) {
        return stack.get(ElsewhereDataComponents.GEL_CONTENTS);
    }

    @Override
    public void submit(@Nullable GelContents contents, PoseStack poseStack, SubmitNodeCollector collector,
        int lightCoords, int overlayCoords, boolean hasFoil, int outlineColor) {
        poseStack.pushPose();
        float scale = scale(contents);
        float squish = world ? WOBBLE * Mth.sin((Util.getMillis() / 50f) / WOBBLE_TICKS * Mth.TWO_PI) : 0;
        // the bottom of the skin stays put in the world; in the inventory it shrinks to the middle
        float pivotY = world ? SKIN_LO : 0.5f;
        poseStack.translate(0.5f, pivotY, 0.5f);
        poseStack.scale(scale * (1 - squish / 2), scale * (1 + squish), scale * (1 - squish / 2));
        poseStack.translate(-0.5f, -pivotY, -0.5f);

        Fluid fluid = contents == null ? null : contents.fluid().value();
        TextureAtlasSprite fluidSprite = null;
        int fluidTint = -1;
        int fluidLight = lightCoords;
        if (fluid != null) {
            BlockState block = fluid.defaultFluidState().createLegacyBlock();
            FluidModel model = Minecraft.getInstance().getModelManager().getFluidStateModelSet()
                .get(fluid.defaultFluidState());
            fluidSprite = model.stillMaterial().sprite();
            fluidTint = AllFluidConfigs.getTint(null, null, block, model, fluid, contents.components()) | 0xFF000000;
            int glow = Math.max(lightCoords >> 4 & 0xF, block.getLightEmission());
            fluidLight = lightCoords & 0xF00000 | glow << 4;
        }
        float top = contents == null ? 0 : FLUID_LO + (FLUID_HI - FLUID_LO) * level(contents);
        TextureAtlasSprite fluidTexture = fluidSprite;
        TextureAtlasSprite skin = sprites.get(SKIN);
        TextureAtlasSprite copper = sprites.get(COPPER);
        int tint = fluidTint;
        int light = fluidLight;
        collector.submitCustomGeometry(poseStack, Sheets.translucentBlockItemSheet(), (pose, consumer) -> {
            if (fluidTexture != null)
                box(pose, consumer, fluidTexture, TILED, FLUID_LO, FLUID_LO, FLUID_LO, FLUID_HI, top, FLUID_HI, tint,
                    light, overlayCoords);
            box(pose, consumer, skin, WHOLE, SKIN_LO, SKIN_LO, SKIN_LO, SKIN_HI, SKIN_HI, SKIN_HI, -1, lightCoords,
                overlayCoords);
            bars(pose, consumer, copper, lightCoords, overlayCoords);
        });
        poseStack.popPose();
    }

    /** 12 copper bars on the skin's edges: along x the whole length, along y and z between them. */
    private static void bars(PoseStack.Pose pose, VertexConsumer consumer, TextureAtlasSprite copper, int light,
        int overlay) {
        float lo = SKIN_LO - BAR / 2;
        float hi = SKIN_HI + BAR / 2;
        for (float a : new float[] {lo, hi - BAR})
            for (float b : new float[] {lo, hi - BAR}) {
                box(pose, consumer, copper, STRIP, lo, a, b, hi, a + BAR, b + BAR, -1, light, overlay);
                box(pose, consumer, copper, STRIP, a, lo + BAR, b, a + BAR, hi - BAR, b + BAR, -1, light, overlay);
                box(pose, consumer, copper, STRIP, a, b, lo + BAR, a + BAR, b + BAR, hi - BAR, -1, light, overlay);
            }
    }

    /** How a box's faces take the sprite: a pixel a sixteenth (a fluid), all of it (the skin), its top row (a bar). */
    private static final int TILED = 0;
    private static final int WHOLE = 1;
    private static final int STRIP = 2;

    /** A box with all six faces. */
    private static void box(PoseStack.Pose pose, VertexConsumer consumer, TextureAtlasSprite sprite, int mode,
        float x0, float y0, float z0, float x1, float y1, float z1, int color, int light, int overlay) {
        float[][] faces = {
            // corners (x, y, z) counter-clockwise seen from outside, then the normal
            {x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0},
            {x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0},
            {x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0, 0, -1},
            {x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0, 0, 1},
            {x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1, 0, 0},
            {x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1, 0, 0}};
        Vector3f position = new Vector3f();
        Vector3f normal = new Vector3f();
        for (float[] face : faces) {
            float width;
            float height;
            if (face[13] != 0) {
                width = x1 - x0;
                height = z1 - z0;
            } else {
                width = face[12] != 0 ? z1 - z0 : x1 - x0;
                height = y1 - y0;
            }
            float u0 = sprite.getU0();
            float v0 = sprite.getV0();
            float u1 = mode == TILED ? sprite.getU(Math.min(1, width)) : sprite.getU1();
            float v1 = mode == TILED ? sprite.getV(Math.min(1, height)) : mode == STRIP ? sprite.getV(1 / 16f)
                : sprite.getV1();
            float[] us = {u0, u0, u1, u1};
            float[] vs = {v0, v1, v1, v0};
            pose.transformNormal(face[12], face[13], face[14], normal);
            for (int k = 0; k < 4; k++) {
                position.set(face[3 * k], face[3 * k + 1], face[3 * k + 2]).mulPosition(pose.pose());
                consumer.addVertex(position.x, position.y, position.z, color, us[k], vs[k], overlay, light,
                    normal.x, normal.y, normal.z);
            }
        }
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        float lo = SKIN_LO - BAR / 2;
        float hi = SKIN_HI + BAR / 2;
        for (float x : new float[] {lo, hi})
            for (float y : new float[] {lo, hi})
                for (float z : new float[] {lo, hi})
                    output.accept(new Vector3f(x, y, z));
    }

    /** {@code world}: sits on its bottom and wobbles (on a belt, a depot, the ground, in the hand). */
    public record Unbaked(boolean world) implements SpecialModelRenderer.Unbaked<GelContents> {
        public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.BOOL.optionalFieldOf("world", false).forGetter(Unbaked::world)
        ).apply(i, Unbaked::new));

        @Override
        public SpecialModelRenderer<GelContents> bake(BakingContext context) {
            return new GelCubeRenderer(context.sprites(), world);
        }

        @Override
        public MapCodec<Unbaked> type() {
            return MAP_CODEC;
        }
    }
}
