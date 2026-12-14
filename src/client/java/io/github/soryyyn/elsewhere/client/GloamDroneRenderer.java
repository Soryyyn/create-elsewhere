package io.github.soryyyn.elsewhere.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.soryyyn.elsewhere.flight.DroneCoat;
import io.github.soryyyn.elsewhere.flight.GloamDrone;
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
 * A Gloam Drone (the vanilla bee recoloured, {@link GloamDroneTextures}) with the stack it carries swinging below
 * it, leaning into curves and drawn smaller where it shrinks away in the sky. While its port's pad lifts it out it is
 * not drawn: the port draws it then (DroneportRenderer).
 */
public class GloamDroneRenderer extends BeeRenderer {
    /** How big the stack is drawn: a block 40% of a block, an item as wide. */
    private static final float CARGO_SCALE = 0.4f;
    /** How far below where the string is tied the stack's top hangs, in blocks. */
    private static final float CARGO_DROP = 0.05f;
    private final ItemModelResolver items;

    public GloamDroneRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemModelResolver();
    }

    @Override
    public BeeRenderState createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Bee drone, BeeRenderState state, float partialTick) {
        super.extractRenderState(drone, state, partialTick);
        if (state instanceof State look) {
            look.cargo.clear();
            if (drone instanceof GloamDrone carrier) {
                if (!carrier.cargo().isEmpty())
                    items.updateForNonLiving(look.cargo, carrier.cargo(), ItemDisplayContext.NONE, drone);
                look.roll = carrier.roll(partialTick);
                look.pitch = carrier.pitch(partialTick);
                look.swingX = carrier.swingX(partialTick);
                look.swingZ = carrier.swingZ(partialTick);
                look.gloam = carrier.gloam(partialTick);
                look.from = carrier.coat(true);
                look.to = carrier.coat(false);
                look.coatShift = carrier.coatShift(partialTick);
                float scale = carrier.drawScale(partialTick);
                look.hidden = scale <= 0;
                state.scale *= Math.max(0.01f, scale);
            }
        }
    }

    @Override
    public Identifier getTextureLocation(BeeRenderState state) {
        if (!(state instanceof State look))
            return GloamDroneTextures.get(super.getTextureLocation(state));
        // changing coat through a portal; turning to Gloam: melting through a block, going in and out of a port
        return GloamDroneTextures.get(super.getTextureLocation(state), look.from, look.to,
            Math.round(look.coatShift * GloamDroneTextures.COAT_STEPS),
            Math.round(look.gloam * GloamDroneTextures.GLOAM_STEPS));
    }

    @Override
    protected void setupRotations(BeeRenderState state, PoseStack ms, float bodyRot, float scale) {
        super.setupRotations(state, ms, bodyRot, scale);
        if (state instanceof State look) {
            // lean around the drone's middle: into curves, nose up when climbing
            ms.translate(0, 0.3, 0);
            ms.rotateDegrees(Axis.ZP, look.roll);
            ms.rotateDegrees(Axis.XP, -look.pitch);
            ms.translate(0, -0.3, 0);
        }
    }

    @Override
    public void submit(BeeRenderState state, PoseStack ms, SubmitNodeCollector queue, CameraRenderState camera) {
        if (state instanceof State look && look.hidden)
            return;
        super.submit(state, ms, queue, camera);
        if (!(state instanceof State look) || look.cargo.isEmpty())
            return;
        ms.pushPose();
        ms.scale(state.scale, state.scale, state.scale);
        // the stack hangs on a short string under the drone and swings out
        ms.translate(0, 0.1, 0);
        ms.rotateDegrees(Axis.ZP, look.swingX * Mth.RAD_TO_DEG);
        ms.rotateDegrees(Axis.XP, -look.swingZ * Mth.RAD_TO_DEG);
        // its model as it is (no ground or hand transform), its middle half its size below its top
        ms.translate(0, -0.1 - CARGO_DROP - CARGO_SCALE / 2, 0);
        ms.rotateDegrees(Axis.YP, -state.bodyRot);
        ms.scale(CARGO_SCALE, CARGO_SCALE, CARGO_SCALE);
        look.cargo.submit(ms, queue, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        ms.popPose();
    }

    public static class State extends BeeRenderState {
        final ItemStackRenderState cargo = new ItemStackRenderState();
        float roll, pitch, swingX, swingZ, gloam, coatShift;
        boolean hidden;
        DroneCoat from = DroneCoat.BRASS, to = DroneCoat.BRASS;
    }
}
