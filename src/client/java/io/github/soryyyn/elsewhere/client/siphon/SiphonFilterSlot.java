package io.github.soryyyn.elsewhere.client.siphon;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonBlock;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonBlockEntity;
import io.github.soryyyn.elsewhere.siphon.SiphonFilterBehaviour;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Where the filter is on a Gloam Siphon: on the plates at the foot of its four sides, across from its mouth. */
public final class SiphonFilterSlot extends ValueBoxTransform.Sided {
    /** In blocks, from the middle of the block to the middle of the plates, and out to their faces. */
    private static final double TO_PLATE = 5 / 16.0, TO_FACE = 7.9 / 16;

    private SiphonFilterSlot() {
    }

    public static void register() {
        BlockEntityBehaviour.addClient(ElsewhereBlockEntityTypes.GLOAM_SIPHON, SiphonFilterSlot::behaviour);
    }

    private static FilteringBehaviour<SiphonFilterBehaviour> behaviour(GloamSiphonBlockEntity siphon) {
        return new FilteringBehaviour<>(siphon, new SiphonFilterSlot()) {
            /** Both do something to the Siphon, also when they hit the slot. */
            @Override
            public boolean bypassesInput(ItemStack held) {
                return held.is(AllItems.WRENCH) || held.is(ElsewhereItems.GLOAM_SIPHON);
            }
        };
    }

    @Override
    protected boolean isSideActive(BlockState state, Direction side) {
        return side.getAxis() != state.getValue(GloamSiphonBlock.FACING).getAxis();
    }

    @Override
    public Vec3 getLocalOffset(BlockState state) {
        return new Vec3(0.5, 0.5, 0.5).subtract(state.getValue(GloamSiphonBlock.FACING).getUnitVec3().scale(TO_PLATE))
            .add(getSide().getUnitVec3().scale(TO_FACE));
    }

    @Override
    protected Vec3 getSouthLocation() {
        return Vec3.ZERO;
    }
}
