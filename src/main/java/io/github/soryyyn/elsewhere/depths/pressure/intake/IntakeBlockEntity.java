package io.github.soryyyn.elsewhere.depths.pressure.intake;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.inventory.CapManipulationBehaviourBase.InterfaceProvider;
import com.zurrtum.create.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;
import io.github.soryyyn.elsewhere.depths.pressure.Brought;
import io.github.soryyyn.elsewhere.depths.pressure.Frost;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.Transfer;
import io.github.soryyyn.elsewhere.mixin.ExperienceOrbAccessor;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws in what is loose, the heavier the stronger its vacuum is ({@link Weight}). Intakes side by side that face the same way are one wide
 * mouth: the first of them holds the vacuum for all and does the work. What any of them swallows goes into whatever stands at the back of
 * one of them.
 */
public class IntakeBlockEntity extends SmartBlockEntity implements PressureHolder {
    /** A quarter of a Void Lung for each block of a mouth. */
    public static final float SIZE = 0.25F;
    /** What each block of the mouth uses up a tick while something flies: 1 a minute. */
    private static final float USES = 1F / 1200;
    /** What each block of the mouth draws a tick from a holder that touches any of them. */
    private static final float SIPS = 0.04F;
    /** Blocks that work as one mouth: a wall of 9x9. */
    private static final int WIDEST = 81, FARTHEST = 1024;
    /** Ticks between two times it looks what is in front of it. */
    private static final int LOOKS = 10;
    /** How far its flaps open and shut a tick. */
    private static final float OPENS = 0.05F, SHUTS = 0.5F;
    /** Ticks after it had no room for something in which it tears nothing loose, and between two tries to pass that on. */
    private static final int STAYS_FULL = 40, TRIES = 5;
    private static final int TELLS = 4, POINTS_PER_NUGGET = 3;

    private final Held held = new Held();
    private final Brought brought = new Brought();
    private final Wind wind = new Wind();
    private final TornBlocks torn = new TornBlocks();
    private InvManipulationBehaviour behind;
    private List<BlockPos> mouths;
    /** All that touch, however many mouths they are, and those of them with a belt or an inventory at their back. */
    private List<BlockPos> wall, outputs = List.of();
    private boolean stale = true, gulped, full;
    private @Nullable Draught draught;
    /** When it looked last, when this block last had no room for something, and when any of its mouth had none. */
    private int ticks, looked = -LOOKS, filled, choked = -STAYS_FULL;
    private float open;
    /** What goggles showed when it last told the players near it. */
    private int told, gulps, experience;

    public IntakeBlockEntity(BlockPos pos, BlockState state) {
        super(PressureMachines.INTAKE_ENTITY, pos, state);
        mouths = wall = List.of(getBlockPos());
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        behind = InvManipulationBehaviour.forInsertion(this, InterfaceProvider.oppositeOfBlockFacing());
        behaviours.add(behind);
    }

    public Direction facing() {
        return getBlockState().getValue(IntakeBlock.FACING);
    }

    @Override
    public Held held() {
        return held;
    }

    @Override
    public float size() {
        return mouths.size() * SIZE;
    }

    /** Lines join its sides: the front draws, the back is for what it swallows. */
    @Override
    public boolean opensAt(Direction side) {
        return side.getAxis() != facing().getAxis();
    }

    @Override
    public PressureHolder vessel() {
        return leads();
    }

    @Override
    public void brought(int strength) {
        if (level != null)
            brought.bring(strength, level.getGameTime());
    }

    /** The one of its mouth that works for all of them. */
    public IntakeBlockEntity leads() {
        if (level != null)
            for (BlockPos mouth : mouths)
                if (level.isLoaded(mouth) && level.getBlockEntity(mouth) instanceof IntakeBlockEntity first)
                    return first;
        return this;
    }

    /** All blocks of its mouth. */
    public List<BlockPos> mouths() {
        return mouths;
    }

    /** The air before it that it draws in, while it does. */
    public @Nullable Draught draught() {
        return leads().draught;
    }

    /** How hard it draws: as its vacuum is strong, as far as it is open. */
    public float pulls() {
        IntakeBlockEntity first = leads();
        return first.strength() * first.open;
    }

    /** How many things this block has swallowed. */
    public int gulps() {
        return gulps;
    }

    /** Whether what it swallows finds no room behind it. */
    public boolean isFull() {
        return full;
    }

