package io.github.soryyyn.elsewhere.client.abyssal;

import com.zurrtum.create.client.catnip.render.SpriteShiftEntry;
import com.zurrtum.create.client.content.contraptions.pulley.AbstractPulleyVisual;
import com.zurrtum.create.client.content.processing.burner.ScrollInstance;
import com.zurrtum.create.client.flywheel.api.instance.Instancer;
import com.zurrtum.create.client.flywheel.api.visualization.VisualizationContext;
import com.zurrtum.create.client.flywheel.lib.instance.InstanceTypes;
import com.zurrtum.create.client.flywheel.lib.instance.TransformedInstance;
import com.zurrtum.create.client.flywheel.lib.model.Models;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.render.AllInstanceTypes;
import io.github.soryyyn.elsewhere.abyssal.AbyssalPulleyBlockEntity;

/** The Abyssal Pulley's coil and hose under Flywheel, like the Hose Pulley's. */
public class AbyssalPulleyVisual extends AbstractPulleyVisual<AbyssalPulleyBlockEntity> {
    public AbyssalPulleyVisual(VisualizationContext context, AbyssalPulleyBlockEntity pulley, float partialTick) {
        super(context, pulley, partialTick);
    }

    private Instancer<TransformedInstance> part(PartialModel model) {
        return instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.chunkPartial(model));
    }

    @Override
    protected Instancer<TransformedInstance> getRopeModel() {
        return part(AbyssalPulleyModels.HOSE);
    }

    @Override
    protected Instancer<TransformedInstance> getMagnetModel() {
        return part(AbyssalPulleyModels.NOZZLE);
    }

    @Override
    protected Instancer<TransformedInstance> getHalfMagnetModel() {
        return part(AbyssalPulleyModels.NOZZLE_HALF);
    }

    @Override
    protected Instancer<ScrollInstance> getCoilModel() {
        return instancerProvider().instancer(AllInstanceTypes.SCROLLING, Models.chunkPartial(AbyssalPulleyModels.COIL));
    }

    @Override
    protected Instancer<TransformedInstance> getHalfRopeModel() {
        return part(AbyssalPulleyModels.HOSE_HALF);
    }

    @Override
    protected float getOffset(float partialTick) {
        return blockEntity.interpolatedOffset(partialTick);
    }

    @Override
    protected boolean isRunning() {
        return true;
    }

    @Override
    protected SpriteShiftEntry getCoilAnimation() {
        return AbyssalPulleyModels.COIL_SHIFT;
    }
}
