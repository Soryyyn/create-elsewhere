package io.github.soryyyn.elsewhere.client.fluid;

import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import java.util.List;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Gloam in the world, drawn upside down: it falls upward, so a flowing block hangs from the top of its block and a
 * column ends in a surface underneath. Vanilla's fluid renderer draws it, looking at the world mirrored in y around the
 * block (what is above is shown below), and its vertices are mirrored back, each quad wound the other way so it still
 * faces out. The renderer hides faces against its neighbours' shapes, measured from the floor; mirrored, a partial
 * shape (a slab, stairs) would hide the wrong part, so glass stands in for those: solid, so the surface still meets
 * them, but hiding nothing.
 *
 * <p>Blocks next to each other show different specks, so a pool's don't all light up at once: one of the still textures
 * (gloam_still, gloam_still_1 to _7) or of the four quarters of the flowing one. Their dark part is the same, so no
 * seam shows.
 */
public final class GloamFluidRenderHandler implements FluidRenderHandler {
    private static final List<Identifier> STILL = IntStream.range(0, 8)
        .mapToObj(n -> CreateElsewhere.asResource("block/gloam_still" + (n == 0 ? "" : "_" + n))).toList();
    private static final Identifier FLOW = CreateElsewhere.asResource("block/gloam_flow");

    @Override
    public void renderFluid(FluidRenderer renderer, BlockPos pos, BlockAndTintGetter level, FluidRenderer.Output output,
        BlockState blockState, FluidState fluidState) {
        // the renderer works in section coordinates: y & 15, the block spanning [y, y + 1]
        float mirror = 2 * (pos.getY() & 15) + 1;
        FluidRenderHandler.super.renderFluid(renderer, pos, new Mirrored(level, pos.immutable()),
            layer -> new Flipped(output.getBuilder(layer), mirror, level.cardinalLighting(), Specks.at(pos)), blockState,
            fluidState);
    }

    /** Which specks a block shows: moves a quad's texture coordinates from the model's sprite to the block's own. */
    private record Specks(TextureAtlasSprite still, TextureAtlasSprite ownStill, TextureAtlasSprite flow, int quarter) {
        static Specks at(BlockPos pos) {
            TextureAtlas blocks = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS);
            int variant = unlikeNeighbours(pos);
            return new Specks(blocks.getSprite(STILL.getFirst()), blocks.getSprite(STILL.get(variant)),
                blocks.getSprite(FLOW), variant & 3);
        }

        private static int unlikeNeighbours(BlockPos pos) {
            return Math.floorMod(pos.getX() + 3 * pos.getZ() + 5 * pos.getY(), STILL.size());
        }

        /** {@code quad}: 4 vertices of 8 floats, u and v the fourth and fifth. */
        void apply(float[] quad) {
            if (within(still, quad, 1)) {
                move(quad, still, ownStill, 0, 0);
            } else if (within(flow, quad, 0.5f)) {
                // vanilla draws sides with the top left quarter; a flowing surface uses the middle, turned, and can't move
                move(quad, flow, flow, (quarter & 1) * 0.5f, (quarter >> 1) * 0.5f);
            }
        }

        private static boolean within(TextureAtlasSprite sprite, float[] quad, float size) {
            for (int f = 0; f < quad.length; f += 8) {
                float u = across(sprite, quad[f + 3]), v = down(sprite, quad[f + 4]);
                if (u < -EDGE || u > size + EDGE || v < -EDGE || v > size + EDGE)
                    return false;
            }
            return true;
        }

        private static void move(float[] quad, TextureAtlasSprite from, TextureAtlasSprite to, float right, float below) {
            for (int f = 0; f < quad.length; f += 8) {
                quad[f + 3] = to.getU(across(from, quad[f + 3]) + right);
                quad[f + 4] = to.getV(down(from, quad[f + 4]) + below);
            }
        }

        private static float across(TextureAtlasSprite sprite, float u) {
            return (u - sprite.getU0()) / (sprite.getU1() - sprite.getU0());
        }

        private static float down(TextureAtlasSprite sprite, float v) {
            return (v - sprite.getV0()) / (sprite.getV1() - sprite.getV0());
        }

