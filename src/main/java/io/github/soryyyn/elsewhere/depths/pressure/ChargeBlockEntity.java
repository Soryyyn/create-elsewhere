package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Holds what the lung it was made from held, and pumps can fill it up. Set off, it trembles, then tears every block in reach loose that
 * can be mined, and draws them, what lay in them and who stands near into its middle. There it is gone, and leaves one heap of few stacks.
 * It holds the heap until then, so that nothing is lost when the world is saved in between.
 */
public class ChargeBlockEntity extends SmartBlockEntity implements PressureHolder {
    public static final ResourceKey<DamageType> CRUSHED = ResourceKey.create(Registries.DAMAGE_TYPE, CreateElsewhere.asResource("charge"));
    /** Ticks in which it caves in, and all it tore loose arrives. */
    static final int CAVES_IN = 8;
    /** Ticks after which it sets off the next one in reach. */
    private static final int NEXT = 8;
    /** How much further than its reach the middle of a block may be, so that it takes a ball and not a diamond. */
    private static final double ROUND = 0.3;
    /** How many of the blocks it tears loose are seen flying. */
    private static final int SEEN = 90;
    private static final float PULLS = 0.7F;
    /** How fast the stacks of its heap roll apart, so that they can be told apart. */
    private static final double SPREADS = 0.06;
    private static final String PRESSURE = "Pressure", FUSE = "Fuse", CAVING = "Caving", HEAP = "Heap";

    private final Held held = new Held();
    private final List<ItemStack> heap = new ArrayList<>();
    /** Ticks until it tears the blocks loose, and then until it is gone. */
    private int fuse, caving;

    public ChargeBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.CHARGE_ENTITY, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    @Override
    public Held held() {
        return held;
    }

    @Override
    public float size() {
        return 1;
    }

    /** How many blocks away it takes them from. None while it pulls too weakly to go off. */
    public float reach() {
        return !reaches(ElsewhereConfig.CHARGE_LEAST_ATM) ? 0 : Mth.clampedMap(-atm(), ElsewhereConfig.CHARGE_LEAST_ATM, Pressure.DEEPEST,
            ElsewhereConfig.CHARGE_LEAST_REACH, ElsewhereConfig.CHARGE_MOST_REACH);
    }

    /** How hard it trembles, from 0 to 1 just before it caves in. */
    public float trembles(float partialTick) {
        return caving > 0 || fuse == 0 && getBlockState().getValue(ChargeBlock.SET_OFF) ? 1 : fuse > 0 ? 1 - Math.max(0, fuse - partialTick) / ElsewhereConfig.CHARGE_FUSE_TICKS : 0;
    }

    /** How far it has caved in, from 0 to 1. */
    public float caved(float partialTick) {
        return caving > 0 ? 1 - Math.max(0, caving - partialTick) / CAVES_IN : 0;
    }

    @Override
    public void initialize() {
        super.initialize();
        if (level.hasNeighborSignal(worldPosition))
            setOff();
    }

    void setOff() {
        setOff(ElsewhereConfig.CHARGE_FUSE_TICKS);
    }

    private void setOff(int ticks) {
        if (fuse > 0 || caving > 0 || !(level instanceof ServerLevel server))
            return;
        if (reach() == 0) {
            fizzle(server);
            return;
        }
        fuse = ticks;
        server.setBlockAndUpdate(worldPosition, getBlockState().setValue(ChargeBlock.SET_OFF, true));
        sound(server, ElsewhereSounds.VOID_LUNG_HISS, 2, 0.5F);
        notifyUpdate();
    }

