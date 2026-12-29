package io.github.soryyyn.elsewhere.depths.pressure.intake;

import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.Contraption;
import com.zurrtum.create.content.contraptions.behaviour.MovementContext;
import com.zurrtum.create.content.trains.entity.CarriageContraption;
import com.zurrtum.create.infrastructure.config.AllConfigs;
import com.zurrtum.create.infrastructure.items.CombinedInvWrapper;
import io.github.soryyyn.elsewhere.depths.pressure.Aboard;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.Transfer;
import io.github.soryyyn.elsewhere.depths.pressure.intake.Draught.Opening;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.tuple.MutablePair;
import org.jspecify.annotations.Nullable;

/**
 * An Intake on a contraption. It draws in the same things as at rest, along the axis of the world it looks along most. What a mouth can
 * swallow follows it once the beam has gone on. Its vacuum comes from holders on the contraption that touch it, what it swallows goes
 * into what the contraption carries things in, or out of its open back if that is nothing.
 */
public final class MovingIntake implements Mouth {
    private static final String STRENGTH = "Strength", EXPERIENCE = "Experience";
    /** Blocks it may move in a tick before it also looks at what lies between, and before it was put there and did not go there. */
    private static final double STEP = 0.9, FARTHEST = 8;

    private final MovementContext context;
    private final Contraption contraption;
    private final Direction facing;
    private final List<BlockPos> mouths;
    /** How many blocks before each are free of the contraption itself. */
    private final List<Integer> free;
    private final Wind wind = new Wind();
    private final TornBlocks torn = new TornBlocks(true);
    /** The blocks of the mouth that swallowed something this tick. */
    private final Set<BlockPos> gulped = new LinkedHashSet<>();
    private @Nullable MovingIntake first;
    private List<Vec3> were = List.of();
    /** The beams on its way to where it is now, if it went farther than one is wide. */
    private final List<Draught> between = new ArrayList<>();
    private @Nullable Draught draught;
    private boolean moved;
    private int ticks, looked, choked = -IntakeBlockEntity.STAYS_FULL, strength, told, gulps;
    private float open;

    private MovingIntake(MovementContext context) {
        this.context = context;
        contraption = context.contraption;
        facing = context.state.getValue(IntakeBlock.FACING);
        List<BlockPos> wall = IntakeBlockEntity.wall(context.localPos, facing.getAxis(), this::isIntake);
        int from = wall.indexOf(context.localPos) / IntakeBlockEntity.WIDEST * IntakeBlockEntity.WIDEST;
        mouths = List.copyOf(wall.subList(from, Math.min(wall.size(), from + IntakeBlockEntity.WIDEST)));
        free = mouths.stream().map(this::free).toList();
        if (context.world.isClientSide())
            strength = told = context.data.getIntOr(STRENGTH, 0);
        else if (mouths.getFirst().equals(context.localPos))
            gather();
        open = context.data.getFloatOr(IntakeBlockEntity.OPEN, saved().getFloatOr(IntakeBlockEntity.OPEN, 0));
    }

    static MovingIntake of(MovementContext context) {
        if (context.temporaryData instanceof MovingIntake intake)
            return intake;
        MovingIntake intake = new MovingIntake(context);
        context.temporaryData = intake;
        return intake;
    }

    /** The Intake at that place of a contraption. */
    static @Nullable MovingIntake at(Contraption contraption, BlockPos pos) {
        return contraption.getActorAt(pos) instanceof MutablePair<StructureBlockInfo, MovementContext> actor
            && actor.left.state().getBlock() instanceof IntakeBlock ? of(actor.right) : null;
    }

    private boolean isIntake(BlockPos pos) {
        return contraption.getBlocks().get(pos) instanceof StructureBlockInfo block && block.state().getBlock() instanceof IntakeBlock
            && block.state().getValue(IntakeBlock.FACING) == facing;
    }

    private boolean isFree(BlockPos pos) {
        return !(contraption.getBlocks().get(pos) instanceof StructureBlockInfo block)
            || block.state().getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
    }

    private int free(BlockPos mouth) {
        int free = 0;
        while (free < PressureHolder.DIAL && isFree(mouth.relative(facing, free + 1)))
            free++;
        return free;
    }

    private CompoundTag saved() {
        if (context.blockEntityData == null)
            context.blockEntityData = new CompoundTag();
        return context.blockEntityData;
    }

    private Aboard.Saved held() {
        return Aboard.Saved.of(saved(), mouths.size() * IntakeBlockEntity.SIZE, full -> {
        });
    }

