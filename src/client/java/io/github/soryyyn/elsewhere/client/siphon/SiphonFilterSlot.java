package io.github.soryyyn.elsewhere.client.siphon;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonEntryBlockEntity;
import io.github.soryyyn.elsewhere.siphon.SiphonFilterBehaviour;
import io.github.soryyyn.elsewhere.siphon.SiphonPartBlock;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Where the filter is on a Gloam Siphon: on the four sides of the funnel's rim, as on a Funnel that points down. */
public final class SiphonFilterSlot extends ValueBoxTransform.Sided {
    /** In blocks, from the middle of the entry's block to the middle of the rim, and out to its side. */
    private static final double TO_RIM = 5 / 16.0, TO_SIDE = 7.5 / 16;

    private SiphonFilterSlot() {
    }

    public static void register() {
        BlockEntityBehaviour.addClient(ElsewhereBlockEntityTypes.GLOAM_SIPHON_ENTRY, SiphonFilterSlot::behaviour);
        BlockEntityRendererRegistry.register(ElsewhereBlockEntityTypes.GLOAM_SIPHON_ENTRY,
            SmartBlockEntityRenderer<GloamSiphonEntryBlockEntity, SmartBlockEntityRenderer.SmartRenderState>::new);
    }

    private static FilteringBehaviour<SiphonFilterBehaviour> behaviour(GloamSiphonEntryBlockEntity entry) {
        return new FilteringBehaviour<>(entry, new SiphonFilterSlot()) {
            /** It swaps the ends, also when it hits the slot. */
            @Override
            public boolean bypassesInput(ItemStack held) {
                return held.is(AllItems.WRENCH);
            }
        };
    }

    @Override
    protected boolean isSideActive(BlockState state, Direction side) {
        return side.getAxis() != state.getValue(SiphonPartBlock.FACING).getAxis();
    }

    @Override
    public Vec3 getLocalOffset(BlockState state) {
        return new Vec3(0.5, 0.5, 0.5).add(state.getValue(SiphonPartBlock.FACING).getOpposite().getUnitVec3().scale(TO_RIM))
            .add(getSide().getUnitVec3().scale(TO_SIDE));
    }

    @Override
    protected Vec3 getSouthLocation() {
        return Vec3.ZERO;
    }
}
