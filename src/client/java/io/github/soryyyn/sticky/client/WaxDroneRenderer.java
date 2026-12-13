package io.github.soryyyn.sticky.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.flight.DroneCoat;
import io.github.soryyyn.sticky.flight.WaxDrone;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * A Wax Drone ({@link WaxDroneModel}, its texture recoloured per coat by {@link WaxDroneTextures}) with the stack it
 * carries held in its claws below it, leaning into curves and shrinking away in the sky. While the pad lifts it out of
 * its port it isn't drawn: the port draws it.
 */
public class WaxDroneRenderer extends MobRenderer<WaxDrone, WaxDroneRenderer.State, WaxDroneModel> {
    /** The drone's own texture, in brass: the other coats and wax are recoloured from it. */
    public static final Identifier TEXTURE = CreateSticky.asResource("textures/entity/wax_drone/wax_drone.png");
    /** How big the stack is drawn: a block a third of a block, an item as wide. */
    private static final float CARGO_SCALE = 0.32f;
    /** Where the claws hold the stack's top, in blocks above the drone's feet. */
    private static final float CLAWS = 0.06f;
    private final ItemModelResolver items;

    public WaxDroneRenderer(EntityRendererProvider.Context context) {
        super(context, new WaxDroneModel(context.bakeLayer(WaxDroneModel.LAYER)), 0.25f);
        items = context.getItemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(WaxDrone drone, State state, float partialTick) {
        super.extractRenderState(drone, state, partialTick);
        state.cargo.clear();
        if (!drone.cargo().isEmpty())
            items.updateForNonLiving(state.cargo, drone.cargo(), ItemDisplayContext.NONE, drone);
        state.roll = drone.roll(partialTick);
        state.pitch = drone.pitch(partialTick);
        state.swingX = drone.swingX(partialTick);
        state.swingZ = drone.swingZ(partialTick);
        state.wax = drone.wax(partialTick);
        state.from = drone.coat(true);
        state.to = drone.coat(false);
        state.coatShift = drone.coatShift(partialTick);
        state.docked = false;
        state.clawsShut = drone.cargo().isEmpty() ? 0 : 1;
        state.keyTurn = state.ageInTicks * 0.3f;
        state.scale *= Math.max(0.001f, drone.drawScale(partialTick));
    }

    @Override
    public Identifier getTextureLocation(State state) {
        // changing coat through a portal; turning to wax while it melts through a block
        return WaxDroneTextures.get(TEXTURE, state.from, state.to,
            Math.round(state.coatShift * WaxDroneTextures.COAT_STEPS),
            Math.round(state.wax * WaxDroneTextures.WAX_STEPS));
    }

    @Override
    protected void setupRotations(State state, PoseStack ms, float bodyRot, float scale) {
        super.setupRotations(state, ms, bodyRot, scale);
        // lean around the drone's middle: into curves, nose up when climbing
        ms.translate(0, 0.25, 0);
        ms.rotateDegrees(Axis.ZP, state.roll);
        ms.rotateDegrees(Axis.XP, -state.pitch);
        ms.translate(0, -0.25, 0);
    }

    @Override
    public void submit(State state, PoseStack ms, SubmitNodeCollector queue, CameraRenderState camera) {
        if (state.scale < 0.01f)
            return;
        super.submit(state, ms, queue, camera);
        if (state.cargo.isEmpty())
            return;
        ms.pushPose();
        ms.scale(state.scale, state.scale, state.scale);
        // held in the claws under the belly, swinging a little with them
        ms.translate(0, CLAWS, 0);
        ms.rotateDegrees(Axis.ZP, state.swingX * 0.4f * Mth.RAD_TO_DEG);
        ms.rotateDegrees(Axis.XP, -state.swingZ * 0.4f * Mth.RAD_TO_DEG);
        // its model as it is (no ground or hand transform), its middle half its size below its top
        ms.translate(0, -CARGO_SCALE / 2, 0);
        ms.rotateDegrees(Axis.YP, -state.bodyRot);
        ms.scale(CARGO_SCALE, CARGO_SCALE, CARGO_SCALE);
        state.cargo.submit(ms, queue, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        ms.popPose();
    }

    public static class State extends LivingEntityRenderState {
        public final ItemStackRenderState cargo = new ItemStackRenderState();
        public float roll, pitch, swingX, swingZ, wax, coatShift;
        public DroneCoat from = DroneCoat.BRASS, to = DroneCoat.BRASS;
        /** Sitting on its port's pad: wings folded, key still. */
        public boolean docked;
        /** How far the key has turned, in radians. */
        public float keyTurn;
        /** 1 with the claws closed round a stack, 0 open. */
        public float clawsShut;
    }
}
