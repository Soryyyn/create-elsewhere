package io.github.soryyyn.sticky.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.soryyyn.sticky.flight.CourierBee;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.BeeRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.BeeRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.item.ItemDisplayContext;

/** A Mechanical Bee (the vanilla bee recoloured, {@link MechanicalBeeTextures}) with the stack it carries below it. */
public class CourierBeeRenderer extends BeeRenderer {
    private static final float CARGO_SCALE = 0.5f;
    private final ItemModelResolver items;

    public CourierBeeRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemModelResolver();
    }

    @Override
    public BeeRenderState createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Bee bee, BeeRenderState state, float partialTick) {
        super.extractRenderState(bee, state, partialTick);
        if (state instanceof State courier) {
            courier.cargo.clear();
            if (bee instanceof CourierBee carrier && !carrier.cargo().isEmpty())
                items.updateForNonLiving(courier.cargo, carrier.cargo(), ItemDisplayContext.GROUND, bee);
        }
    }

    @Override
    public Identifier getTextureLocation(BeeRenderState state) {
        return MechanicalBeeTextures.get(super.getTextureLocation(state));
    }

    @Override
    public void submit(BeeRenderState state, PoseStack ms, SubmitNodeCollector queue, CameraRenderState camera) {
        super.submit(state, ms, queue, camera);
        if (!(state instanceof State courier) || courier.cargo.isEmpty())
            return;
        ms.pushPose();
        ms.rotateDegrees(Axis.YP, -state.bodyRot);
        ms.translate(0, -0.18, 0);
        ms.scale(CARGO_SCALE, CARGO_SCALE, CARGO_SCALE);
        courier.cargo.submit(ms, queue, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        ms.popPose();
    }

    public static class State extends BeeRenderState {
        final ItemStackRenderState cargo = new ItemStackRenderState();
    }
}
