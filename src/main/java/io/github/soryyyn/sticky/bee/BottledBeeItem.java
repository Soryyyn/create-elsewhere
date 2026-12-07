package io.github.soryyyn.sticky.bee;

import io.github.soryyyn.sticky.registry.StickyDataComponents;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;

/** A bee caught in a glass bottle: goes into a Mechanical Hive, or back out into the world. */
public class BottledBeeItem extends Item {
    public BottledBeeItem(Properties properties) {
        super(properties.stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)
            .component(StickyDataComponents.BEE_VARIANT, BeeVariant.COMMON));
    }

    public static ItemStack of(BeeVariant variant) {
        ItemStack stack = new ItemStack(StickyItems.BOTTLED_BEE);
        stack.set(StickyDataComponents.BEE_VARIANT, variant);
        return stack;
    }

    public static BeeVariant variant(ItemStack stack) {
        return stack.getOrDefault(StickyDataComponents.BEE_VARIANT, BeeVariant.COMMON);
    }

    /** Swaps one of the held bottles for {@code result}. */
    public static void exchange(Player player, net.minecraft.world.InteractionHand hand, ItemStack held,
        ItemStack result) {
        player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, result));
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.create_sticky.bottled_bee." + variant(stack).getSerializedName());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
        Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("item.create_sticky.bottled_bee.tooltip").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (context.getLevel() instanceof ServerLevel level) {
            Vec3 pos = Vec3.atCenterOf(context.getClickedPos().relative(context.getClickedFace()));
            Bees.release(level, pos, variant(context.getItemInHand()));
            level.playSound(null, context.getClickedPos(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 1, 1);
            if (player != null && !player.getAbilities().instabuild)
                exchange(player, context.getHand(), context.getItemInHand(), new ItemStack(Items.GLASS_BOTTLE));
        }
        return InteractionResult.SUCCESS;
    }
}
