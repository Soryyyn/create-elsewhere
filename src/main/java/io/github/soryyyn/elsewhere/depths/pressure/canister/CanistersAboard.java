package io.github.soryyyn.elsewhere.depths.pressure.canister;

import com.zurrtum.create.content.contraptions.Contraption;
import io.github.soryyyn.elsewhere.depths.pressure.Aboard;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.jspecify.annotations.Nullable;

/** Canister Racks on a contraption that touch: as at rest, one canister empties after another. */
public final class CanistersAboard {
    private CanistersAboard() {
    }

    /** Finds the emptiest canister of those racks that still holds something. */
    public static void find(Contraption contraption, BlockPos first, Map<BlockPos, PressureHolder> found) {
        Standing emptiest = null;
        Set<BlockPos> racks = new HashSet<>(Set.of(first));
        Deque<BlockPos> next = new ArrayDeque<>(racks);
        while (!next.isEmpty()) {
            BlockPos at = next.poll();
            Standing canister = Standing.at(contraption, at);
            if (canister != null && (emptiest == null || canister.amount() < emptiest.amount()))
                emptiest = canister;
            for (Direction side : Direction.values()) {
                BlockPos beside = at.relative(side);
                if (contraption.getBlocks().get(beside) instanceof StructureBlockInfo rack && rack.state().getBlock() instanceof CanisterRackBlock && racks.add(beside))
                    next.add(beside);
            }
        }
        if (emptiest != null)
            found.put(emptiest.pos, emptiest);
    }

    private static final class Standing extends VacuumCanisterItem.Carried {
        private final Contraption contraption;
        private final BlockPos pos;
        private final CompoundTag tag;
        private final RegistryOps<Tag> ops;

        private Standing(ItemStack canister, Contraption contraption, BlockPos pos, CompoundTag tag, RegistryOps<Tag> ops) {
            super(canister);
            this.contraption = contraption;
            this.pos = pos;
            this.tag = tag;
            this.ops = ops;
        }

        private static @Nullable Standing at(Contraption contraption, BlockPos pos) {
            CompoundTag tag = contraption.getBlocks().get(pos).nbt();
            if (tag == null)
                return null;
            RegistryOps<Tag> ops = contraption.entity.level().registryAccess().createSerializationContext(NbtOps.INSTANCE);
            ItemStack canister = tag.read(CanisterRackBlockEntity.CANISTER, ItemStack.CODEC, ops).orElse(ItemStack.EMPTY);
            return VacuumCanisterItem.full(canister) > 0 ? new Standing(canister, contraption, pos, tag, ops) : null;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            tag.store(CanisterRackBlockEntity.CANISTER, ItemStack.CODEC, ops, canister);
            Aboard.show(contraption, pos, state -> state.setValue(CanisterRackBlock.FILL, Math.round(full() * VacuumCanisterBlock.FULL)));
        }
    }
}
