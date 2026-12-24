package io.github.soryyyn.elsewhere.depths;

import com.zurrtum.create.content.contraptions.pulley.PulleyBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/**
 * A cable of crystal, put into a Rope Pulley (or an Elevator Pulley). In the End a pulley lets its rope down only to y 0, and with
 * one of these to the bottom of the next layer of the void. Anywhere else it changes nothing. Round a vacuum line it holds a part of it as deep
 * ({@link io.github.soryyyn.elsewhere.depths.pressure.LineCable}).
 */
public class CableItem extends Item {
    /** Where a Rope Pulley's rope stops in the End when it holds none. */
    public static final int BARE = Depth.SHALLOWS.top;

    public final int floor;

    public CableItem(Properties properties, int floor) {
        super(properties);
        this.floor = floor;
    }

    /** A Rope Pulley, which keeps one of these ({@code PulleyBlockEntityCableMixin}). */
    public interface Holder {
        ItemStack create_elsewhere$cable();

        void create_elsewhere$cable(ItemStack cable);
    }

    /** Where the rope of a Rope Pulley holding {@code cable} stops in the End. */
    public static int floor(ItemStack cable) {
        return cable.getItem() instanceof CableItem item ? item.floor : BARE;
    }

    /** How far a Rope Pulley at {@code pulley} lets its rope down, where Create would let it down {@code reach}. */
    public static int reach(Level level, BlockPos pulley, ItemStack cable, int reach) {
        if (level == null || level.dimension() != Level.END)
            return reach;
        return Math.max(0, pulley.getY() - 1 - Math.max(floor(cable), level.getMinY()));
    }

    /** How long a rope can hang in {@code level}, where Create stops counting at {@code limit}. */
    public static int longest(Level level, int limit) {
        return level != null && level.dimension() == Level.END ? Math.max(limit, level.getHeight()) : limit;
    }

    /** Gives them the cable that was taken off, or drops it there if nobody did. */
    public static void giveBack(Level level, BlockPos pos, @Nullable Player player, ItemStack cable) {
        if (cable.isEmpty())
            return;
        if (player != null)
            player.getInventory().placeItemBackInInventory(cable, Prediction.SERVER_ONLY);
        else
            Block.popResource(level, pos, cable);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!(level.getBlockEntity(pos) instanceof PulleyBlockEntity pulley) || !(pulley instanceof Holder holder))
            return super.useOn(context);
        ItemStack held = context.getItemInHand(), old = holder.create_elsewhere$cable();
        // a shorter one would pull what hangs deeper than it reaches straight up to its end
        if (old.is(this) || reach(level, pos, held, Integer.MAX_VALUE) < Mth.ceil(pulley.offset))
            return InteractionResult.FAIL;
        if (level.isClientSide())
            return InteractionResult.SUCCESS;
        holder.create_elsewhere$cable(held.copyWithCount(1));
        held.consume(1, context.getPlayer());
        giveBack(level, pos.above(), context.getPlayer(), old);
        pulley.notifyUpdate();
        level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.BLOCKS, 1, 0.8F);
        return InteractionResult.SUCCESS;
    }
}
