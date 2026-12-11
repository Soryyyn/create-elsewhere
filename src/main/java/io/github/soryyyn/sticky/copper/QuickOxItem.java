package io.github.soryyyn.sticky.copper;

import io.github.soryyyn.sticky.mixin.CopperGolemAccessor;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Quick Ox, a spray of quick oxidation: ages copper one stage per spray, one block or (sneaking) the 3x3 patch facing
 * you, and the copper golem; either is one use. Waxed copper doesn't age, as in vanilla. When used up it leaves the
 * empty Spray Bottle, which a spout fills again with 1000 mB (4 bottles) of Swiftness: 50 sprays from plain, 75 from
 * strong, 100 from long ({@link QuickOxUses}).
 */
public class QuickOxItem extends Item {
    /** The Swiftness potion it is filled with: the speed effect's colour. */
    private static final int SWIFTNESS = 0x33EBFF;

    public QuickOxItem(Properties properties) {
        super(properties.stacksTo(1).component(StickyDataComponents.QUICK_OX_USES, QuickOxUses.SWIFTNESS));
    }

    public static QuickOxUses uses(ItemStack stack) {
        return stack.getOrDefault(StickyDataComponents.QUICK_OX_USES, QuickOxUses.SWIFTNESS);
    }

    /** One use less, or the empty Spray Bottle after the last. */
    public ItemStack useUp(ItemStack stack) {
        QuickOxUses left = uses(stack).spray();
        if (left.left() <= 0)
            return new ItemStack(StickyItems.SPRAY_BOTTLE);
        ItemStack used = stack.copy();
        used.set(StickyDataComponents.QUICK_OX_USES, left);
        return used;
    }

    /** The clicked block, or the 3x3 patch around it facing the clicked side. */
    public static List<BlockPos> area(BlockPos center, Direction face, boolean patch) {
        List<BlockPos> area = new ArrayList<>();
        if (!patch) {
            area.add(center);
            return area;
        }
        for (int a = -1; a <= 1; a++)
            for (int b = -1; b <= 1; b++)
                area.add(switch (face.getAxis()) {
                    case X -> center.offset(0, a, b);
                    case Y -> center.offset(a, 0, b);
                    case Z -> center.offset(a, b, 0);
                });
        return area;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        boolean patch = player != null && player.isShiftKeyDown();
        boolean any = false;
        for (BlockPos pos : area(context.getClickedPos(), context.getClickedFace(), patch))
            any |= apply(level, pos);
        if (!any)
            return InteractionResult.PASS;
        if (!level.isClientSide() && player != null && !player.hasInfiniteMaterials())
            player.setItemInHand(context.getHand(), useUp(context.getItemInHand()));
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity,
        InteractionHand hand) {
        if (!apply(player, hand, entity))
            return InteractionResult.PASS;
        if (!player.level().isClientSide() && !player.hasInfiniteMaterials())
            player.setItemInHand(hand, useUp(player.getItemInHand(hand)));
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        QuickOxUses uses = uses(stack);
        return uses.left() < uses.full();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        QuickOxUses uses = uses(stack);
        return Math.round(13f * uses.left() / uses.full());
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return SWIFTNESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
        Consumer<Component> tooltip, TooltipFlag flag) {
        QuickOxUses uses = uses(stack);
        tooltip.accept(Component.translatable("item.create_sticky.quick_ox.uses", uses.left(), uses.full())
            .withStyle(ChatFormatting.GOLD));
    }

    /** Ages one block; whether it did. */
    private static boolean apply(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        // a door ages as one: the lower half takes the upper along
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
            && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) {
            pos = pos.below();
            state = level.getBlockState(pos);
        }
        if (!(state.getBlock() instanceof WeatheringCopper copper))
            return false;
        Optional<BlockState> next = copper.getNext(state);
        if (next.isEmpty())
            return false;
        if (!level.isClientSide()) {
            level.setBlock(pos, next.get(), 11);
            BlockPos above = pos.above();
            BlockState upper = level.getBlockState(above);
            if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && upper.is(state.getBlock()))
                level.setBlock(above, next.get().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER),
                    11);
            level.gameEvent(null, GameEvent.BLOCK_CHANGE, pos);
            mist(level, pos);
        }
        return true;
    }

    /** Ages the copper golem; whether it did. */
    private static boolean apply(Player player, InteractionHand hand, LivingEntity entity) {
        if (!(entity instanceof CopperGolem golem) || ((CopperGolemAccessor) golem).createSticky$nextWeatheringTick() == -2)
            return false;
        WeatheringCopper.WeatherState state = golem.getWeatherState();
        if (state == WeatheringCopper.WeatherState.OXIDIZED)
            return false;
        if (!player.level().isClientSide()) {
            golem.setWeatherState(WeatheringCopper.WeatherState.values()[state.ordinal() + 1]);
            mist(player.level(), golem.blockPosition());
        }
        return true;
    }

    private static void mist(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.6f, 1.6f);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 12, 0.3,
                0.3, 0.3, 0.05);
            server.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | SWIFTNESS),
                pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0);
        }
    }
}
