package io.github.soryyyn.sticky.copper;

import io.github.soryyyn.sticky.mixin.CopperGolemAccessor;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import io.github.soryyyn.sticky.registry.StickyItems;
import io.github.soryyyn.sticky.registry.StickyParticleTypes;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Quick Ox, a spray of quick oxidation: ages a copper block or the copper golem one stage per spray, a use each.
 * Waxed copper doesn't age, as in vanilla. When used up it leaves the
 * empty Spray Bottle, which a spout fills again with 1000 mB (4 bottles) of Swiftness: 50 sprays from plain, 75 from
 * strong, 100 from long ({@link QuickOxUses}).
 */
public class QuickOxItem extends Item {
    /** How many puffs of mist settle on each open face of what it aged, at least and at most (as waxing does). */
    private static final int FACE_PUFFS_MIN = 2, FACE_PUFFS_MAX = 3;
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

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        if (!apply(level, pos))
            return InteractionResult.PASS;
        if (!level.isClientSide()) {
            sprayed(level, pos);
            mist(level, new AABB(pos), face -> !level.getBlockState(pos.relative(face)).isSolidRender());
            if (player != null && !player.hasInfiniteMaterials())
                player.setItemInHand(context.getHand(), useUp(context.getItemInHand()));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity,
        InteractionHand hand) {
        if (!apply(player, hand, entity))
            return InteractionResult.PASS;
        if (!player.level().isClientSide()) {
            sprayed(player.level(), entity.blockPosition());
            mist(player.level(), entity.getBoundingBox(), face -> face != Direction.DOWN);
            if (!player.hasInfiniteMaterials())
                player.setItemInHand(hand, useUp(player.getItemInHand(hand)));
        }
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
        if (!player.level().isClientSide())
            golem.setWeatherState(WeatheringCopper.WeatherState.values()[state.ordinal() + 1]);
        return true;
    }

    private static void sprayed(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.6f, 1.6f);
    }

    /**
     * Puffs of mist settling all round what a Quick Ox aged, as waxing does: a few on each face of {@code box} that is
     * {@code open}, spread over it and drifting slowly off it.
     */
    private static void mist(Level level, AABB box, Predicate<Direction> open) {
        if (!(level instanceof ServerLevel server))
            return;
        RandomSource random = server.getRandom();
        Vec3 center = box.getCenter();
        Vec3 half = new Vec3(box.getXsize() / 2, box.getYsize() / 2, box.getZsize() / 2);
        for (Direction face : Direction.values()) {
            if (!open.test(face))
                continue;
            Vec3 normal = new Vec3(face.getStepX(), face.getStepY(), face.getStepZ());
            // two ways across the face
            Vec3 across = face.getAxis() == Direction.Axis.Y ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 along = normal.cross(across);
            double out = extent(half, normal), wide = extent(half, across) * 0.9, deep = extent(half, along) * 0.9;
            int count = Mth.nextInt(random, FACE_PUFFS_MIN, FACE_PUFFS_MAX);
            for (int i = 0; i < count; i++) {
                Vec3 at = center.add(normal.scale(out + 0.05 + random.nextDouble() * 0.1))
                    .add(across.scale((random.nextDouble() * 2 - 1) * wide))
                    .add(along.scale((random.nextDouble() * 2 - 1) * deep));
                Vec3 drift = normal.scale(0.01 + random.nextDouble() * 0.025)
                    .add(across.scale((random.nextDouble() * 2 - 1) * 0.01))
                    .add(along.scale((random.nextDouble() * 2 - 1) * 0.01));
                server.sendParticles(StickyParticleTypes.QUICK_OX_MIST, at.x, at.y, at.z, 0, drift.x, drift.y, drift.z,
                    1);
            }
        }
    }

    /** How far {@code half} (half a box's size) reaches along an axis-aligned unit {@code axis}. */
    private static double extent(Vec3 half, Vec3 axis) {
        return Math.abs(axis.x) * half.x + Math.abs(axis.y) * half.y + Math.abs(axis.z) * half.z;
    }
}
