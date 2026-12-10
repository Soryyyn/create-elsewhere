package io.github.soryyyn.sticky.bumper;

import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Keeps the bumper in its level's list (for bearings swinging past) and squishes its pad when something bounces. */
public class SlimeBumperBlockEntity extends SmartBlockEntity {
    /** How long the pad squishes, in ticks. */
    public static final int SQUISH_TICKS = 8;
    static final int SQUISH_EVENT = 1;

    private int squish;
    long lastBounce = Long.MIN_VALUE;

    public SlimeBumperBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.SLIME_BUMPER, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    @Override
    public void initialize() {
        super.initialize();
        SlimeBumpers.add(level, worldPosition);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        SlimeBumpers.remove(level, worldPosition);
    }

    @Override
    public void tick() {
        super.tick();
        if (squish > 0)
            squish--;
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id == SQUISH_EVENT) {
            squish = SQUISH_TICKS;
            return true;
        }
        return super.triggerEvent(id, param);
    }

    /** How squished the pad is: 0 at rest, 1 flattest, a quick squish and a slower wobble back. */
    public float squish(float partialTick) {
        if (squish <= 0)
            return 0;
        float t = 1 - (squish - partialTick) / SQUISH_TICKS;
        return Mth.sin(t * Mth.PI) * (1 - t * 0.5f);
    }
}
