package io.github.soryyyn.elsewhere.client.droneport;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.GloamDroneTextures;
import io.github.soryyyn.elsewhere.droneport.DroneportBlock;
import io.github.soryyyn.elsewhere.droneport.DroneportBlockEntity;
import io.github.soryyyn.elsewhere.flight.DroneCoat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.animal.bee.AdultBeeModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.state.BeeRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What moves in a Droneport: the two hatch flaps swinging up and out, the pad on its spring, the Gloam Drone docked on
 * the pad (one is drawn, however many live there), a stack dropped in falling through the hatch, and the Gloam, seen
 * through the windows (a see-through fluid box from the floor up to the fill level, gliding when it changes, as in
 * Create's tanks). The casing, windows and rim are the block's model; the flaps, pad and spring are partial
 * models in {@code models/block/droneport/}. It runs on the times the server sends ({@link DroneportBlockEntity#pad},
 * {@link DroneportBlockEntity#hatchOpen}), the same clock the drone's path runs on.
 */
public class DroneportRenderer implements BlockEntityRenderer<DroneportBlockEntity, DroneportRenderer.State> {
    public static final PartialModel HATCH_LEFT = PartialModel.of(CreateElsewhere.asResource("block/droneport/hatch_left"));
    public static final PartialModel HATCH_RIGHT = PartialModel.of(CreateElsewhere.asResource("block/droneport/hatch_right"));
    public static final PartialModel PAD = PartialModel.of(CreateElsewhere.asResource("block/droneport/pad"));
    public static final PartialModel SPRING = PartialModel.of(CreateElsewhere.asResource("block/droneport/spring"));

    /** The inside of the port, in blocks: the walls (1 px in from the windows), the floor and the rim. */
    private static final float WALL = 2.01f / 16;
    private static final float FLOOR = 2 / 16f;
    private static final float RIM = 14 / 16f;
    /** How much of the Gloam's colour covers what is behind it, out of 255. */
    private static final int GLOAM_ALPHA = 0x90;
    /** The hinges of the flaps (x, in blocks, in the model facing north) and how far they open, in degrees. */
    private static final float LEFT_HINGE = 3 / 16f, RIGHT_HINGE = 13 / 16f, TOP = 1, FLAP_OPEN = 115;
    /**
     * Where the pad's top is, in blocks above the port's bottom: down in the Gloam, and up in the hatch (where the drone's
     * feet are as it leaves, {@link DroneportBlockEntity#launchPoint}). The pad is 1 px thick.
     */
    private static final float PAD_DOWN = 5 / 16f, PAD_UP = 1.1f, PAD_THICK = 1 / 16f;
    /** Where a dropped stack starts falling (under a drone hovering over the hatch) and where it is gone. */
    private static final float DROP_FROM = 1.95f, DROP_TO = 0.4f, DROP_SCALE = 0.32f;

    /** The vanilla bee's texture: the drone is it recoloured ({@link GloamDroneTextures}). */
    private static final Identifier BEE_TEXTURE = Identifier.withDefaultNamespace("textures/entity/bee/bee.png");

    private final DockedBee drone;
    private final ItemModelResolver items;

    /** Loads the partial models: called once, before models load. */
    public static void init() {
    }

    public DroneportRenderer(BlockEntityRendererProvider.Context context) {
        drone = new DockedBee(context.bakeLayer(ModelLayers.BEE));
        items = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public FluidRenderHelper.@Nullable FluidRenderState fluid;
        @Nullable SuperByteBufferRenderState hatchLeft, hatchRight, pad, spring;
        float padTop, yaw;
        final BeeRenderState drone = new BeeRenderState();
        DroneCoat coat = DroneCoat.BRASS;
        boolean docked;
        int insideLight;
        final ItemStackRenderState dropped = new ItemStackRenderState();
        float droppedY, droppedSpin;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DroneportBlockEntity port, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(port, state, partialTick, camera, crumbling);
        state.fluid = null;
        state.hatchLeft = state.hatchRight = state.pad = state.spring = null;
        state.docked = false;
        state.dropped.clear();
        if (!(port.getLevel() instanceof ClientLevel level))
            return;
        BlockState blockState = port.getBlockState();
        Direction facing = blockState.getValue(DroneportBlock.FACING);
        state.yaw = -facing.toYRot();
        float yawRad = state.yaw * Mth.DEG_TO_RAD;
        int light = LightCoordsUtil.getLightCoords(level, port.getBlockPos().above());
        state.insideLight = light;
        long now = level.getGameTime();

        // the hatch: two flaps, each swinging up and out about its hinge
        float open = port.hatchOpen(now, partialTick);
        float swing = FLAP_OPEN * Mth.DEG_TO_RAD * ease(open);
        state.hatchLeft = CachedBuffers.partial(HATCH_LEFT, blockState).rotateYCentered(yawRad)
            .rotateZAround(swing, LEFT_HINGE, TOP, 0).light(light).extractRenderState();
        state.hatchRight = CachedBuffers.partial(HATCH_RIGHT, blockState).rotateYCentered(yawRad)
            .rotateZAround(-swing, RIGHT_HINGE, TOP, 0).light(light).extractRenderState();

        // the pad on its spring, from the floor up
        DroneportBlockEntity.Pad pad = port.pad(now, partialTick);
        state.padTop = Mth.lerp(pad.height(), PAD_DOWN, PAD_UP);
        float padBottom = state.padTop - PAD_THICK;
        state.pad = CachedBuffers.partial(PAD, blockState).translate(0, padBottom, 0).light(light)
            .extractRenderState();
        state.spring = CachedBuffers.partial(SPRING, blockState).translate(0, FLOOR, 0)
            .scale(1, Math.max(0.01f, padBottom - FLOOR), 1).light(light).extractRenderState();

        // the drone on it: sitting still, wings folded
        state.docked = pad.drone();
        if (state.docked) {
            BeeRenderState drone = state.drone;
            drone.ageInTicks = (now % 24000) + partialTick;
            drone.isOnGround = true;
            drone.hasStinger = true;
            state.coat = DroneCoat.of(level.dimension());
        }

        // a stack dropped in through the hatch, falling into the Gloam
        DroneportBlockEntity.Dropping dropping = port.dropping(now, partialTick);
        if (dropping != null) {
            items.updateForTopItem(state.dropped, dropping.stack(), ItemDisplayContext.FIXED, level, null,
                (int) port.getBlockPos().asLong());
            float fallen = dropping.fallen();
            state.droppedY = Mth.lerp(fallen * fallen, DROP_FROM, DROP_TO);
            state.droppedSpin = fallen * 90;
        }

        // the Gloam: it falls upward, so it hangs from the rim and its surface goes down as it fills
        FluidStack stack = port.gloam().getFluid();
        if (stack.isEmpty())
            return;
        float surface = RIM - port.shownGloam(partialTick) * (RIM - FLOOR);
        if (surface >= RIM - 0.01f)
            return;
        FluidRenderHelper.FluidRenderState fluid = FluidRenderHelper.extractFluidRenderState(level,
            port.getBlockPos(), Minecraft.getInstance().getModelManager().getFluidStateModelSet(), stack.getFluid(),
            stack.getComponentChanges(), WALL, surface, WALL, 1 - WALL, RIM, 1 - WALL, light, true, false);
        state.fluid = new FluidRenderHelper.FluidRenderState(RenderTypes.translucentMovingBlock(),
            fluid.fluidTexture(), fluid.tint() & 0xFFFFFF | GLOAM_ALPHA << 24, fluid.lightEmission(), fluid.xMin(),
            fluid.yMin(), fluid.zMin(), fluid.xMax(), fluid.yMax(), fluid.zMax(), fluid.lightCoords(), true, false);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (SuperByteBufferRenderState part : new SuperByteBufferRenderState[]{state.hatchLeft, state.hatchRight,
            state.pad, state.spring})
            if (part != null)
                part.submit(poseStack, collector);
        if (state.docked) {
            // drawn as the drone entity is: its feet on the pad, facing out of the port's front
            poseStack.pushPose();
            poseStack.translate(0.5f, state.padTop, 0.5f);
            poseStack.rotateDegrees(Axis.YP, state.yaw + 180);
            poseStack.scale(-1, -1, 1);
            poseStack.translate(0, -1.501f, 0);
            collector.submitModel(drone, state.drone, poseStack,
                drone.renderType(GloamDroneTextures.get(BEE_TEXTURE, state.coat, state.coat, 0, 0)),
                state.insideLight, OverlayTexture.NO_OVERLAY, -1, null, 0);
            poseStack.popPose();
        }
        if (!state.dropped.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.5f, state.droppedY, 0.5f);
            poseStack.rotateDegrees(Axis.YP, state.droppedSpin);
            poseStack.scale(DROP_SCALE, DROP_SCALE, DROP_SCALE);
            state.dropped.submit(poseStack, collector, state.insideLight, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
        if (state.fluid != null)
            state.fluid.submit(poseStack, collector);
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    /** The vanilla bee sitting in the port: its wings folded back along its body, so they stay inside the walls. */
    private static final class DockedBee extends AdultBeeModel {
        private static final float FOLDED = 1.2f;
        private final ModelPart rightWing, leftWing;

        DockedBee(ModelPart root) {
            super(root);
            rightWing = bone.getChild("right_wing");
            leftWing = bone.getChild("left_wing");
        }

        @Override
        public void setupAnim(BeeRenderState state) {
            super.setupAnim(state);
            rightWing.yRot = FOLDED;
            leftWing.yRot = -FOLDED;
        }
    }
}
