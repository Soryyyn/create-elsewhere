package io.github.soryyyn.sticky.copper;

import io.github.soryyyn.sticky.mixin.CopperGolemAccessor;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import io.github.soryyyn.sticky.registry.StickyItems;
import io.github.soryyyn.sticky.registry.StickyParticleTypes;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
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
import net.minecraft.world.entity.HumanoidArm;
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
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Quick Ox, a spray of quick oxidation: ages copper one stage per spray, one block or (sneaking) the 3x3 patch facing
 * you, and the copper golem; either is one use. Waxed copper doesn't age, as in vanilla. When used up it leaves the
 * empty Spray Bottle, which a spout fills again with 1000 mB (4 bottles) of Swiftness: 50 sprays from plain, 75 from
 * strong, 100 from long ({@link QuickOxUses}).
 */
public class QuickOxItem extends Item {
    /** How many drops a spray on one block has, and on the 3x3 patch. */
    private static final int DROPS = 16, PATCH_DROPS = 36;
    /** How fast drops leave the nozzle (blocks a tick, about), and how much of their speed they keep a tick. */
    private static final double DROP_SPEED = 0.45, DROP_FRICTION = 0.94;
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
        if (!level.isClientSide()) {
            Direction face = context.getClickedFace();
            Vec3 normal = new Vec3(face.getStepX(), face.getStepY(), face.getStepZ());
            spray(level, player, context.getHand(), Vec3.atCenterOf(context.getClickedPos()).add(normal.scale(0.5)),
                normal, patch ? 1.45 : 0.45, patch ? PATCH_DROPS : DROPS);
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
            Vec3 center = entity.getBoundingBox().getCenter();
            Vec3 toPlayer = player.getEyePosition().subtract(center).multiply(1, 0, 1);
            Vec3 normal = toPlayer.lengthSqr() > 1.0E-4 ? toPlayer.normalize() : new Vec3(0, 0, 1);
            spray(player.level(), player, hand, center.add(normal.scale(entity.getBbWidth() / 2)), normal, 0.35,
                DROPS);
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

    /**
     * The spray: drops of Quick Ox fly from the bottle's nozzle (in front of the hand holding it) to {@code target},
     * spread up to {@code spread} blocks across the face that {@code normal} points out of, and twinkle out there.
     */
    private static void spray(Level level, @Nullable Player player, InteractionHand hand, Vec3 target, Vec3 normal,
        double spread, int drops) {
        level.playSound(null, BlockPos.containing(target), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.6f, 1.6f);
        if (!(level instanceof ServerLevel server))
            return;
        Vec3 nozzle = nozzle(player, hand, target, normal);
        // two ways across the face
        Vec3 across = Math.abs(normal.y) > 0.5 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 along = normal.cross(across).normalize();
        RandomSource random = server.getRandom();
        for (int i = 0; i < drops; i++) {
            Vec3 aim = target.add(across.scale((random.nextDouble() * 2 - 1) * spread))
                .add(along.scale((random.nextDouble() * 2 - 1) * spread)).add(normal.scale(0.05));
            Vec3 way = aim.subtract(nozzle);
            // some drops fly faster than others; slowed by the air (the particle's friction), they still get there
            double ticks = Mth.clamp(way.length() / DROP_SPEED, 3, 10) * (0.85 + random.nextDouble() * 0.5);
            double reach = (1 - Math.pow(DROP_FRICTION, ticks)) / (1 - DROP_FRICTION);
            Vec3 speed = way.scale(1 / reach);
            server.sendParticles(StickyParticleTypes.QUICK_OX_MIST, nozzle.x, nozzle.y, nozzle.z, 0, speed.x, speed.y,
                speed.z, 1);
        }
    }

    /** Where the spray comes out: in front of the hand holding the bottle, or out from the face with no player. */
    private static Vec3 nozzle(@Nullable Player player, InteractionHand hand, Vec3 target, Vec3 normal) {
        if (player == null)
            return target.add(normal.scale(1.5));
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        Vec3 right = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw));
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        return player.getEyePosition().add(player.getLookAngle().scale(0.6))
            .add(right.scale(arm == HumanoidArm.RIGHT ? 0.3 : -0.3)).add(0, -0.25, 0);
    }
}