    /** Takes over what the others of its mouth hold, if the one that held it for all was another. */
    private void gather() {
        Aboard.Saved own = held();
        for (BlockPos mouth : mouths)
            if (!mouth.equals(context.localPos) && contraption.getBlocks().get(mouth).nbt() instanceof CompoundTag tag) {
                Aboard.Saved other = Aboard.Saved.of(tag, own.size(), full -> {
                });
                own.held().addAll(other.held());
                other.held().clear();
                other.setChanged();
            }
        own.setChanged();
        strength = own.strength();
    }

    private MovingIntake leads() {
        if (first == null)
            first = mouths.getFirst().equals(context.localPos) ? this : at(contraption, mouths.getFirst());
        return first == null ? this : first;
    }

    @Override
    public boolean isLeader() {
        return leads() == this;
    }

    @Override
    public float pulls() {
        MovingIntake leads = leads();
        return leads.strength * leads.open;
    }

    @Override
    public int gulps() {
        return gulps;
    }

    @Override
    public int width() {
        return mouths.size();
    }

    @Override
    public @Nullable Draught draught() {
        return leads().draught;
    }

    @Override
    public Vec3 centre() {
        return centre(context.localPos);
    }

    private Vec3 centre(BlockPos mouth) {
        return contraption.entity.toGlobalVector(Vec3.atCenterOf(mouth), 1);
    }

    @Override
    public Vec3 middle() {
        return centre(mouths.getFirst()).add(centre(mouths.getLast())).scale(0.5);
    }

    @Override
    public Vec3 way() {
        return context.rotation.apply(Vec3.atLowerCornerOf(facing.getUnitVec3i()));
    }

    @Override
    public boolean isGone() {
        return contraption.entity.isRemoved();
    }

    public Contraption contraption() {
        return contraption;
    }

    public BlockPos pos() {
        return context.localPos;
    }

    void tick() {
        ticks++;
        if (!isLeader() || context.position == null)
            return;
        boolean shut = context.disabled || contraption instanceof CarriageContraption carriage && !carriage.notInPortal();
        open = Mth.clamp(open + (shut ? -IntakeBlockEntity.SHUTS : IntakeBlockEntity.OPENS), 0, 1);
        if (context.world instanceof ServerLevel && ticks % IntakeBlockEntity.LOOKS == 1)
            sip();
        float pulls = pulls();
        look(context.world, pulls);
        boolean used = draught != null && wind.blow(context.world, draught, pulls, !isFull(), this::spares, this::swallow);
        if (draught == null)
            wind.stop();
        if (context.world instanceof ServerLevel server)
            work(server, pulls, used);
    }

    /** Whether it had no room for something a moment ago. */
    private boolean isFull() {
        return ticks - choked < IntakeBlockEntity.STAYS_FULL;
    }

    private boolean spares(Entity entity) {
        return torn.has(entity) || entity.getRootVehicle() == contraption.entity;
    }

    private void work(ServerLevel level, float pulls, boolean used) {
        if (draught == null)
            torn.letGo();
        else {
            torn.fly(level, draught, this::swallow);
            if (!isFull()) {
                for (Draught passed : between)
                    torn.tear(level, passed, pulls, mouths.size());
                torn.tear(level, draught, pulls, mouths.size());
            }
        }
        if (used || !torn.isEmpty()) {
            Aboard.Saved held = held();
            held.held().take(IntakeBlockEntity.USES * mouths.size());
            held.setChanged();
            strength = held.strength();
        }
        tell(level);
    }

    /** Draws from the holders that touch it on the contraption, until it is full. */
    private void sip() {
        Map<BlockPos, PressureHolder> touching = new LinkedHashMap<>();
        for (BlockPos mouth : mouths)
            for (Direction side : Direction.values())
                if (side.getAxis() != facing.getAxis())
                    Aboard.find(contraption, mouth.relative(side), side.getOpposite(), touching);
        Aboard.Saved held = held();
        Transfer.move(null, List.copyOf(touching.values()), List.of(held), IntakeBlockEntity.SIPS * IntakeBlockEntity.LOOKS * mouths.size(), ticks / IntakeBlockEntity.LOOKS);
        strength = held.strength();
    }

    private void look(Level level, float pulls) {
        List<Vec3> now = mouths.stream().map(this::centre).toList();
        double went = were.isEmpty() ? 0 : now.getFirst().distanceTo(were.getFirst());
        if (were.isEmpty() || went > FARTHEST)
            were = now;
        boolean movedBefore = moved;
        moved = !now.equals(were);
        between.clear();
        if (Weight.heaviest(pulls) == null)
            draught = null;
        else if (draught == null || moved || movedBefore || ticks - looked >= IntakeBlockEntity.LOOKS) {
            looked = ticks;
            if (!level.isClientSide())
                for (int steps = Mth.ceil(went / STEP), step = 1; step < steps && moved; step++)
                    between.add(draught(level, now, step / (double) steps, pulls));
            if (!isFull())
                for (Draught passed : between)
                    wind.touch(level, passed, pulls, this::spares);
            draught = draught(level, now, 1, pulls);
        }
        were = now;
    }

