package io.github.soryyyn.elsewhere.unmaker;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.gloam.GloamTank;
import io.github.soryyyn.elsewhere.item.ItemOutlet;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * An Unmaker: it takes a stack in, off a belt or a depot below it too, and takes its items apart one after the other, for
 * {@link ElsewhereConfig#UNMAKER_MB} of Gloam each. The parts rise out of its top, into the block there if it takes them.
 * While they can't, it waits.
 */
public class UnmakerBlockEntity extends KineticBlockEntity {
    /** What it is doing, for the goggles. */
    public enum Status {
        EMPTY, WORKING, NOT_TURNING, NO_GLOAM, BLOCKED
    }

    private static final int SYNC_TICKS = 8;
    /** The most parts that are drawn. */
    private static final int MOST_PIECES = 9;

    private final GloamTank tank = new GloamTank(ElsewhereConfig.UNMAKER_TANK_MB * GloamTank.MB, this::changed);
    private final UnmakerInput input = new UnmakerInput(stack -> Unmaking.in(level).canUnmake(stack), this::changed);
    private final UnmakerParts leaving = new UnmakerParts(this::setChanged);
    /** Client: the parts of what is in it, one by one. */
    private List<ItemStack> pieces = List.of();
    private Status status = Status.EMPTY;
    private float progress, progressBefore;
    private int nextTry, syncCooldown;
    private boolean changed;

    public UnmakerBlockEntity(BlockPos pos, BlockState state) {
        super(ElsewhereBlockEntityTypes.UNMAKER, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(new DirectBeltInputBehaviour(this).onlyInsertWhen(side -> side != Direction.UP));
    }

    public GloamTank tank() {
        return tank;
    }

    public UnmakerInput input() {
        return input;
    }

    public UnmakerParts leaving() {
        return leaving;
    }

    public Status status() {
        return status;
    }

    public List<ItemStack> pieces() {
        return pieces;
    }

    /** How far the item in it has come apart, from 0 to 1. */
    public float progress(float partialTick) {
        return progressBefore + (progress - progressBefore) * partialTick;
    }

    /** How much further an item comes apart in a tick. */
    public static float rateAt(float rpm) {
        return Math.min(Math.abs(rpm) / ElsewhereConfig.UNMAKER_FULL_RPM, 1) / ElsewhereConfig.UNMAKER_TICKS;
    }

    private void changed() {
        setChanged();
        changed = true;
    }

    InteractionResult pourIn(Player player, InteractionHand hand, ItemStack bucket) {
        if (tank.millibuckets() + 1000 > ElsewhereConfig.UNMAKER_TANK_MB)
            return InteractionResult.FAIL;
        if (!level.isClientSide()) {
            tank.fill(1000);
            GloamTank.emptyBucket(level, worldPosition, player, hand, bucket);
        }
        return InteractionResult.SUCCESS;
    }

    InteractionResult putIn(Player player, ItemStack held) {
        if (!Unmaking.in(level).canUnmake(held))
            return InteractionResult.PASS;
        if (!level.isClientSide())
            held.consume(input.insertExist(held.copy(), Direction.DOWN), player);
        return InteractionResult.SUCCESS;
    }

    InteractionResult takeOut(Player player) {
        ItemStack waiting = input.stack();
        if (waiting.isEmpty())
            return InteractionResult.PASS;
        if (!level.isClientSide()) {
            input.setItem(0, ItemStack.EMPTY);
            player.getInventory().placeItemBackInInventory(waiting, Prediction.SERVER_ONLY);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void tick() {
        super.tick();
        progressBefore = progress;
        takeFromBelow();
        if (level.isClientSide()) {
            if (status == Status.WORKING)
                progress = Math.min(1, progress + rateAt(getSpeed()));
            return;
        }
        work((ServerLevel) level);
        if (--syncCooldown <= 0 && changed) {
            changed = false;
            syncCooldown = SYNC_TICKS;
            sendData();
        }
    }

    private void work(ServerLevel server) {
        leaving.forgetTaken();
        if (!leaving.isEmpty()) {
            if (--nextTry <= 0)
                letOut();
            if (!leaving.isEmpty()) {
                setStatus(Status.BLOCKED);
                return;
            }
        }
        if (input.stack().isEmpty()) {
            progress = 0;
            setStatus(Status.EMPTY);
        } else if (getSpeed() == 0)
            setStatus(Status.NOT_TURNING);
        else if (tank.millibuckets() < ElsewhereConfig.UNMAKER_MB)
            setStatus(Status.NO_GLOAM);
        else {
            setStatus(Status.WORKING);
            progress += rateAt(getSpeed());
            if (progress >= 1)
                unmake(server);
        }
    }

    private void unmake(ServerLevel server) {
        progress = 0;
        tank.drain(ElsewhereConfig.UNMAKER_MB);
        ItemStack stack = input.stack(), one = stack.copyWithCount(1);
        input.setItem(0, stack.copyWithCount(stack.getCount() - 1));
        // the recipes can have changed since it went in
        Unmaking unmaking = Unmaking.onServer();
        leaving.stacks().addAll(unmaking.canUnmake(one) ? unmaking.unmake(one, server.getRandom()) : List.of(one));
        server.playSound(null, worldPosition, ElsewhereSounds.UNMAKER_UNMAKE, SoundSource.BLOCKS, 0.4F,
            0.9F + server.getRandom().nextFloat() * 0.2F);
        server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(one)),
            worldPosition.getX() + 0.5, worldPosition.getY() + 0.6, worldPosition.getZ() + 0.5, 6, 0.1, 0.1, 0.1, 0.04);
        letOut();
        changed();
        syncCooldown = 0;
    }

    private void letOut() {
        nextTry = ElsewhereConfig.UNMAKER_RETRY_TICKS;
        BlockPos above = worldPosition.above();
        ItemOutlet outlet = ItemOutlet.at(level, above, Direction.DOWN);
        if (outlet != null)
            leaving.stacks().replaceAll(outlet::insert);
        else if (level.getBlockState(above).getCollisionShape(level, above).isEmpty()) {
            leaving.stacks().forEach(this::throwUp);
            leaving.stacks().clear();
        }
        leaving.forgetTaken();
        setChanged();
    }

    private void throwUp(ItemStack part) {
        RandomSource random = level.getRandom();
        ItemEntity item = new ItemEntity(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.05,
            worldPosition.getZ() + 0.5, part, (random.nextFloat() - 0.5) * 0.16, 0.3, (random.nextFloat() - 0.5) * 0.16);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    /** Takes what it can take apart off a belt or a depot under it. What has no room yet waits there. */
    private void takeFromBelow() {
        TransportedItemStackHandlerBehaviour below = BlockEntityBehaviour.get(level, worldPosition.below(),
            TransportedItemStackHandlerBehaviour.TYPE);
        if (below == null)
            return;
        below.handleCenteredProcessingOnAllItems(0.5f, passing -> {
            if (!input.canPlaceItem(0, passing.stack))
                return TransportedResult.doNothing();
            if (input.countSpace(passing.stack, passing.stack.getCount(), Direction.DOWN) < passing.stack.getCount()) {
                passing.lockedExternally = true;
                return TransportedResult.doNothing();
            }
            if (level.isClientSide())
                return TransportedResult.doNothing();
            input.insertExist(passing.stack.copy(), Direction.DOWN);
            syncCooldown = 0;
            return TransportedResult.removeItem();
        });
    }

    private void setStatus(Status now) {
        if (now == status)
            return;
        status = now;
        changed();
        syncCooldown = 0;
    }

    @Override
    public void destroy() {
        super.destroy();
        Containers.dropContents(level, worldPosition, input);
        Containers.dropContents(level, worldPosition, leaving);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        tank.write(view.child("Gloam"));
        input.write(view);
        view.putFloat("Progress", progress);
        view.putInt("Status", status.ordinal());
        write(view.list(clientPacket ? "Pieces" : "Leaving", ItemStack.CODEC), clientPacket ? piecesOf(input.stack()) : leaving.stacks());
        super.write(view, clientPacket);
    }

    private static void write(ValueOutput.TypedOutputList<ItemStack> list, List<ItemStack> stacks) {
        stacks.stream().filter(stack -> !stack.isEmpty()).forEach(list::add);
    }

    private static List<ItemStack> piecesOf(ItemStack whole) {
        return Unmaking.onServer().partsOf(whole.getItem()).stream()
            .flatMap(part -> IntStream.range(0, part.getCount()).mapToObj(i -> part.copyWithCount(1)))
            .limit(MOST_PIECES).toList();
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        tank.read(view.childOrEmpty("Gloam"));
        input.read(view);
        progress = view.getFloatOr("Progress", 0);
        if (progress < progressBefore)
            progressBefore = progress;
        Status[] all = Status.values();
        status = all[Math.clamp(view.getIntOr("Status", 0), 0, all.length - 1)];
        List<ItemStack> stacks = new ArrayList<>(view.listOrEmpty(clientPacket ? "Pieces" : "Leaving", ItemStack.CODEC).stream().toList());
        leaving.stacks().clear();
        if (clientPacket)
            pieces = stacks;
        else
            leaving.stacks().addAll(stacks);
        super.read(view, clientPacket);
    }
}