    /** It pulls too weakly to cave in, and stays. */
    private void fizzle(ServerLevel level) {
        Vec3 at = Vec3.atCenterOf(worldPosition);
        sound(level, ElsewhereSounds.VOID_LUNG_HISS, 1, 1.4F);
        level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + 0.5, at.z, 8, 0.2, 0.1, 0.2, 0.03);
        if (getBlockState().getValue(ChargeBlock.SET_OFF))
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(ChargeBlock.SET_OFF, false));
        notifyUpdate();
    }

    @Override
    public void tick() {
        super.tick();
        if (level instanceof ServerLevel server) {
            BlockState state = getBlockState(), shown = state.setValue(ChargeBlock.ATM, PressureHolder.needle(atm()));
            if (shown != state) {
                server.setBlockAndUpdate(worldPosition, shown);
                sendData();
            }
        }
        if (fuse > 0) {
            fuse--;
            if (level instanceof ServerLevel server)
                if (fuse > 0)
                    strain(server);
                else
                    goOff(server);
        } else if (caving > 0) {
            caving--;
            if (level instanceof ServerLevel server)
                if (caving > 0)
                    drawNear(server);
                else
                    caveIn(server);
        }
    }

    private void strain(ServerLevel level) {
        float near = 1 - (float) fuse / ElsewhereConfig.CHARGE_FUSE_TICKS;
        if (fuse % Math.max(3, fuse / 4) == 0)
            sound(level, ElsewhereSounds.CONTRAPTION_CREAK, 2.5F, 0.6F + near);
        for (int i = 0; i < 1 + 5 * near; i++)
            Lung.drawIn(level, Vec3.atCenterOf(worldPosition), level.getRandom(), reach());
    }

    private void goOff(ServerLevel level) {
        float reach = reach();
        if (reach == 0) {
            fizzle(level);
            return;
        }
        caving = CAVES_IN;
        List<BlockPos> loose = loose(level, reach);
        show(level, loose);
        for (BlockPos pos : loose) {
            // what stood on a block that is gone may have fallen off by itself
            BlockState state = level.getBlockState(pos);
            if (!yields(level, pos, state))
                continue;
            Block.getDrops(state, level, pos, level.getBlockEntity(pos)).forEach(this::pile);
            level.removeBlock(pos, false);
        }
        Vec3 at = Vec3.atCenterOf(worldPosition);
        Lung.freeze(level, at, Mth.ceil(reach));
        for (int i = 0; i < 20 * reach; i++)
            Lung.drawIn(level, at, level.getRandom(), reach);
        hurt(level, at, reach + 1);
        sound(level, ElsewhereSounds.CONTRAPTION_BREAK, 4, 0.5F);
        level.gameEvent(null, GameEvent.EXPLODE, at);
        notifyUpdate();
    }

    /** It counts where they stand now: a moment later all of them are at its middle. */
    private void hurt(ServerLevel level, Vec3 at, float reach) {
        DamageSource crushed = new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(CRUSHED), at);
        for (LivingEntity entity : near(level, LivingEntity.class)) {
            float close = 1 - (float) entity.getBoundingBox().getCenter().distanceTo(at) / reach;
            entity.hurtServer(level, crushed, ElsewhereConfig.CHARGE_DAMAGE_AN_ATM * -atm() * close);
        }
    }

    private static boolean yields(ServerLevel level, BlockPos pos, BlockState state) {
        return !state.isAir() && !(state.getBlock() instanceof LiquidBlock) && state.getDestroySpeed(level, pos) >= 0;
    }

    /** Every block in reach that comes loose. Other Charges there go off next. */
    private List<BlockPos> loose(ServerLevel level, float reach) {
        List<BlockPos> loose = new ArrayList<>();
        int far = Mth.ceil(reach);
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-far, -far, -far), worldPosition.offset(far, far, far))) {
            if (pos.equals(worldPosition) || pos.distSqr(worldPosition) > Mth.square(reach + ROUND) || !yields(level, pos, level.getBlockState(pos)))
                continue;
            if (level.getBlockEntity(pos) instanceof ChargeBlockEntity next && next.reach() > 0)
                next.setOff(NEXT);
            else
                loose.add(pos.immutable());
        }
        return loose;
    }

    /** Lets some of them fly, first those that could be seen. */
    private void show(ServerLevel level, List<BlockPos> loose) {
        List<BlockPos> seen = new ArrayList<>(), hidden = new ArrayList<>();
        for (BlockPos pos : loose)
            (open(level, pos) ? seen : hidden).add(pos);
        Util.shuffle(seen, level.getRandom());
        Util.shuffle(hidden, level.getRandom());
        seen.addAll(hidden);
        for (BlockPos pos : seen.subList(0, Math.min(SEEN, seen.size())))
            Rubble.fly(level, pos, worldPosition);
    }

    private static boolean open(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.values())
            if (!level.getBlockState(pos.relative(side)).isSolidRender())
                return true;
        return false;
    }

    private void pile(ItemStack stack) {
        int left = stack.getCount();
        for (ItemStack there : heap)
            if (left > 0 && ItemStack.isSameItemSameComponents(there, stack)) {
                int more = Math.min(left, there.getMaxStackSize() - there.getCount());
                there.grow(more);
                left -= more;
            }
        if (left > 0)
            heap.add(stack.copyWithCount(left));
    }

    private <T extends Entity> List<T> near(ServerLevel level, Class<T> kind) {
        Vec3 at = Vec3.atCenterOf(worldPosition);
        float reach = reach() + 1;
        return level.getEntitiesOfClass(kind, new AABB(at, at).inflate(reach),
            entity -> !entity.isSpectator() && entity.getBoundingBox().getCenter().distanceTo(at) < reach);
    }

    private void drawNear(ServerLevel level) {
        for (Entity entity : near(level, Entity.class)) {
            if (!(entity instanceof LivingEntity || entity instanceof ItemEntity) || entity instanceof Player player && player.getAbilities().flying)
                continue;
            Vec3 way = Vec3.atCenterOf(worldPosition).subtract(entity.getBoundingBox().getCenter());
            entity.setDeltaMovement(way.normalize().scale(Math.min(PULLS, way.length() / 3)));
            entity.resetFallDistance();
            entity.needsSync = true;
            entity.syncVelocity = true;
        }
    }

    private void caveIn(ServerLevel level) {
        Vec3 at = Vec3.atCenterOf(worldPosition);
        for (ItemEntity item : near(level, ItemEntity.class)) {
            pile(item.getItem());
            item.discard();
        }
        Lung.implode(level, at, getBlockState().setValue(ChargeBlock.SET_OFF, false));
        level.removeBlock(worldPosition, false);
    }

    /** What it tore loose lies where it was, also when somebody mines it while it caves in. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (!(level instanceof ServerLevel server))
            return;
        Vec3 at = Vec3.atCenterOf(pos);
        for (ItemStack stack : heap) {
            ItemEntity item = new ItemEntity(server, at.x, at.y - 0.25, at.z, stack, server.getRandom().triangle(0, SPREADS), 0.1,
                server.getRandom().triangle(0, SPREADS));
            item.setDefaultPickUpDelay();
            server.addFreshEntity(item);
        }
        heap.clear();
    }

    private void sound(ServerLevel level, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, volume, pitch);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        held.write(view, PRESSURE);
        view.putInt(FUSE, fuse);
        view.putInt(CAVING, caving);
        if (!clientPacket)
            view.store(HEAP, ItemStack.CODEC.listOf(), List.copyOf(heap));
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        held.read(view, PRESSURE, Held.BOTTOM);
        fuse = view.getIntOr(FUSE, 0);
        caving = view.getIntOr(CAVING, 0);
        if (!clientPacket) {
            heap.clear();
            view.read(HEAP, ItemStack.CODEC.listOf()).ifPresent(heap::addAll);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        held.read(components, ElsewhereDataComponents.STORED_PRESSURE, Held.BOTTOM);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        held.write(components, ElsewhereDataComponents.STORED_PRESSURE);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        Held.discard(output, PRESSURE);
        output.discard(FUSE);
        output.discard(CAVING);
        output.discard(HEAP);
    }
}
