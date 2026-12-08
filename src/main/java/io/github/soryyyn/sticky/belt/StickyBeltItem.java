package io.github.soryyyn.sticky.belt;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.AllItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Places a Sticky Belt exactly like Create's belt connector places a belt (click two shafts), then coats the new belt
 * with honey. Not a block item: Fabric would then hand Create's belt block this item as its own.
 */
public class StickyBeltItem extends Item {
    public StickyBeltItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos first = context.getItemInHand().get(AllDataComponents.BELT_FIRST_SHAFT);
        BlockPos second = context.getClickedPos();
        InteractionResult result = AllItems.BELT_CONNECTOR.useOn(context);
        // the second click made a belt: both shafts are belt now
        if (!level.isClientSide() && first != null && !first.equals(second) && level.getBlockState(first).is(AllBlocks.BELT)
            && level.getBlockState(second).is(AllBlocks.BELT))
            StickyBelt.setChain(level, second, true);
        return result;
    }
}