    @Override
    public void setBlockState(BlockState state) {
        BlockState before = getBlockState();
        boolean turned = before.getValue(IntakeBlock.FACING) != state.getValue(IntakeBlock.FACING);
        if (turned)
            comeApart();
        super.setBlockState(state);
        stale |= turned || IntakeBlock.JOINS.values().stream().anyMatch(joins -> before.getValue(joins) != state.getValue(joins));
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
        comeApart();
        super.preRemoveSideEffects(pos, oldState);
        if (level instanceof ServerLevel server && experience > 0)
            ExperienceOrb.award(server, Vec3.atCenterOf(pos), experience);
        experience = 0;
    }

    /** Leaves each block of the mouth its share of what the mouth holds. */
    private void comeApart() {
        IntakeBlockEntity first = leads();
        if (level == null || level.isClientSide() || mouths.size() < 2)
            return;
        Held share = first.held.times(1D / mouths.size());
        first.held.clear();
        for (BlockPos mouth : mouths)
            if (level.isLoaded(mouth) && level.getBlockEntity(mouth) instanceof IntakeBlockEntity part) {
                part.held.addAll(share);
                part.stale = true;
            }
        mouths = wall = List.of(getBlockPos());
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null)
            return;
        ticks++;
        if (stale)
            regroup();
        if (!level.isClientSide()) {
            if (full && ticks - filled >= STAYS_FULL)
                setFull(false);
            tellOfGulps();
        }
        if (!isLeader()) {
            stop();
            return;
        }
        boolean shut = mouths.stream().anyMatch(mouth -> level.getBlockState(mouth).getValueOrElse(IntakeBlock.POWERED, false));
        open = Mth.clamp(open + (shut ? -SHUTS : OPENS), 0, 1);
        if (!level.isClientSide()) {
            sip();
            follow();
        }
        float pulls = pulls();
        look(pulls);
        boolean works = draught != null && !draught.isEmpty(), used = works && wind.blow(level, draught, pulls, torn::has, this::swallow);
        if (!works)
            wind.stop();
        if (level instanceof ServerLevel server)
            work(server, pulls, works, used);
    }

    private void work(ServerLevel server, float pulls, boolean works, boolean used) {
        if (works) {
            torn.fly(server, draught, this::swallow);
            if (ticks - choked >= STAYS_FULL)
                torn.tear(server, draught, pulls, mouths.size());
        } else
            torn.letGo();
        if (used || !torn.isEmpty()) {
            held.take(USES * mouths.size());
            setChanged();
        }
        if (ticks % Frost.STEP == 0)
            frost(server, works ? Weight.heaviest(pulls) : null);
        int shows = strength() * 1000 + PressureHolder.percent(full());
        if (shows != told && ticks % TELLS == 0) {
            told = shows;
            sendData();
        }
    }

    private boolean isLeader() {
        return leads() == this;
    }

    private void stop() {
        draught = null;
        open = 0;
        wind.stop();
        torn.letGo();
    }

    /** Finds out which Intakes are one mouth with it, and tells them all. */
    private void regroup() {
        Direction facing = facing();
        Set<BlockPos> found = new HashSet<>(Set.of(worldPosition));
        Deque<BlockPos> open = new ArrayDeque<>(found);
        while (!open.isEmpty() && found.size() < FARTHEST) {
            BlockPos at = open.poll();
            for (Direction side : Direction.values()) {
                BlockPos beside = at.relative(side);
                if (side.getAxis() != facing.getAxis() && !found.contains(beside) && level.isLoaded(beside)
                    && level.getBlockEntity(beside) instanceof IntakeBlockEntity intake && intake.facing() == facing) {
                    found.add(beside);
                    open.add(beside);
                }
            }
        }
        List<BlockPos> all = found.stream().sorted().toList();
        for (int from = 0; from < all.size(); from += WIDEST)
            join(all.subList(from, Math.min(all.size(), from + WIDEST)), all);
    }

    private void join(List<BlockPos> together, List<BlockPos> wall) {
        Held all = new Held();
        IntakeBlockEntity first = null;
        float widest = 0;
        for (BlockPos pos : together)
            if (level.getBlockEntity(pos) instanceof IntakeBlockEntity part) {
                first = first == null ? part : first;
                widest = Math.max(widest, part.open);
                part.stale = false;
                part.mouths = together;
                part.wall = wall;
                part.looked = -LOOKS;
                part.told = -1;
                all.addAll(part.held);
                part.held.clear();
            }
        if (first == null)
            return;
        first.held.addAll(all);
        first.open = widest;
        first.held.take(Math.max(0, all.amount() - first.capacity()));
        first.setChanged();
    }

    /** Draws from the holders that touch it, until it is full. */
    private void sip() {
        List<PressureHolder> touching = new ArrayList<>();
        for (BlockPos mouth : mouths)
            for (Direction side : Direction.values())
                if (side.getAxis() != facing().getAxis() && PressureHolder.at(level, mouth.relative(side), side.getOpposite()) instanceof PressureHolder from
                    && from != this && from.gives() && !touching.contains(from))
                    touching.add(from);
        Transfer.move(null, touching, List.of(this), SIPS * mouths.size(), level.getGameTime());
    }

    /** Lets go of what it holds once only vacuum of another strength comes, or a regulator is shut, so it does at once what that is turned to. */
    private void follow() {
        long now = level.getGameTime();
        int strength = strength();
        if (strength != 0 && !brought.lately(strength, now) && (brought.lately(0, now) || brought.otherThan(strength, now) != 0)) {
            held.clear();
            setChanged();
        }
    }

    private void look(float pulls) {
        if (Weight.heaviest(pulls) == null) {
            draught = null;
            return;
        }
        if (draught != null && ticks - looked < LOOKS)
            return;
        looked = ticks;
        draught = new Draught(level, mouths, facing(), pulls);
        if (!level.isClientSide())
            outputs = nearest(wall).filter(IntakeBlockEntity::hasOutput).map(IntakeBlockEntity::getBlockPos).toList();
    }

    /** It frosts over the harder it pulls: a layer for each weight it moves. */
    private void frost(ServerLevel server, @Nullable Weight heaviest) {
        int most = heaviest == null ? 0 : heaviest.ordinal() + 1;
        for (BlockPos mouth : mouths) {
            BlockState state = server.getBlockState(mouth);
            if (!(state.getBlock() instanceof IntakeBlock) || state.getValue(IntakeBlock.FROST) == most)
                continue;
            int frost = state.getValue(IntakeBlock.FROST);
            server.setBlock(mouth, state.setValue(IntakeBlock.FROST, frost + Integer.signum(most - frost)), Block.UPDATE_CLIENTS);
        }
    }

    private void swallow(Entity entity) {
        IntakeBlockEntity mouth = mouthAt(entity.position());
        if (mouth.isFull() && entity.tickCount % TRIES != 0)
            return;
        switch (entity) {
            case ItemEntity item -> {
                ItemStack stack = item.getItem(), rest = mouth.pass(stack);
                if (rest.isEmpty())
                    item.discard();
                else if (rest.getCount() < stack.getCount())
                    item.setItem(rest);
            }
            case PackageEntity parcel -> {
                if (mouth.pass(parcel.getBox()).isEmpty())
                    parcel.discard();
            }
            case ExperienceOrb orb -> {
                int points = orb.getValue() * ((ExperienceOrbAccessor) orb).create_elsewhere$getCount();
                if (mouth.passExperience(points))
                    orb.discard();
            }
            default -> {
            }
        }
    }

    private void swallow(BlockState state, Vec3 at) {
        IntakeBlockEntity mouth = mouthAt(at);
        List<ItemStack> drops = state.is(BlockTags.LEAVES) ? Block.getDrops(state, (ServerLevel) level, worldPosition, null) : List.of(new ItemStack(state.getBlock()));
        for (ItemStack drop : drops) {
            ItemStack rest = mouth.pass(drop);
            if (!rest.isEmpty())
                level.addFreshEntity(new ItemEntity(level, at.x, at.y, at.z, rest));
        }
        mouth.gulp();
    }

    private IntakeBlockEntity mouthAt(Vec3 pos) {
        IntakeBlockEntity nearest = this;
        for (BlockPos mouth : mouths)
            if (Vec3.atCenterOf(mouth).distanceToSqr(pos) < Vec3.atCenterOf(nearest.worldPosition).distanceToSqr(pos)
                && level.getBlockEntity(mouth) instanceof IntakeBlockEntity intake)
                nearest = intake;
        return nearest;
    }

    /** On to what stands behind the wall, or out of its open back. Gives back what finds no room. */
    private ItemStack pass(ItemStack stack) {
        ItemStack rest = passOn(stack);
        setFull(!rest.isEmpty());
        if (rest.getCount() < stack.getCount())
            gulp();
        return rest;
    }

    private void setFull(boolean now) {
        if (now) {
            filled = ticks;
            leads().choked = leads().ticks;
        }
        if (now != full) {
            full = now;
            sendData();
        }
    }

    /** The nearest output with room gets it, whichever of the wall it is behind. Without any, the nearest open back lets it fall. */
    private ItemStack passOn(ItemStack stack) {
        List<IntakeBlockEntity> ways = nearest(leads().outputs).filter(IntakeBlockEntity::hasOutput).toList();
        if (ways.isEmpty()) {
            Optional<IntakeBlockEntity> open = isOpen() ? Optional.of(this) : nearest(wall).filter(IntakeBlockEntity::isOpen).findFirst();
            open.ifPresent(intake -> intake.letFall(stack));
            return open.isPresent() ? ItemStack.EMPTY : stack;
        }
        ItemStack rest = stack;
        for (IntakeBlockEntity way : ways)
            if (!rest.isEmpty())
                rest = way.put(rest);
        return rest;
    }

    /** Those of them that still are part of its wall, the nearest to it first. */
    private Stream<IntakeBlockEntity> nearest(List<BlockPos> of) {
        return of.stream().sorted(Comparator.comparingDouble(worldPosition::distSqr)).filter(level::isLoaded)
            .map(at -> level.getBlockEntity(at) instanceof IntakeBlockEntity intake && intake.facing() == facing() ? intake : null).filter(Objects::nonNull);
    }

    private BlockPos back() {
        return worldPosition.relative(facing().getOpposite());
    }

    private boolean hasOutput() {
        if (!level.isLoaded(back()))
            return false;
        // Create looks for a new one only every 64 ticks: until then things would go into an inventory that is gone
        behind.findNewCapability();
        return belt() != null || behind.hasInventory();
    }

    private @Nullable DirectBeltInputBehaviour belt() {
        DirectBeltInputBehaviour belt = BlockEntityBehaviour.get(level, back(), DirectBeltInputBehaviour.TYPE);
        return belt != null && belt.canInsertFromSide(facing().getOpposite()) ? belt : null;
    }

    private ItemStack put(ItemStack stack) {
        DirectBeltInputBehaviour belt = belt();
        return belt == null ? behind.insert(stack) : belt.handleInsertion(stack.copy(), facing().getOpposite(), false);
    }

    private boolean isOpen() {
        return level.isLoaded(back()) && level.getBlockState(back()).getCollisionShape(level, back()).isEmpty();
    }

    private void letFall(ItemStack stack) {
        Direction back = facing().getOpposite();
        Vec3 at = Vec3.atCenterOf(worldPosition).add(Vec3.atLowerCornerOf(back.getUnitVec3i()).scale(0.75));
        level.addFreshEntity(new ItemEntity(level, at.x, at.y - 0.15, at.z, stack.copy(), back.getStepX() * 0.2, back.getStepY() * 0.35, back.getStepZ() * 0.2));
    }

    /** As Nuggets of Experience. Says whether there was room for any of it; what makes no whole nugget it keeps for the next ones. */
    private boolean passExperience(int points) {
        int all = experience + points;
        while (all >= POINTS_PER_NUGGET) {
            ItemStack nuggets = new ItemStack(AllItems.EXP_NUGGET, Math.min(64, all / POINTS_PER_NUGGET));
            int rest = pass(nuggets).getCount();
            all -= (nuggets.getCount() - rest) * POINTS_PER_NUGGET;
            if (rest > 0) {
                if (all == experience + points)
                    return false;
                break;
            }
        }
        experience = all;
        setChanged();
        gulp();
        return true;
    }

    private void gulp() {
        gulps++;
        gulped = true;
    }

    /** At most once a tick, however much came in. */
    private void tellOfGulps() {
        if (!gulped)
            return;
        gulped = false;
        sendData();
        level.playSound(null, worldPosition, ElsewhereSounds.INTAKE_SWALLOW, SoundSource.BLOCKS, 0.5F, 0.9F + level.getRandom().nextFloat() * 0.2F);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        torn.letGo();
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        held.write(view, "Pressure");
        view.putInt("Experience", experience);
        if (!clientPacket)
            return;
        view.putInt("Gulps", gulps);
        view.putBoolean("Full", full);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        held.read(view, "Pressure", Held.BOTTOM, WIDEST * SIZE * PER_SIZE);
        experience = view.getIntOr("Experience", 0);
        if (!clientPacket)
            return;
        gulps = view.getIntOr("Gulps", 0);
        full = view.getBooleanOr("Full", false);
    }
}
