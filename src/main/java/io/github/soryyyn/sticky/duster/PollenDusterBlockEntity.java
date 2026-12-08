package io.github.soryyyn.sticky.duster;

import com.zurrtum.create.content.kinetics.base.DirectionalKineticBlock;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import com.zurrtum.create.infrastructure.items.ItemStackHandler;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import io.github.soryyyn.sticky.registry.StickyItems;
import io.github.soryyyn.sticky.registry.StickyParticles;
import io.github.soryyyn.sticky.registry.StickyTags;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Every {@link #INTERVAL} ticks while it turns and holds pollen, dusts one crop that can still grow in the 3x3 tunnel
 * ahead (as far as {@link #reach} and the first solid block), like bone meal. One pollen dusts {@link #PER_POLLEN}
 * times. On the client it blows a cloud of pollen puffs as far as it reaches.
 */
public class PollenDusterBlockEntity extends KineticBlockEntity {
    public static final int INTERVAL = 30;
    public static final int PER_POLLEN = 4;
    public static final int MIN_REACH = 2;
    public static final int MAX_REACH = 8;

    /** The pollen it blows: one slot, pollen only. */
    public final PollenSlot pollen = new PollenSlot();
    /** Dustings left from the pollen already taken out of the slot. */
    private int charge;
    private int cooldown;
    /** Whether it blows pollen now; the client draws the cloud from this. */
    private boolean dusting;

    public PollenDusterBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.POLLEN_DUSTER, pos, state);
    }

    /** How many blocks ahead it dusts at {@code speed} RPM: 2 at 16 RPM, 4 at 64, 6 at 128, 8 from 192 up. */
    public static int reach(float speed) {
        return Mth.clamp(MIN_REACH + (int) (Math.abs(speed) / 32), MIN_REACH, MAX_REACH);
    }

    public int reach() {
        return reach(getSpeed());
    }

    public Direction facing() {
        return getBlockState().getValue(DirectionalKineticBlock.FACING);
    }

    public int pollenCount() {
        return pollen.getItem(0).getCount();
    }

    public boolean dusting() {
        return dusting;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null)
            return;
        if (level.isClientSide()) {
            if (dusting && getSpeed() != 0)
                blowCloud();
            return;
        }
        boolean now = getSpeed() != 0 && (charge > 0 || !pollen.getItem(0).isEmpty());
        if (now != dusting) {
            dusting = now;
            sendData();
        }
        if (!now || --cooldown > 0)
            return;
        cooldown = INTERVAL;
        BlockPos crop = pickCrop();
        if (crop == null)
            return;
        if (charge == 0) {
            pollen.getItem(0).shrink(1);
            charge = PER_POLLEN;
            pollen.setChanged();
        }
        charge--;
        dust((ServerLevel) level, crop);
        setChanged();
    }

    /** The crops in the tunnel ahead that can still grow; one of them at random, or null. */
    @Nullable BlockPos pickCrop() {
        List<BlockPos> crops = new ArrayList<>();
        for (BlockPos pos : tunnel())
            if (growable(pos))
                crops.add(pos);
        return crops.isEmpty() ? null : crops.get(level.getRandom().nextInt(crops.size()));
    }

    /** Every position of the 3x3 tunnel ahead, up to the reach or the first solid block on its middle line. */
    public List<BlockPos> tunnel() {
        Direction facing = facing();
        Direction.Axis[] across = across(facing.getAxis());
        List<BlockPos> tunnel = new ArrayList<>();
        int reach = reach();
        for (int step = 1; step <= reach; step++) {
            BlockPos middle = worldPosition.relative(facing, step);
            BlockState state = level.getBlockState(middle);
            if (state.isCollisionShapeFullBlock(level, middle))
                break;
            for (int a = -1; a <= 1; a++)
                for (int b = -1; b <= 1; b++)
                    tunnel.add(middle.relative(across[0], a).relative(across[1], b));
        }
        return tunnel;
    }

    private static Direction.Axis[] across(Direction.Axis axis) {
        return switch (axis) {
            case X -> new Direction.Axis[] {Direction.Axis.Y, Direction.Axis.Z};
            case Y -> new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z};
            case Z -> new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Y};
        };
    }

    private boolean growable(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(StickyTags.DUSTABLE) && state.getBlock() instanceof BonemealableBlock crop
            && crop.isValidBonemealTarget(level, pos, state, BonemealSource.INTERACTION);
    }

    /** Like bone meal on the crop, with a golden sparkle. */
    private static void dust(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BonemealableBlock crop))
            return;
        if (crop.isBonemealSuccess(level, level.getRandom(), pos, state, BonemealSource.INTERACTION))
            crop.performBonemeal(level, level.getRandom(), pos, state, BonemealSource.INTERACTION);
        level.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 6, 0.3, 0.25,
            0.3, 0.0);
        level.playSound(null, pos, SoundEvents.BONE_MEAL_USE, SoundSource.BLOCKS, 0.4f, 1.3f);
    }

    /** Puffs of pollen from the front, spreading as they go; faster shafts blow more of them, and further. */
    private void blowCloud() {
        RandomSource random = level.getRandom();
        float speed = Math.abs(getSpeed());
        Direction facing = facing();
        Direction.Axis[] across = across(facing.getAxis());
        Vec3 out = Vec3.atLowerCornerOf(facing.getUnitVec3i());
        Vec3 a = Vec3.atLowerCornerOf(Direction.fromAxisAndDirection(across[0], Direction.AxisDirection.POSITIVE)
            .getUnitVec3i());
        Vec3 b = Vec3.atLowerCornerOf(Direction.fromAxisAndDirection(across[1], Direction.AxisDirection.POSITIVE)
            .getUnitVec3i());
        // the puffs slow down by 8% a tick (PollenParticle), so they get about 12.5 times their first speed far
        double push = reach() / 12.5 * 1.1;
        int puffs = speed >= 128 ? 3 : speed >= 48 ? 2 : 1;
        Vec3 front = Vec3.atCenterOf(worldPosition).add(out.scale(0.55));
        for (int i = 0; i < puffs; i++) {
            double u = (random.nextDouble() - 0.5) * 0.7;
            double v = (random.nextDouble() - 0.5) * 0.7;
            Vec3 at = front.add(a.scale(u)).add(b.scale(v));
            // a cone: the further from the middle a puff starts, the more it fans out
            Vec3 velocity = out.scale(push * (0.8 + random.nextDouble() * 0.4))
                .add(a.scale(u * 0.06 + (random.nextDouble() - 0.5) * 0.02))
                .add(b.scale(v * 0.06 + (random.nextDouble() - 0.5) * 0.02));
            level.addParticle(StickyParticles.POLLEN, at.x, at.y, at.z, velocity.x, velocity.y, velocity.z);
        }
    }

    /** Pollen in by hand: the whole held stack, as much as fits. */
    InteractionResult use(Player player, InteractionHand hand, ItemStack held) {
        if (!held.is(StickyItems.POLLEN))
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level == null || level.isClientSide())
            return InteractionResult.SUCCESS;
        ItemStack slot = pollen.getItem(0);
        int room = pollen.getMaxStackSize() - slot.getCount();
        if (room <= 0)
            return InteractionResult.FAIL;
        int moved = Math.min(room, held.getCount());
        if (slot.isEmpty())
            pollen.setItem(0, held.copyWithCount(moved));
        else
            slot.grow(moved);
        if (!player.hasInfiniteMaterials())
            held.shrink(moved);
        pollen.setChanged();
        return InteractionResult.SUCCESS;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !level.isClientSide())
            Containers.dropContents(level, pos, pollen);
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        pollen.write(view.child("Pollen"));
        if (charge > 0)
            view.putInt("Charge", charge);
        if (clientPacket)
            view.putBoolean("Dusting", dusting);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        view.child("Pollen").ifPresent(pollen::read);
        charge = view.getIntOr("Charge", 0);
        if (clientPacket)
            dusting = view.getBooleanOr("Dusting", false);
    }

    /** The one pollen slot. */
    public class PollenSlot extends ItemStackHandler {
        PollenSlot() {
            super(1);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return stack.is(StickyItems.POLLEN);
        }

        @Override
        public int getMaxStackSize() {
            return 64;
        }

        @Override
        public void setChanged() {
            PollenDusterBlockEntity.this.setChanged();
            if (level != null && !level.isClientSide())
                sendData();
        }
    }
}
