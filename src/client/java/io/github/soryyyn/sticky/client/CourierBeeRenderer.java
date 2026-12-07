package io.github.soryyyn.sticky.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zurrtum.create.client.AllPartialModels;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import io.github.soryyyn.sticky.flight.CourierBee;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.BeeRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.BeeRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;

/** A vanilla bee with the package it carries hanging below it. */
public class CourierBeeRenderer extends BeeRenderer {
    private static final float PACKAGE_SCALE = 0.6f;

    public CourierBeeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public BeeRenderState createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Bee bee, BeeRenderState state, float partialTick) {
        super.extractRenderState(bee, state, partialTick);
        if (state instanceof State courier)
            courier.cargo = bee instanceof CourierBee carrier ? packageModel(carrier.cargo(), state.lightCoords) : null;
    }

    private static @Nullable SuperByteBufferRenderState packageModel(ItemStack box, int light) {
        if (box.isEmpty())
            return null;
        PartialModel model = AllPartialModels.PACKAGES.get(BuiltInRegistries.ITEM.getKey(box.getItem()));
        return model == null ? null
            : CachedBuffers.partial(model, Blocks.AIR.defaultBlockState()).light(light).extractRenderState();
    }

    @Override
    public void submit(BeeRenderState state, PoseStack ms, SubmitNodeCollector queue, CameraRenderState camera) {
        super.submit(state, ms, queue, camera);
        if (!(state instanceof State courier) || courier.cargo == null)
            return;
        ms.pushPose();
        ms.rotateDegrees(Axis.YP, -state.bodyRot);
        ms.translate(0, -0.32, 0);
        ms.scale(PACKAGE_SCALE, PACKAGE_SCALE, PACKAGE_SCALE);
        ms.translate(-0.5, 0, -0.5);
        courier.cargo.submit(ms, queue);
        ms.popPose();
    }

    public static class State extends BeeRenderState {
        @Nullable SuperByteBufferRenderState cargo;
    }
}
