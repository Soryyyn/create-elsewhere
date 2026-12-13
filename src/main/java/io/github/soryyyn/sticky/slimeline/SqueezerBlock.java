package io.github.soryyyn.sticky.slimeline;

import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Presses rotation into the accumulator or pylon it sits on (see {@link SqueezerBlockEntity}); the shaft goes in at its front. */
public class SqueezerBlock extends SlimelinePartBlock implements IBE<SqueezerBlockEntity> {
    public SqueezerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<SqueezerBlockEntity> getBlockEntityClass() {
        return SqueezerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SqueezerBlockEntity> getBlockEntityType() {
        return StickyBlockEntityTypes.SQUEEZER;
    }
}
