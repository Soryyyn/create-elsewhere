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
 * Hung above a field facing down (or facing any other way), it covers the {@link #SIZE}x{@link #SIZE}x{@link #SIZE}
 * blocks in front of it: while it turns and holds pollen it dusts one crop there that can still grow, like bone meal,
 * every {@link #interval} ticks (faster shafts dust more often). One pollen dusts {@link #PER_POLLEN} times. On the
 * client it blows a cloud of pollen puffs over the whole area.
 */
public class PollenDusterBlockEntity extends KineticBlockEntity {
    public static final int PER_POLLEN = 4;
    /** The area it covers: this many blocks deep, and this many wide both ways across, centred on it. */
    public static final int SIZE = 5;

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

    /** Ticks between two dustings at {@code speed} RPM: 6 s at 16 RPM, 1.5 s at 64, 0.75 s at 128, 0.5 s from 192. */
    public static int interval(float speed) {
        return Mth.clamp(Math.round(1920 / Math.max(Math.abs(speed), 1)), 10, 120);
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

    /** Shows the duster blowing pollen (or not) without a server deciding it, for Ponder scenes. */
    public void showDusting(boolean dusting) {
        this.dusting = dusting;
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
        cooldown = interval(getSpeed());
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

    /** The crops in the area that can still grow; one of them at random, or null. */
    @Nullable BlockPos pickCrop() {
        List<BlockPos> crops = new ArrayList<>();
        for (BlockPos pos : area())
            if (growable(pos))
                crops.add(pos);
        return crops.isEmpty() ? null : crops.get(level.getRandom().nextInt(crops.size()));
    }

    /** Every position it covers: {@link #SIZE} blocks deep in front of it, {@link #SIZE} wide both ways across. */
    public List<BlockPos> area() {
        Direction facing = facing();
        Direction.Axis[] across = across(facing.getAxis());
        int half = SIZE / 2;
        List<BlockPos> area = new ArrayList<>();
        for (int step = 1; step <= SIZE; step++) {
            BlockPos middle = worldPosition.relative(facing, step);
            for (int a = -half; a <= half; a++)
                for (int b = -half; b <= half; b++)
                    area.add(middle.relative(across[0], a).relative(across[1], b));
        }
        return area;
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

    /** Puffs of pollen from the front, fanning out over the whole area; faster shafts blow more of them. */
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
        double push = SIZE / 12.5 * (0.5 + random.nextDouble() * 0.6);
        int puffs = speed >= 128 ? 4 : speed >= 48 ? 3 : 2;
        Vec3 front = Vec3.atCenterOf(worldPosition).add(out.scale(0.55));
        for (int i = 0; i < puffs; i++) {
            double u = (random.nextDouble() - 0.5) * 0.8;
            double v = (random.nextDouble() - 0.5) * 0.8;
            Vec3 at = front.add(a.scale(u)).add(b.scale(v));
            // a wide cone: a puff from the edge of the grate drifts out to the edge of the area, 2.5 blocks across
            Vec3 velocity = out.scale(push)
                .add(a.scale(u * 0.4 + (random.nextDouble() - 0.5) * 0.04))
                .add(b.scale(v * 0.4 + (random.nextDouble() - 0.5) * 0.04));
            push = SIZE / 12.5 * (0.5 + random.nextDouble() * 0.6);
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
