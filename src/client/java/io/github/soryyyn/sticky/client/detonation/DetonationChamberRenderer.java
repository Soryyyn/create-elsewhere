package io.github.soryyyn.sticky.client.detonation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import io.github.soryyyn.sticky.detonation.DetonationChamberBlockEntity;
import io.github.soryyyn.sticky.detonation.DetonationChamberInventory;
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
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Inside a Detonation Chamber: its sulfur cube sitting on the floor (vanilla's own, drawn the way a spawner draws its
 * mob), with the TNT it swallowed in it while the fuse runs and swelling at the end, squashed flat by the blast and
 * wobbling back; and the batch lying on the floor round it.
 */
public class DetonationChamberRenderer
    implements BlockEntityRenderer<DetonationChamberBlockEntity, DetonationChamberRenderer.State> {
    /** How tall the cube stands, in blocks. */
    private static final float CUBE_SIZE = 0.5f;
    /** Where the floor is. */
    private static final float FLOOR = 3 / 16f;
    private static final Map<DetonationChamberBlockEntity, Display> DISPLAYS = new WeakHashMap<>();

    private final EntityRenderDispatcher entities;
    private final ItemModelResolver items;

    public DetonationChamberRenderer(BlockEntityRendererProvider.Context context) {
        entities = context.entityRenderer();
        items = context.itemModelResolver();
    }

    /** The cube drawn in a chamber, made once from its bucket. */
    private record Display(ItemStack bucket, SulfurCube cube) {
    }

    public static class State extends BlockEntityRenderState {
        @Nullable EntityRenderState cube;
        float cubeScale;
        float squash;
        final ItemStackRenderState batch = new ItemStackRenderState();
        int batchPiles;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DetonationChamberBlockEntity chamber, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(chamber, state, partialTick, camera, crumbling);
        Level level = chamber.getLevel();
        state.cube = null;
        state.batchPiles = 0;
        if (level == null)
            return;
        float time = AnimationTickHolder.getRenderTime(level);
        if (chamber.blasts() != chamber.seenBlasts) {
            if (chamber.seenBlasts >= 0)
                chamber.blastAt = time;
            chamber.seenBlasts = chamber.blasts();
        }
        // flattened by the blast, then wobbling back
        float since = time - chamber.blastAt;
        state.squash = since >= 0 && since < 30 ? 0.55f * (float) Math.exp(-since / 6f) * Mth.cos(since * 0.8f) : 0;
        if (chamber.hasCube()) {
            SulfurCube cube = display(chamber, level);
            if (cube != null) {
                cube.setItemSlot(EquipmentSlot.BODY, chamber.fuse() >= 0 ? new ItemStack(Items.TNT) : ItemStack.EMPTY);
                EntityRenderState cubeState = entities.extractEntity(cube, partialTick);
                cubeState.lightCoords = state.lightCoords;
                if (cubeState instanceof SulfurCubeRenderState sulfur)
                    sulfur.fuseRemainingTicks = chamber.fuse() > 0 ? chamber.fuse() - partialTick + 1 : 0;
                state.cube = cubeState;
                state.cubeScale = CUBE_SIZE / Math.max(cube.getBbWidth(), cube.getBbHeight());
            }
        }
        ItemStack batch = chamber.inventory.getItem(DetonationChamberInventory.BATCH);
        if (!batch.isEmpty()) {
            items.updateForTopItem(state.batch, batch, ItemDisplayContext.FIXED, level, null, 0);
            state.batchPiles = Math.min(4, Mth.ceil(batch.getCount() / 16f));
        }
    }

    private static @Nullable SulfurCube display(DetonationChamberBlockEntity chamber, Level level) {
        Display display = DISPLAYS.get(chamber);
        if (display != null && ItemStack.matches(display.bucket(), chamber.cube()))
            return display.cube();
        SulfurCube cube = EntityTypes.SULFUR_CUBE.create(level, EntitySpawnReason.LOAD);
        if (cube == null)
            return null;
        // as a spawner does for its mob: drawn, never added to the level
        cube.setId(-1);
        cube.setSilent(true);
        cube.loadFromBucketTag(chamber.cube().getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag());
        Vec3 at = Vec3.atBottomCenterOf(chamber.getBlockPos());
        cube.setPos(at.x, at.y + FLOOR, at.z);
        DISPLAYS.put(chamber, new Display(chamber.cube().copy(), cube));
        return cube;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        // the batch: up to four piles lying flat in the corners of the floor
        for (int i = 0; i < state.batchPiles; i++) {
            poseStack.pushPose();
            float x = (i % 2 == 0) ? 0.3f : 0.7f, z = (i < 2) ? 0.3f : 0.7f;
            poseStack.translate(x, FLOOR + 0.01f, z);
            poseStack.rotateDegrees(Axis.YP, i * 67 + 20);
            poseStack.rotateDegrees(Axis.XP, 90);
            poseStack.scale(0.3f, 0.3f, 0.3f);
            state.batch.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
        if (state.cube == null)
            return;
        poseStack.pushPose();
        poseStack.translate(0.5f, FLOOR, 0.5f);
        float squash = state.squash;
        poseStack.scale(1 + squash * 0.6f, 1 - squash, 1 + squash * 0.6f);
        poseStack.scale(state.cubeScale, state.cubeScale, state.cubeScale);
        entities.submit(state.cube, camera, 0, 0, 0, poseStack, collector);
        poseStack.popPose();
    }
}
