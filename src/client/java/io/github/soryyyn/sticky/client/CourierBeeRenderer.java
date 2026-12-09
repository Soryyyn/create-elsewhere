package io.github.soryyyn.sticky.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.soryyyn.sticky.flight.BeeCoat;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * A Mechanical Bee (the vanilla bee recoloured, {@link MechanicalBeeTextures}) with the stack it carries swinging below
 * it, leaning into curves and drawn smaller where it pops out of a hive or shrinks away in the sky.
 */
public class CourierBeeRenderer extends BeeRenderer {
    /** How big the stack is drawn: a block 40% of a block, an item as wide. */
    private static final float CARGO_SCALE = 0.4f;
    /** How far below where the string is tied the stack's top hangs, in blocks. */
    private static final float CARGO_DROP = 0.05f;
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
            if (bee instanceof CourierBee carrier) {
                if (!carrier.cargo().isEmpty())
                    items.updateForNonLiving(courier.cargo, carrier.cargo(), ItemDisplayContext.NONE, bee);
                courier.roll = carrier.roll(partialTick);
                courier.pitch = carrier.pitch(partialTick);
                courier.swingX = carrier.swingX(partialTick);
                courier.swingZ = carrier.swingZ(partialTick);
                courier.honey = carrier.honey(partialTick);
                courier.from = carrier.coat(true);
                courier.to = carrier.coat(false);
                courier.coatShift = carrier.coatShift(partialTick);
                state.scale *= Math.max(0.01f, carrier.drawScale(partialTick));
            }
        }
    }

    @Override
    public Identifier getTextureLocation(BeeRenderState state) {
        if (!(state instanceof State courier))
            return MechanicalBeeTextures.get(super.getTextureLocation(state));
        // changing coat through a portal; turning to honey: melting through a block, going in and out of a hive
        return MechanicalBeeTextures.get(super.getTextureLocation(state), courier.from, courier.to,
            Math.round(courier.coatShift * MechanicalBeeTextures.COAT_STEPS),
            Math.round(courier.honey * MechanicalBeeTextures.HONEY_STEPS));
    }

    @Override
    protected void setupRotations(BeeRenderState state, PoseStack ms, float bodyRot, float scale) {
        super.setupRotations(state, ms, bodyRot, scale);
        if (state instanceof State courier) {
            // lean around the bee's middle: into curves, nose up when climbing
            ms.translate(0, 0.3, 0);
            ms.rotateDegrees(Axis.ZP, courier.roll);
            ms.rotateDegrees(Axis.XP, -courier.pitch);
            ms.translate(0, -0.3, 0);
        }
    }

    @Override
    public void submit(BeeRenderState state, PoseStack ms, SubmitNodeCollector queue, CameraRenderState camera) {
        super.submit(state, ms, queue, camera);
        if (!(state instanceof State courier) || courier.cargo.isEmpty())
            return;
        ms.pushPose();
        ms.scale(state.scale, state.scale, state.scale);
        // the stack hangs on a short string under the bee and swings out
        ms.translate(0, 0.1, 0);
        ms.rotateDegrees(Axis.ZP, courier.swingX * Mth.RAD_TO_DEG);
        ms.rotateDegrees(Axis.XP, -courier.swingZ * Mth.RAD_TO_DEG);
        // its model as it is (no ground or hand transform), its middle half its size below its top
        ms.translate(0, -0.1 - CARGO_DROP - CARGO_SCALE / 2, 0);
        ms.rotateDegrees(Axis.YP, -state.bodyRot);
        ms.scale(CARGO_SCALE, CARGO_SCALE, CARGO_SCALE);
        courier.cargo.submit(ms, queue, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        ms.popPose();
    }

    public static class State extends BeeRenderState {
        final ItemStackRenderState cargo = new ItemStackRenderState();
        float roll, pitch, swingX, swingZ, honey, coatShift;
        BeeCoat from = BeeCoat.BRASS, to = BeeCoat.BRASS;
    }
}
