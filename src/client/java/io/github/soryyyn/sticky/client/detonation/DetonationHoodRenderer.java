package io.github.soryyyn.sticky.client.detonation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.AllPartialModels;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityVisual;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.sticky.client.StickyPartialModels;
import io.github.soryyyn.sticky.detonation.DetonationHoodBlock;
import io.github.soryyyn.sticky.detonation.DetonationHoodBlockEntity;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.SulfurCubeRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Detonation Hood: the shaft turning through it, and under it the glass bell on its rod, lowered onto the basin
 * with the hood's sulfur cube inside (vanilla's own, drawn the way a spawner draws its mob). While the fuse runs the
 * cube holds the TNT it swallowed and swells at the end; the blast squashes it flat and shakes the bell.
 */
public class DetonationHoodRenderer
    implements BlockEntityRenderer<DetonationHoodBlockEntity, DetonationHoodRenderer.State> {
    /** How far the bell goes down: from under the hood to the basin's rim. */
    private static final float TRAVEL = 10 / 16f;
    /** Where the cube stands, up in the hood: a pixel over the bell's open bottom. */
    private static final float CUBE_FLOOR = -5 / 16f;
    /** How tall the cube stands, in blocks. */
    private static final float CUBE_SIZE = 0.5f;
    private static final Map<DetonationHoodBlockEntity, Display> DISPLAYS = new WeakHashMap<>();

    private final EntityRenderDispatcher entities;

    public DetonationHoodRenderer(BlockEntityRendererProvider.Context context) {
        entities = context.entityRenderer();
    }

    /** The cube drawn in a hood, made once from its bucket. */
    private record Display(ItemStack bucket, SulfurCube cube) {
    }

    public static class State extends BlockEntityRenderState {
        SuperByteBufferRenderState shaftNegative;
        SuperByteBufferRenderState shaftPositive;
        SuperByteBufferRenderState bell;
        Direction.Axis axis;
        float angle;
        float drop;
        float shake;
        @Nullable EntityRenderState cube;
        float cubeScale;
        float squash;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DetonationHoodBlockEntity hood, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(hood, state, crumbling);
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(level);
        BlockState blockState = hood.getBlockState();
        state.axis = blockState.getValue(DetonationHoodBlock.HORIZONTAL_AXIS);
        int tint = KineticBlockEntityRenderer.getTintColor(hood);
        Direction negative = Direction.fromAxisAndDirection(state.axis, Direction.AxisDirection.NEGATIVE);
        state.shaftNegative = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, blockState, negative)
            .cardinalLighting(lighting).light(light(level, hood, negative)).color(tint).extractRenderState();
        state.shaftPositive = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, blockState, negative.getOpposite())
            .cardinalLighting(lighting).light(light(level, hood, negative.getOpposite())).color(tint)
            .extractRenderState();
        int below = light(level, hood, Direction.DOWN);
        state.bell = CachedBuffers.partial(StickyPartialModels.DETONATION_HOOD_BELL, blockState)
            .cardinalLighting(lighting).light(below).extractRenderState();
        float time = AnimationTickHolder.getRenderTime(level);
        float offset = KineticBlockEntityVisual.rotationOffset(blockState, state.axis, hood.getBlockPos());
        state.angle = (KineticBlockEntityRenderer.getProgress(time, hood.getSpeed()) + offset) % 360;
        // eased, like a press head
        float bell = hood.bell(partialTick);
        state.drop = TRAVEL * (bell * bell * (3 - 2 * bell));

        if (level != null && hood.blasts() != hood.seenBlasts) {
            if (hood.seenBlasts >= 0)
                hood.blastAt = time;
            hood.seenBlasts = hood.blasts();
        }
        float since = level == null ? 1000 : time - hood.blastAt;
        boolean shaking = since >= 0 && since < 30;
        // flattened by the blast, then wobbling back; the bell rattles a little
        state.squash = shaking ? 0.55f * (float) Math.exp(-since / 6f) * Mth.cos(since * 0.8f) : 0;
        state.shake = shaking ? 0.6f / 16 * (float) Math.exp(-since / 4f) * Mth.sin(since * 2.3f) : 0;

        state.cube = null;
        if (level != null && hood.hasCube()) {
            SulfurCube cube = display(hood, level);
            if (cube != null) {
                cube.setItemSlot(EquipmentSlot.BODY,
                    hood.phase() == DetonationHoodBlockEntity.Phase.LIT ? new ItemStack(Items.TNT) : ItemStack.EMPTY);
                EntityRenderState cubeState = entities.extractEntity(cube, partialTick);
                cubeState.lightCoords = below;
                if (cubeState instanceof SulfurCubeRenderState sulfur)
                    sulfur.fuseRemainingTicks = hood.fuse() > 0 ? hood.fuse() - partialTick + 1 : 0;
                state.cube = cubeState;
                state.cubeScale = CUBE_SIZE / Math.max(cube.getBbWidth(), cube.getBbHeight());
            }
        }
    }

    private static int light(@Nullable Level level, DetonationHoodBlockEntity hood, Direction side) {
        return level != null ? LightCoordsUtil.getLightCoords(level, hood.getBlockPos().relative(side))
            : LightCoordsUtil.FULL_BRIGHT;
    }

    private static @Nullable SulfurCube display(DetonationHoodBlockEntity hood, Level level) {
        Display display = DISPLAYS.get(hood);
        if (display != null && ItemStack.matches(display.bucket(), hood.cube()))
            return display.cube();
        SulfurCube cube = EntityTypes.SULFUR_CUBE.create(level, EntitySpawnReason.LOAD);
        if (cube == null)
            return null;
        // as a spawner does for its mob: drawn, never added to the level
        cube.setId(-1);
        cube.setSilent(true);
        cube.loadFromBucketTag(hood.cube().getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag());
        Vec3 at = Vec3.atBottomCenterOf(hood.getBlockPos().below());
        cube.setPos(at.x, at.y, at.z);
        DISPLAYS.put(hood, new Display(hood.cube().copy(), cube));
        return cube;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.rotateCentered(state.axis, Mth.DEG_TO_RAD * state.angle);
        state.shaftNegative.submit(poseStack, collector);
        state.shaftPositive.submit(poseStack, collector);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(state.shake, -state.drop, state.shake * 0.6f);
        state.bell.submit(poseStack, collector);
        if (state.cube != null) {
            poseStack.translate(0.5f, CUBE_FLOOR, 0.5f);
            float squash = state.squash;
            poseStack.scale(1 + squash * 0.6f, 1 - squash, 1 + squash * 0.6f);
            poseStack.scale(state.cubeScale, state.cubeScale, state.cubeScale);
            entities.submit(state.cube, camera, 0, 0, 0, poseStack, collector);
        }
        poseStack.popPose();
    }
}