    /** The beam from where it was at that part of its way to where it is now. */
    private Draught draught(Level level, List<Vec3> now, double part, float pulls) {
        List<Opening> openings = new ArrayList<>();
        for (int i = 0; i < mouths.size(); i++) {
            Vec3 middle = were.get(i).lerp(now.get(i), part);
            openings.add(new Opening(BlockPos.containing(middle), middle, were.get(i), free.get(i)));
        }
        return new Draught(openings, level, Direction.getApproximateNearest(way()), pulls);
    }

    private void swallow(Entity entity) {
        if (isFull() && entity.tickCount % IntakeBlockEntity.TRIES != 0)
            return;
        MovingIntake mouth = mouthAt(entity.position());
        Swallowing.swallow(entity, mouth::pass, mouth::passExperience);
    }

    private void swallow(BlockState state, Vec3 at) {
        MovingIntake mouth = mouthAt(at);
        Swallowing.swallow((ServerLevel) context.world, state, at, mouth::pass);
        mouth.gulp();
    }

    private MovingIntake mouthAt(Vec3 pos) {
        return mouths.stream().min(Comparator.comparingDouble(mouth -> centre(mouth).distanceToSqr(pos))).map(mouth -> at(contraption, mouth)).orElse(this);
    }

    /** Into the contraption's chests, vaults and barrels, as everything that moving blocks gather. Gives back what finds no room. */
    private ItemStack pass(ItemStack stack) {
        CombinedInvWrapper carried = contraption.getStorage().getAllItems();
        ItemStack rest = stack;
        if (carried.getContainerSize() > 0 && AllConfigs.server().kinetics.moveItemsToStorage.get())
            rest = stack.copyWithCount(stack.getCount() - carried.insert(stack.copy()));
        else if (letFall(stack))
            rest = ItemStack.EMPTY;
        if (!rest.isEmpty())
            leads().choked = leads().ticks;
        if (rest.getCount() < stack.getCount())
            gulp();
        return rest;
    }

    private boolean letFall(ItemStack stack) {
        Vec3 out = way().scale(-1), at = centre().add(out.scale(0.75));
        BlockPos behind = BlockPos.containing(centre().add(out));
        if (!isFree(context.localPos.relative(facing.getOpposite())) || !context.world.getBlockState(behind).getCollisionShape(context.world, behind).isEmpty())
            return false;
        Vec3 goes = out.scale(0.2);
        return context.world.addFreshEntity(new ItemEntity(context.world, at.x, at.y - 0.15, at.z, stack.copy(), goes.x, goes.y, goes.z));
    }

    private boolean passExperience(int points) {
        CompoundTag saved = leads().saved();
        int all = saved.getIntOr(EXPERIENCE, 0) + points, left = Swallowing.nuggets(all, this::pass);
        if (left == all && all >= Swallowing.POINTS_PER_NUGGET)
            return false;
        saved.putInt(EXPERIENCE, left);
        gulp();
        return true;
    }

    private void gulp() {
        leads().gulped.add(context.localPos);
    }

    private void tell(ServerLevel level) {
        if (gulped.isEmpty() && strength == told)
            return;
        AbstractContraptionEntity entity = contraption.entity;
        if (!gulped.isEmpty()) {
            Vec3 at = centre(gulped.iterator().next());
            level.playSound(null, at.x, at.y, at.z, ElsewhereSounds.INTAKE_SWALLOW, SoundSource.BLOCKS, 0.5F, 0.9F + level.getRandom().nextFloat() * 0.2F);
        }
        MovingIntakePayload news = new MovingIntakePayload(entity.getId(), context.localPos, strength, List.copyOf(gulped));
        for (ServerPlayer player : PlayerLookup.tracking(entity))
            ServerPlayNetworking.send(player, news);
        told = strength;
        gulped.clear();
    }

    /** What the server says of it. */
    public void told(int strength, List<BlockPos> gulped) {
        this.strength = strength;
        for (BlockPos mouth : gulped)
            if (at(contraption, mouth) instanceof MovingIntake intake)
                intake.gulps++;
    }

    /** For players who see it only from now on. */
    void write() {
        context.data.putInt(STRENGTH, leads().strength);
        context.data.putFloat(IntakeBlockEntity.OPEN, leads().open);
    }

    void stop() {
        wind.stop(this::swallow);
        torn.letGo((ServerLevel) context.world, this::swallow);
        saved().putFloat(IntakeBlockEntity.OPEN, leads().open);
        if (isLeader())
            Aboard.share(contraption);
    }
}
