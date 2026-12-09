package io.github.soryyyn.sticky.wax;

import io.github.soryyyn.sticky.registry.StickyItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A tin of beeswax polish with a rag: waxes copper like a honeycomb, block by block or a 3x3 patch at once, and the
 * copper golem. Whatever a honeycomb waxes, it waxes, the same way (it does what a honeycomb would).
 */
public class BeeswaxPolishItem extends WaxToolItem {
    public BeeswaxPolishItem(Properties properties) {
        super(properties, () -> StickyItems.POLISH_TIN, 0xF6CF5A);
    }

    @Override
    protected boolean apply(Level level, BlockPos pos) {
        ItemStack honeycomb = new ItemStack(Items.HONEYCOMB);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        return Items.HONEYCOMB.useOn(new UseOnContext(level, null, InteractionHand.MAIN_HAND, honeycomb, hit) {
        }).consumesAction();
    }

    @Override
    protected boolean apply(Player player, InteractionHand hand, LivingEntity entity) {
        if (!(entity instanceof CopperGolem golem))
            return false;
        // the golem waxes itself when given a honeycomb: hand it one for a moment
        ItemStack held = player.getItemInHand(hand);
        player.setItemInHand(hand, new ItemStack(Items.HONEYCOMB));
        boolean waxed = golem.mobInteract(player, hand).consumesAction();
        player.setItemInHand(hand, held);
        return waxed;
    }
}