        private static final float EDGE = 0.001f;
    }

    /** The world as seen upside down around one block's y. */
    private record Mirrored(BlockAndTintGetter level, BlockPos center) implements BlockAndTintGetter {
        private BlockPos flip(BlockPos pos) {
            int pivot = center.getY();
            return pos.getY() == pivot ? pos : new BlockPos(pos.getX(), 2 * pivot - pos.getY(), pos.getZ());
        }

        // not swapped here: the renderer shades the sides with up() too; Flipped shades the two flat faces
        @Override
        public CardinalLighting cardinalLighting() {
            return level.cardinalLighting();
        }

        @Override
        public int getBlockTint(BlockPos pos, ColorResolver color) {
            return level.getBlockTint(flip(pos), color);
        }

        @Override
        public LevelLightEngine getLightEngine() {
            return level.getLightEngine();
        }

        @Override
        public int getBrightness(LightLayer layer, BlockPos pos) {
            return level.getBrightness(layer, flip(pos));
        }

        @Override
        public int getRawBrightness(BlockPos pos, int darkening) {
            return level.getRawBrightness(flip(pos), darkening);
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return level.getBlockEntity(flip(pos));
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            BlockState state = level.getBlockState(flip(pos));
            if (pos.equals(center))
                return state;
            VoxelShape shape = state.getOcclusionShape();
            if (shape.isEmpty() || shape == Shapes.block())
                return state;
            return (state.isSolid() ? Blocks.GLASS : Blocks.AIR).defaultBlockState();
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return level.getFluidState(flip(pos));
        }

        @Override
        public int getHeight() {
            return level.getHeight();
        }

        @Override
        public int getMinY() {
            return level.getMinY();
        }
    }

    /**
     * Takes the renderer's quads (4 vertices each, all through the one {@code addVertex} it uses), mirrors y back and
     * hands them on in reverse order. The surface came shaded as a top and the flat face opposite as a bottom: each gets
     * the other's shade. Their specks are the block's own.
     */
    private static final class Flipped implements VertexConsumer {
        private final VertexConsumer out;
        private final float mirror;
        private final CardinalLighting lighting;
        private final Specks specks;
        private final float[] floats = new float[4 * 8];
        private final int[] ints = new int[4 * 3];
        private int count;

        Flipped(VertexConsumer out, float mirror, CardinalLighting lighting, Specks specks) {
            this.out = out;
            this.mirror = mirror;
            this.lighting = lighting;
            this.specks = specks;
        }

        /** What the quad's shade is multiplied by, now that it faces the other way. Sides keep theirs. */
        private float reshade() {
            boolean flat = Math.abs(floats[0] - floats[16]) > 0.5f && Math.abs(floats[2] - floats[18]) > 0.5f;
            if (!flat)
                return 1;
            // the face against the ceiling lies in the block's top, at most 0.001 in; the surface is always lower
            float top = (mirror + 1) / 2 - 0.0015f;
            boolean ceiling = floats[1] > top && floats[9] > top && floats[17] > top && floats[25] > top;
            return ceiling ? lighting.up() / lighting.down() : lighting.down() / lighting.up();
        }

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx,
            float ny, float nz) {
            int f = count * 8, i = count * 3;
            floats[f] = x;
            floats[f + 1] = mirror - y;
            floats[f + 2] = z;
            floats[f + 3] = u;
            floats[f + 4] = v;
            floats[f + 5] = nx;
            floats[f + 6] = -ny;
            floats[f + 7] = nz;
            ints[i] = color;
            ints[i + 1] = overlay;
            ints[i + 2] = light;
            if (++count < 4)
                return;
            count = 0;
            float shade = reshade();
            specks.apply(floats);
            for (int k = 3; k >= 0; k--) {
                int g = k * 8, j = k * 3;
                out.addVertex(floats[g], floats[g + 1], floats[g + 2], ARGB.scaleRGB(ints[j], shade), floats[g + 3], floats[g + 4],
                    ints[j + 1], ints[j + 2], floats[g + 5], floats[g + 6], floats[g + 7]);
            }
        }

        // the renderer adds every vertex whole, through the method above
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setColor(int color) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setUv3(float u, float v) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            throw new UnsupportedOperationException();
        }
    }
}
