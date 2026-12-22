package io.github.soryyyn.elsewhere.client.depths.pressure.machine;

import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBuffer;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.depths.pressure.GaugeRenderer;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CondenserBlockEntity;
import net.minecraft.world.level.CardinalLighting;
import org.jspecify.annotations.Nullable;

/** The needles of a condenser and the lid on its pot. */
public class CondenserRenderer extends GaugeRenderer<CondenserBlockEntity> {
    private static final PartialModel LID = PartialModel.of(CreateElsewhere.asResource("block/condenser/lid"));
    /** Radians the lid tips for a pixel it is up. */
    private static final float TIPS = 0.06F;
    private static final float RIM = 14 / 16F;

    public CondenserRenderer() {
        super(4, 0.5F);
    }

    /** Loads the class, so the lid is known before the models load. */
    static void init() {
    }

    @Override
    protected void addParts(CondenserBlockEntity condenser, State state, float partialTick, @Nullable CardinalLighting lighting) {
        SuperByteBuffer lid = CachedBuffers.partial(LID, condenser.getBlockState());
        if (condenser.getBehaviour(AnimationBehaviour.TYPE) instanceof CondenserLid moves) {
            float up = moves.height(partialTick);
            lid.translate(0.5F, RIM + up / 16, 0.5F).rotateY(moves.side()).rotateX(up * TIPS).rotateY(-moves.side()).translate(-0.5F, -RIM, -0.5F);
        }
        state.parts.add(lid.cardinalLighting(lighting).light(state.lightCoords).extractRenderState());
    }
}
