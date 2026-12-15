package io.github.soryyyn.elsewhere.client.abyssal;

import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SpriteShiftEntry;
import com.zurrtum.create.client.catnip.render.SuperByteBuffer;
import com.zurrtum.create.client.content.contraptions.pulley.AbstractPulleyRenderer;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import io.github.soryyyn.elsewhere.abyssal.AbyssalPulleyBlock;
import io.github.soryyyn.elsewhere.abyssal.AbyssalPulleyBlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction.Axis;

/** Draws the Abyssal Pulley's coil and hose when Flywheel doesn't (see {@link AbyssalPulleyVisual}). */
public class AbyssalPulleyRenderer extends AbstractPulleyRenderer<AbyssalPulleyBlockEntity> {
    public AbyssalPulleyRenderer(BlockEntityRendererProvider.Context context) {
        super(context, AbyssalPulleyModels.HOSE_HALF, AbyssalPulleyModels.NOZZLE_HALF);
    }

    @Override
    protected Axis getShaftAxis(AbyssalPulleyBlockEntity pulley) {
        return pulley.getBlockState().getValue(AbyssalPulleyBlock.HORIZONTAL_FACING).getClockWise().getAxis();
    }

    @Override
    protected PartialModel getCoil() {
        return AbyssalPulleyModels.COIL;
    }

    @Override
    protected SuperByteBuffer renderRope(AbyssalPulleyBlockEntity pulley) {
        return CachedBuffers.partial(AbyssalPulleyModels.HOSE, pulley.getBlockState());
    }

    @Override
    protected SuperByteBuffer renderMagnet(AbyssalPulleyBlockEntity pulley) {
        return CachedBuffers.partial(AbyssalPulleyModels.NOZZLE, pulley.getBlockState());
    }

    @Override
    protected float getOffset(AbyssalPulleyBlockEntity pulley, float partialTicks) {
        return pulley.interpolatedOffset(partialTicks);
    }

    @Override
    protected SpriteShiftEntry getCoilShift() {
        return AbyssalPulleyModels.COIL_SHIFT;
    }

    @Override
    protected boolean isRunning(AbyssalPulleyBlockEntity pulley) {
        return true;
    }
}
