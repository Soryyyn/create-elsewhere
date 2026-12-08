package io.github.soryyyn.sticky.grease;

import com.zurrtum.create.api.registry.CreateRegistries;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import com.zurrtum.create.content.kinetics.mechanicalArm.AllArmInteractionPointTypes;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.registry.StickyItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Mechanical Arm can carry a Honey Grease tube to machines: a machine that wants grease takes a coat and hands the
 * tube back; one that doesn't refuses it, so the arm takes the tube on (back to a chest, once nothing needs grease).
 * Machines that are already an arm target of their own (millstone, saw, ...) stay that.
 */
public final class GreaseArmPoint extends AllArmInteractionPointTypes.DepositOnlyArmInteractionPoint {
    public static final ArmInteractionPointType TYPE = new ArmInteractionPointType() {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return level.getBlockEntity(pos) instanceof KineticBlockEntity machine && Grease.greasable(machine);
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new GreaseArmPoint(this, level, pos, state);
        }

        @Override
        public int getPriority() {
            return -100;
        }
    };

    private GreaseArmPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
        super(type, level, pos, state);
    }

    public static void register() {
        Registry.register(CreateRegistries.ARM_INTERACTION_POINT_TYPE, CreateSticky.asResource("grease"), TYPE);
    }

    @Override
    public ItemStack insert(ArmBlockEntity arm, ItemStack stack, boolean simulate) {
        if (!stack.is(StickyItems.HONEY_GREASE) || !(level.getBlockEntity(pos) instanceof KineticBlockEntity machine)
            || !Grease.wantsGrease(machine))
            return stack;
        if (!simulate)
            Grease.apply(machine);
        return HoneyGreaseItem.useUp(stack);
    }
}
