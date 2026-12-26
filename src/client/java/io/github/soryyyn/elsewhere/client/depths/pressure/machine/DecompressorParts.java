package io.github.soryyyn.elsewhere.client.depths.pressure.machine;

import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBuffer;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.flywheel.lib.transform.Affine;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.MovingTexture;
import io.github.soryyyn.elsewhere.client.depths.pressure.MovingParts;
import io.github.soryyyn.elsewhere.depths.pressure.Frost;
import io.github.soryyyn.elsewhere.depths.pressure.machine.DecompressorBlockEntity;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/** The hood of a Decompressor, with as much frost on it as the block has filled. */
public final class DecompressorParts implements MovingParts<DecompressorBlockEntity> {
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

    private static PartialModel model(String name) {
        return PartialModel.of(CreateElsewhere.asResource("block/decompressor/" + name));
    }

    @Override
    public void place(DecompressorBlockEntity decompressor, float partialTick, Stage stage) {
        float down = 0, shake = 0;
        int frost = 0;
        if (decompressor.getBehaviour(AnimationBehaviour.TYPE) instanceof DecompressorHood hood) {
            down = hood.down(partialTick);
            shake = hood.shake();
            frost = hood.frost();
        }
        move(stage.part(hood(frost, shake), Direction.DOWN), down * TRAVELS / 16, shake, AnimationTickHolder.getRenderTime(decompressor.getLevel()));
    }

    /**
     * One that is ready to pull, for a picture on a screen.
     *
     * @param down   blocks it has come down
     * @param pulled how much of its stroke is behind it, 0 while it does not pull
     */
    public static SuperByteBuffer hood(float down, float pulled, float time) {
        float shake = pulled > 0 ? DecompressorHood.shake(pulled) : 0;
        SuperByteBuffer hood = CachedBuffers.partial(hood(Frost.THICKEST, shake), PressureMachines.DECOMPRESSOR.defaultBlockState());
        move(hood, down, shake, time);
        return hood;
    }

    private static PartialModel hood(int frost, float shake) {
        if (shake > 0)
            MATTER.shows();
        return shake > 0 ? PULLING : HOODS[frost];
    }

    private static void move(Affine<?> hood, float down, float shake, float time) {
        hood.translate(shake / 16 * Mth.sin(time * 2.3F), -down, shake / 16 * Mth.sin(time * 2.9F + 1));
    }

    @Override
    public boolean leaveBlock() {
        return true;
    }
}
