package io.github.soryyyn.sticky.bendy;

import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.sticky.registry.StickyBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * The Bendy Shaft: a slime-sheathed cable that carries rotation like a shaft, but bends. Click the free end of one shaft,
 * then the end of another: the cable hangs between them and both turn at the same speed. Up to 8 blocks of cable, one
 * item per 2 blocks; the more it bends, the slower it may turn before it tears.
 */
public class BendyShaftItem extends Item {
    private static final String FIRST = "create_sticky:first_end";

    public BendyShaftItem(Properties properties) {
        super(properties);
    }

    /** The first end picked with this stack: a shaft and the face the cable leaves it from. */
    public record End(BlockPos pos, Direction face) {
    }

    public static @Nullable End firstEnd(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return tag.getCompound(FIRST).map(first -> new End(
            new BlockPos(first.getIntOr("X", 0), first.getIntOr("Y", 0), first.getIntOr("Z", 0)),
            Direction.from3DDataValue(first.getIntOr("Face", 0)))).orElse(null);
    }

    private static void pick(ItemStack stack, @Nullable End end) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            if (end == null) {
                tag.remove(FIRST);
                return;
            }
            CompoundTag first = new CompoundTag();
            first.putInt("X", end.pos().getX());
            first.putInt("Y", end.pos().getY());
            first.putInt("Z", end.pos().getZ());
            first.putInt("Face", end.face().get3DDataValue());
            tag.put(FIRST, first);
        });
        if (stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).isEmpty())
            stack.remove(DataComponents.CUSTOM_DATA);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        BlockPos pos = context.getClickedPos();
        Direction face = context.getClickedFace();
        End first = firstEnd(stack);

        if (player != null && player.isShiftKeyDown() && first != null) {
            pick(stack, null);
            tell(player, "cleared", ChatFormatting.GRAY);
            return InteractionResult.SUCCESS;
        }
        if (!BendyCouplingBlock.isFreeShaftEnd(level, pos, face)) {
            tell(player, "needs_shaft_end", ChatFormatting.RED);
            return InteractionResult.FAIL;
        }
        if (first == null || first.pos().equals(pos)) {
            pick(stack, new End(pos, face));
            tell(player, "first_end", ChatFormatting.GREEN);
            level.playSound(player, pos, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 0.6f, 1.2f);
            return InteractionResult.SUCCESS;
        }
        if (!BendyCouplingBlock.isFreeShaftEnd(level, first.pos(), first.face())) {
            pick(stack, null);
            tell(player, "first_end_gone", ChatFormatting.RED);
            return InteractionResult.FAIL;
        }

        BendyShaftCable.Fit fit = BendyShaftCable.Fit.of(first.pos(), first.face(), pos, face);
        if (fit.tooLong()) {
            if (player != null && !level.isClientSide())
                player.sendOverlayMessage(Component.translatable("create_sticky.bendy_shaft.too_long",
                    String.format(java.util.Locale.ROOT, "%.1f", fit.length()),
                    (int) BendyShaftCable.MAX_LENGTH).withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }
        if (BendyShaftCable.between(first.pos(), first.face(), pos, face).blockedAt(level, first.pos(), pos) != null) {
            tell(player, "blocked", ChatFormatting.RED);
            return InteractionResult.FAIL;
        }
        int items = fit.items();
        boolean creative = player != null && player.isCreative();
        if (!creative && stack.getCount() < items) {
            if (player != null && !level.isClientSide())
                player.sendOverlayMessage(Component.translatable("create_sticky.bendy_shaft.needs_items", items)
                    .withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }

        if (!level.isClientSide()) {
            join(level, first, new End(pos, face), items);
            if (!creative)
                stack.shrink(items);
            pick(stack, null);
            level.playSound(null, pos, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 1, 1);
            level.playSound(null, first.pos(), SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 1, 1);
        }
        return InteractionResult.SUCCESS;
    }

    /** Turns both shafts into couplings and joins them; the first end draws the cable. */
    public static void join(Level level, End a, End b, int items) {
        KineticBlockEntity.switchToBlockState(level, a.pos(),
            StickyBlocks.BENDY_COUPLING.defaultBlockState().setValue(BendyCouplingBlock.FACING, a.face()));
        KineticBlockEntity.switchToBlockState(level, b.pos(),
            StickyBlocks.BENDY_COUPLING.defaultBlockState().setValue(BendyCouplingBlock.FACING, b.face()));
        if (level.getBlockEntity(a.pos()) instanceof BendyCouplingBlockEntity endA
            && level.getBlockEntity(b.pos()) instanceof BendyCouplingBlockEntity endB) {
            endA.link(b.pos(), true, items);
            endB.link(a.pos(), false, items);
        }
    }

    private static void tell(@Nullable Player player, String key, ChatFormatting color) {
        if (player != null && !player.level().isClientSide())
            player.sendOverlayMessage(Component.translatable("create_sticky.bendy_shaft." + key).withStyle(color));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return firstEnd(stack) != null || super.isFoil(stack);
    }
}
