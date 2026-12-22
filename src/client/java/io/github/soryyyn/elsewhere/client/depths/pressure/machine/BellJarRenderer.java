package io.github.soryyyn.elsewhere.client.depths.pressure.machine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper.FluidRenderState;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.machine.BellJarBlockEntity;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidStateModelSet;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What is under a Bell Jar's glass: the pearl boiling on the plate in the middle, shrinking as it goes, up to four more
 * waiting round it, and the Unstable Matter it made, which falls upward, so it gathers in the dome and grows down.
 */
public class BellJarRenderer implements BlockEntityRenderer<BellJarBlockEntity, BellJarRenderer.State> {
    public static final PartialModel PEARL = PartialModel.of(CreateElsewhere.asResource("block/bell_jar/pearl"));
    /** Where the plate is inside the glass, and how big a pearl is on it: its model is 4 pixels across. */
    private static final float PLATE = 6 / 16F, PEARL_SCALE = 0.75F;
    private static final float[][] WAITING = {{4.5F, 4.5F}, {11.5F, 11.5F}, {11.5F, 4.5F}, {4.5F, 11.5F}};
    /** Inside the dome's lowest step, up to where it narrows, and how far down from there a full tank reaches. */
    private static final float INSET = 3 / 16F, SHOULDER = 11.5F / 16, DEPTH = 4 / 16F;
    /** Inside the narrower steps over it, filled whenever there is any: how far in, from and to, in pixels. */
    private static final float[][] CAPS = {{3.5F, 11.5F, 13}, {4.5F, 13, 14.5F}, {5.5F, 14.5F, 15.5F}};

    public BellJarRenderer(BlockEntityRendererProvider.Context context) {
    }

    /** Loads the class, so the pearl is known before the models load. */
    static void init() {
    }

    public static class State extends BlockEntityRenderState {
        private final List<SuperByteBufferRenderState> pearls = new ArrayList<>();
        private final List<FluidRenderState> matter = new ArrayList<>();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BellJarBlockEntity jar, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(jar, state, crumbling);
        state.pearls.clear();
        state.matter.clear();
        if (jar.boiling())
            pearl(jar, state, 8, 8, PEARL_SCALE * (1 - jar.progress()));
        for (int i = 0; i < Math.min(jar.pearlCount(), WAITING.length); i++)
            pearl(jar, state, WAITING[i][0], WAITING[i][1], PEARL_SCALE);
        float fill = jar.matterLevel(partialTick);
        if (fill <= 0.002F)
            return;
        BlockAndTintGetter tint = level instanceof BlockAndTintGetter getter ? getter : null;
        FluidStateModelSet fluids = Minecraft.getInstance().getModelManager().getFluidStateModelSet();
        for (float[] cap : CAPS)
            state.matter.add(FluidRenderHelper.extractFluidRenderState(tint, state.blockPos, fluids, ElsewhereFluids.UNSTABLE_MATTER,
                DataComponentPatch.EMPTY, cap[0] / 16, cap[1] / 16, cap[0] / 16, 1 - cap[0] / 16, cap[2] / 16, 1 - cap[0] / 16, state.lightCoords, false,
                false));
        state.matter.add(FluidRenderHelper.extractFluidRenderState(tint, state.blockPos, fluids, ElsewhereFluids.UNSTABLE_MATTER,
            DataComponentPatch.EMPTY, INSET, SHOULDER - fill * DEPTH, INSET, 1 - INSET, SHOULDER, 1 - INSET, state.lightCoords, true, false));
    }

    /** A pearl standing on the plate at x and z, in pixels. */
    private static void pearl(BellJarBlockEntity jar, State state, float x, float z, float scale) {
        if (scale <= 0.01F)
            return;
        state.pearls.add(CachedBuffers.partial(PEARL, jar.getBlockState()).translate(x / 16, PLATE, z / 16).scale(scale)
            .translate(-0.5F, 0, -0.5F).light(state.lightCoords).extractRenderState());
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (SuperByteBufferRenderState pearl : state.pearls)
            pearl.submit(RenderTypes.cutoutMovingBlock(), poseStack, collector);
        for (FluidRenderState matter : state.matter)
            matter.submit(poseStack, collector);
    }
}
