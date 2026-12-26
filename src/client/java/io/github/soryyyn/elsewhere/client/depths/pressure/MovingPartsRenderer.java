package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBuffer;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.flywheel.lib.transform.Affine;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws a machine's {@link MovingParts} where Flywheel does not. */
final class MovingPartsRenderer<T extends BlockEntity> implements BlockEntityRenderer<T, MovingPartsRenderer.State> {
    private final MovingParts<? super T> parts;

    MovingPartsRenderer(MovingParts<? super T> parts) {
        this.parts = parts;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T machine, State state, float partialTick, Vec3 camera, @Nullable CrumblingOverlay crumbling) {
        state.level = SmartBlockEntityRenderer.extractBase(machine, state, crumbling);
        state.block = machine.getBlockState();
        state.parts.clear();
        parts.place(machine, partialTick, state);
        state.finish();
        state.level = null;
    }

    @Override
    public void submit(State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (SuperByteBufferRenderState part : state.parts)
            part.submit(RenderTypes.cutoutMovingBlock(), stack, collector);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return parts.leaveBlock();
    }

    static final class State extends BlockEntityRenderState implements MovingParts.Stage {
        private final List<SuperByteBufferRenderState> parts = new ArrayList<>();
        private @Nullable Level level;
        private @Nullable BlockState block;
        private @Nullable SuperByteBuffer moving;

        @Override
        public Affine<?> part(PartialModel model, int x, int y, int z) {
            finish();
            int light = x == 0 && y == 0 && z == 0 ? lightCoords : SmartBlockEntityRenderer.getLightCoords(level, blockPos.offset(x, y, z));
            return moving = CachedBuffers.partial(model, block).cardinalLighting(SmartBlockEntityRenderer.getCardinalLighting(level)).light(light);
        }

        /** Create has one buffer for all parts of a model, so each is taken down before the next is asked for. */
        private void finish() {
            if (moving != null)
                parts.add(moving.extractRenderState());
            moving = null;
        }
    }
}
