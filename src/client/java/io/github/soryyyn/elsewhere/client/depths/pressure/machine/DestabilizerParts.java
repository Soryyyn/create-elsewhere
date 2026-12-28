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
import io.github.soryyyn.elsewhere.depths.pressure.machine.DestabilizerBlockEntity;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/** The hood of a Destabilizer, with moving matter in its window while it pulls. */
public final class DestabilizerParts implements MovingParts<DestabilizerBlockEntity> {
    private static final PartialModel HOOD = model("hood"), PULLING = model("hood_pulling");
    private static final MovingTexture MATTER = MovingTexture.block("destabilizer_pulling");
    /** Pixels from under the block down to the Basin's rim. */
    public static final float TRAVELS = 11;

    private static PartialModel model(String name) {
        return PartialModel.of(CreateElsewhere.asResource("block/destabilizer/" + name));
    }

    @Override
    public void place(DestabilizerBlockEntity destabilizer, float partialTick, Stage stage) {
        float down = 0, shake = 0;
        if (destabilizer.getBehaviour(AnimationBehaviour.TYPE) instanceof DestabilizerHood hood) {
            down = hood.down(partialTick);
            shake = hood.shake();
        }
        move(stage.part(hood(shake), Direction.DOWN), down * TRAVELS / 16, shake, AnimationTickHolder.getRenderTime(destabilizer.getLevel()));
    }

    /**
     * One for a picture on a screen.
     *
     * @param down   blocks it has come down
     * @param pulled how much of its stroke is behind it, 0 while it does not pull
     */
    public static SuperByteBuffer hood(float down, float pulled, float time) {
        float shake = pulled > 0 ? DestabilizerHood.shake(pulled) : 0;
        SuperByteBuffer hood = CachedBuffers.partial(hood(shake), PressureMachines.DESTABILIZER.defaultBlockState());
        move(hood, down, shake, time);
        return hood;
    }

    private static PartialModel hood(float shake) {
        if (shake > 0)
            MATTER.shows();
        return shake > 0 ? PULLING : HOOD;
    }

    private static void move(Affine<?> hood, float down, float shake, float time) {
        hood.translate(shake / 16 * Mth.sin(time * 2.3F), -down, shake / 16 * Mth.sin(time * 2.9F + 1));
    }

    @Override
    public boolean leaveBlock() {
        return true;
    }
}
