package io.github.soryyyn.elsewhere.client.depths.pressure.machine;

import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBuffer;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.MovingTexture;
import io.github.soryyyn.elsewhere.client.depths.pressure.GaugeRenderer;
import io.github.soryyyn.elsewhere.depths.pressure.Frost;
import io.github.soryyyn.elsewhere.depths.pressure.machine.DecompressorBlockEntity;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.util.Mth;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The hood of a Decompressor, with as much frost on it as the block has filled. */
public class DecompressorRenderer extends GaugeRenderer<DecompressorBlockEntity> {
    private static final PartialModel PULLING = model("hood_pulling");
    private static final MovingTexture MATTER = MovingTexture.block("decompressor_pulling");
    /** The hood for each level of frost. */
    private static final PartialModel[] HOODS = new PartialModel[Frost.THICKEST + 1];
    /** Pixels from under the block down to the Basin's rim. */
    public static final float TRAVELS = 11;

    static {
        for (int level = 0; level <= Frost.THICKEST; level++)
            HOODS[level] = model(level == 0 ? "hood" : "hood_frost_" + level);
    }

    /** Loads the class, so the hood is known before the models load. */
    static void init() {
    }

    private static PartialModel model(String name) {
        return PartialModel.of(CreateElsewhere.asResource("block/decompressor/" + name));
    }

    @Override
    public void extractRenderState(DecompressorBlockEntity decompressor, State state, float partialTick, Vec3 camera,
        @Nullable CrumblingOverlay crumbling) {
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(SmartBlockEntityRenderer.extractBase(decompressor, state, crumbling));
        state.parts.clear();
        float down = 0, shake = 0;
        int frost = 0;
        if (decompressor.getBehaviour(AnimationBehaviour.TYPE) instanceof DecompressorHood hood) {
            down = hood.down(partialTick);
            shake = hood.shake();
            frost = hood.frost();
        }
        float time = AnimationTickHolder.getRenderTime(decompressor.getLevel());
        int light = SmartBlockEntityRenderer.getLightCoords(decompressor.getLevel(), state.blockPos.below());
        state.parts.add(hood(decompressor.getBlockState(), frost, down * TRAVELS / 16, shake, time).cardinalLighting(lighting).light(light)
            .extractRenderState());
    }

    /**
     * One that is ready to pull, for a picture on a screen.
     *
     * @param down   blocks it has come down
     * @param pulled how much of its stroke is behind it, 0 while it does not pull
     */
    public static SuperByteBuffer hood(float down, float pulled, float time) {
        return hood(PressureMachines.DECOMPRESSOR.defaultBlockState(), Frost.THICKEST, down, pulled > 0 ? DecompressorHood.shake(pulled) : 0, time);
    }

    private static SuperByteBuffer hood(BlockState decompressor, int frost, float down, float shake, float time) {
        if (shake > 0)
            MATTER.shows();
        return CachedBuffers.partial(shake > 0 ? PULLING : HOODS[frost], decompressor)
            .translate(shake / 16 * Mth.sin(time * 2.3F), -down, shake / 16 * Mth.sin(time * 2.9F + 1));
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
