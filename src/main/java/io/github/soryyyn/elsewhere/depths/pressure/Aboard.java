package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.content.contraptions.Contraption;
import io.github.soryyyn.elsewhere.depths.pressure.canister.CanisterRackBlock;
import io.github.soryyyn.elsewhere.depths.pressure.canister.CanistersAboard;
import io.github.soryyyn.elsewhere.depths.pressure.canister.VacuumCanisterBlock;
import io.github.soryyyn.elsewhere.depths.pressure.canister.VacuumCanisterItem;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

/** Vacuum on a contraption. A block there is no more than its state and what was saved of it, so that is what changes. */
public final class Aboard {
    static final String PRESSURE = "Pressure";

    private Aboard() {
    }

    /**
     * What was saved of a holder.
     *
     * @param shows told how full it is after each change
     */
    public record Saved(CompoundTag tag, Held held, float size, Consumer<Float> shows) implements PressureHolder {
        public static Saved of(CompoundTag tag, float size, Consumer<Float> shows) {
            Held held = new Held();
            held.read(tag, PRESSURE, size * PER_SIZE);
            return new Saved(tag, held, size, shows);
        }

        @Override
        public void setChanged() {
            held.write(tag, PRESSURE);
            shows.accept(full());
        }
    }

    /** Finds what a line would draw from on that side of a block: at most one holder for each vessel, under the place of the block that has it. */
    public static void find(Contraption contraption, BlockPos pos, Direction side, Map<BlockPos, PressureHolder> found) {
        StructureBlockInfo info = contraption.getBlocks().get(pos);
        if (info == null || info.nbt() == null || found.containsKey(pos))
            return;
        BlockState state = info.state();
        switch (state.getBlock()) {
            case CreativeVacuumTankBlock _ -> found.put(pos, new CreativeVacuumTankBlockEntity(pos, state));
            case VacuumTankBlock _ -> {
                BlockPos controller = controller(info);
                if (!found.containsKey(controller) && contraption.getBlocks().get(controller) instanceof StructureBlockInfo tank && tank.nbt() != null)
                    found.put(controller, Saved.of(tank.nbt(), VacuumTankBlockEntity.SIZE * blocks(tank.nbt()), full -> dial(contraption, controller, full)));
            }
            case VoidLungBlock _ when state.getValue(VoidLungBlock.FACING) == side -> found.put(pos, Saved.of(info.nbt(), Lung.SIZE, full -> {
            }));
            case VacuumCanisterBlock _ when side == Direction.UP -> found.put(pos, Saved.of(info.nbt(), VacuumCanisterItem.SIZE,
                full -> show(contraption, pos, now -> now.setValue(VacuumCanisterBlock.FILL, Math.round(full * VacuumCanisterBlock.FULL)))));
            case CanisterRackBlock _ when side.getAxis().isVertical() -> CanistersAboard.find(contraption, pos, found);
            default -> {
            }
        }
    }

    private static BlockPos controller(StructureBlockInfo tank) {
        return tank.nbt().read("Controller", BlockPos.CODEC).orElse(tank.pos());
    }

    private static int blocks(CompoundTag controller) {
        int width = controller.getIntOr("Width", 1);
        return width * width * controller.getIntOr("Height", 1);
    }

    private static void dial(Contraption contraption, BlockPos controller, float full) {
        int dial = PressureHolder.dial(full);
        if (contraption.getBlocks().get(controller).state().getValue(VacuumTankBlock.DIAL) == dial)
            return;
        for (StructureBlockInfo part : contraption.getBlocks().values().toArray(StructureBlockInfo[]::new))
            if (part.state().getBlock() instanceof VacuumTankBlock && part.nbt() != null && controller(part).equals(controller))
                show(contraption, part.pos(), state -> state.setValue(VacuumTankBlock.DIAL, dial));
    }

    /** Changes what players see of a block of it. */
    public static void show(Contraption contraption, BlockPos pos, UnaryOperator<BlockState> change) {
        StructureBlockInfo info = contraption.getBlocks().get(pos);
        BlockState state = change.apply(info.state());
        if (state != info.state() && contraption.entity != null)
            contraption.entity.setBlock(pos, new StructureBlockInfo(pos, state, info.nbt()));
    }

    /** Before it is put down: a tank may come down on its side, as single blocks, and then each block takes what was saved as its share. */
    public static void share(Contraption contraption) {
        for (StructureBlockInfo part : contraption.getBlocks().values())
            if (part.state().getBlock() instanceof VacuumTankBlock && part.nbt() != null
                && contraption.getBlocks().get(controller(part)) instanceof StructureBlockInfo tank && tank.nbt() != null) {
                int blocks = blocks(tank.nbt());
                Saved.of(tank.nbt(), VacuumTankBlockEntity.SIZE * blocks, full -> {
                }).held.times(1D / blocks).write(part.nbt(), VacuumTankBlockEntity.SHARE);
            }
    }
}
