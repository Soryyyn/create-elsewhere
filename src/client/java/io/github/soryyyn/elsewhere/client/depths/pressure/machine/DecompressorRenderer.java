package io.github.soryyyn.elsewhere.client.depths.pressure.machine;

import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.depths.pressure.GaugeRenderer;
import io.github.soryyyn.elsewhere.depths.pressure.machine.DecompressorBlockEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.level.CardinalLighting;
import org.jspecify.annotations.Nullable;

/** The needles of a Decompressor and its hood, frosted over while it pulls. */
public class DecompressorRenderer extends GaugeRenderer<DecompressorBlockEntity> {
    private static final PartialModel HOOD = model("hood"), PULLING = model("hood_pulling");
    /** Pixels from under the block down to the Basin's rim. */
    private static final float TRAVELS = 11;

    public DecompressorRenderer() {
        super(8.5F, 0.5F);
    }

    /** Loads the class, so the hood is known before the models load. */
    static void init() {
    }

    private static PartialModel model(String name) {
        return PartialModel.of(CreateElsewhere.asResource("block/decompressor/" + name));
    }

    @Override
    protected void addParts(DecompressorBlockEntity decompressor, State state, float partialTick, @Nullable CardinalLighting lighting) {
        float down = 0, shake = 0;
        if (decompressor.getBehaviour(AnimationBehaviour.TYPE) instanceof DecompressorHood hood) {
            down = hood.down(partialTick);
            shake = hood.shake() / 16;
        }
        float time = AnimationTickHolder.getRenderTime(decompressor.getLevel());
        int light = SmartBlockEntityRenderer.getLightCoords(decompressor.getLevel(), state.blockPos.below());
        state.parts.add(CachedBuffers.partial(shake > 0 ? PULLING : HOOD, decompressor.getBlockState())
            .translate(shake * Mth.sin(time * 2.3F), -down * TRAVELS / 16, shake * Mth.sin(time * 2.9F + 1))
            .cardinalLighting(lighting).light(light).extractRenderState());
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
