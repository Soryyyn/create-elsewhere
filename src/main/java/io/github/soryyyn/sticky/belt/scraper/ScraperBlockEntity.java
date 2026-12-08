package io.github.soryyyn.sticky.belt.scraper;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.BeltBlock;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.BeltSlope;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.filtering.ServerFilteringBehaviour;
import com.zurrtum.create.foundation.item.ItemHelper;
import io.github.soryyyn.sticky.belt.StickyBelt;
import io.github.soryyyn.sticky.belt.StickyUnderside;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Scrapes matching items off the sticky belt its blade touches, and puts them behind itself. */
public class ScraperBlockEntity extends SmartBlockEntity {
    /** Ticks between two scrapes, so a stream of items comes off one by one. */
    private static final int COOLDOWN = 4;
    private ServerFilteringBehaviour filtering;
    private int cooldown;

    public ScraperBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.SCRAPER, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        behaviours.add(filtering = new ServerFilteringBehaviour(this));
    }

    public ServerFilteringBehaviour filtering() {
        return filtering;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide() || getBlockState().getValue(ScraperBlock.POWERED))
            return;
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        Direction facing = getBlockState().getValue(ScraperBlock.FACING);
        BlockPos beltPos = worldPosition.relative(facing);
        if (!(level.getBlockEntity(beltPos) instanceof BeltBlockEntity belt) || !touchesUnderside(belt, facing))
            return;
        StickyUnderside underside = StickyBelt.underside(belt.getControllerBE());
        if (underside == null)
            return;
        TransportedItemStack item = underside.at(belt.index, filtering::test);
        if (item == null)
            return;
        Direction out = facing.getOpposite();
        BlockPos behind = worldPosition.relative(out);
        int taken = put(level, behind, out, item.stack.copy());
        if (taken <= 0)
            return;
        underside.take(item, taken);
        cooldown = COOLDOWN;
        level.playSound(null, worldPosition, SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.BLOCKS, 0.5f, 1.4f);
    }

    /** Whether the blade, pointing {@code facing}, rests on the face of the belt its underside lane rides. */
    private static boolean touchesUnderside(BeltBlockEntity belt, Direction facing) {
        if (!StickyBelt.isSticky(belt))
            return false;
        if (StickyBelt.isStickyVertical(belt))
            return facing == StickyBelt.laneFace(belt.getBlockState(), true).getOpposite();
        return facing == Direction.UP && belt.getBlockState().getValue(BeltBlock.SLOPE) == BeltSlope.HORIZONTAL;
    }

    /**
     * Puts the scraped stack behind the scraper: onto a belt or depot, into an inventory, or drops it there when the
     * space is open. Returns how many it took (none when full).
     */
    private int put(Level level, BlockPos target, Direction travel, ItemStack stack) {
        int count = stack.getCount();
        DirectBeltInputBehaviour input = BlockEntityBehaviour.get(level, target, DirectBeltInputBehaviour.TYPE);
        if (input != null) {
            if (!input.canInsertFromSide(travel))
                return 0;
            ItemStack remainder = input.handleInsertion(new TransportedItemStack(stack), travel, false);
            return count - remainder.getCount();
        }
        Container inventory = ItemHelper.getInventory(level, target, travel.getOpposite());
        if (inventory != null)
            return inventory.insert(stack);
        if (level.getBlockState(target).isCollisionShapeFullBlock(level, target))
            return 0;
        Vec3 at = Vec3.atCenterOf(target);
        ItemEntity drop = new ItemEntity(level, at.x, at.y, at.z, stack, travel.getStepX() * 0.05, 0, travel.getStepZ() * 0.05);
        level.addFreshEntity(drop);
        return count;
    }
}
