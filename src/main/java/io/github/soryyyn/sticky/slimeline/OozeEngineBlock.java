package io.github.soryyyn.sticky.slimeline;

import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Turns the charge of the Slime Accumulator it sits on back into rotation (see {@link OozeEngineBlockEntity}). */
public class OozeEngineBlock extends AccumulatorPartBlock implements IBE<OozeEngineBlockEntity> {
    public OozeEngineBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hideStressImpact() {
        return true;
    }

    @Override
    public Class<OozeEngineBlockEntity> getBlockEntityClass() {
        return OozeEngineBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends OozeEngineBlockEntity> getBlockEntityType() {
        return StickyBlockEntityTypes.OOZE_ENGINE;
    }
}
