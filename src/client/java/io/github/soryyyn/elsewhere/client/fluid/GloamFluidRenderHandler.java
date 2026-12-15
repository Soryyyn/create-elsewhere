package io.github.soryyyn.elsewhere.client.fluid;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandler;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.core.BlockPos;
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
 */
public final class GloamFluidRenderHandler implements FluidRenderHandler {
    @Override
    public void renderFluid(FluidRenderer renderer, BlockPos pos, BlockAndTintGetter level, FluidRenderer.Output output,
        BlockState blockState, FluidState fluidState) {
        // the renderer works in section coordinates: y & 15, the block spanning [y, y + 1]
        float mirror = 2 * (pos.getY() & 15) + 1;
        FluidRenderHandler.super.renderFluid(renderer, pos, new Mirrored(level, pos.immutable()),
            layer -> new Flipped(output.getBuilder(layer), mirror, level.cardinalLighting()), blockState, fluidState);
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
     * the other's shade.
     */
    private static final class Flipped implements VertexConsumer {
        private final VertexConsumer out;
        private final float mirror;
        private final CardinalLighting lighting;
        private final float[] floats = new float[4 * 8];
        private final int[] ints = new int[4 * 3];
        private int count;

        Flipped(VertexConsumer out, float mirror, CardinalLighting lighting) {
            this.out = out;
            this.mirror = mirror;
            this.lighting = lighting;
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
