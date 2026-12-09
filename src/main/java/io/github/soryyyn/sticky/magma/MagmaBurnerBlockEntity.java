package io.github.soryyyn.sticky.magma;

import com.zurrtum.create.content.fluids.tank.FluidTankBlock;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.processing.basin.BasinBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.behaviour.filtering.ServerFilteringBehaviour;
import com.zurrtum.create.foundation.blockEntity.behaviour.scrollValue.ServerScrollOptionBehaviour;
import io.github.soryyyn.sticky.heat.HeatNetworks;
import io.github.soryyyn.sticky.heat.HeatSummary;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * A Magma Burner: a caged magma cube that eats whatever it is fed and heats the basin or boiler above it, like a fueled
 * blaze burner. Its heat is in its block state ({@link BlazeBurnerBlock#HEAT_LEVEL}), so Create's basins and boilers
 * read it as they read a blaze burner's.
 * <ul>
 * <li>Heating, it burns what it eats for {@link MagmaFuel#ticks} each, Liquid Magma from its tank 100 mB at a time, up
 * to {@link MagmaFuel#MAX}; it takes only what fits, except nearly out, when it takes anything and fills to the top. A Magma Brulee superheats it. With nothing to heat above it,
 * it pauses and keeps its fuel.</li>
 * <li>Dispersing, it destroys one item a second and gives no heat.</li>
 * </ul>
 * The cube's size shows how full it is: small up to a third, medium up to two thirds, large above.
 */
public class MagmaBurnerBlockEntity extends SmartBlockEntity {
    /** How often, in ticks, a dispersing burner destroys an item. */
    public static final int DISPERSE_TICKS = 20;

    public final MagmaBurnerFeed feed = new MagmaBurnerFeed(this);
    public final MagmaTank magma = new MagmaTank(this::setChanged);
    private ServerFilteringBehaviour filtering;
    private ServerScrollOptionBehaviour<MagmaBurnerMode> mode;
    /** Ticks of heat left, and of superheat (burnt first). */
    private int burn, superheat;
    private int disperseIn = DISPERSE_TICKS;
    /** The fill (0 to 1) last sent to clients, to send it again only when the cube's size would change. */
    private float sentFill = -1;
    /** How big the cube is drawn (1 is a small magma cube), growing and shrinking to its size, on the client. */
    private float cubeScale = -1, cubeScaleO;
    private int animationTicks;
    /** The heat network it is on (the Heat Pipe it stands on), as {@link HeatNetworks} last worked it out; null if none. */
    private @Nullable HeatSummary network;
    /** What it last gave its network, to tell it when that changes. */
    private @Nullable HeatLevel contributed;
    /** The cube's scale for each size: small, medium, large. */
    private static final float[] CUBE_SCALES = {0.7f, 0.95f, 1.2f};

    public MagmaBurnerBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.MAGMA_BURNER, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        behaviours.add(filtering = new ServerFilteringBehaviour(this));
        mode = new ServerScrollOptionBehaviour<>(MagmaBurnerMode.class, this);
        mode.withCallback(value -> {
            updateHeat();
            notifyUpdate();
        });
        behaviours.add(mode);
        behaviours.add(new DirectBeltInputBehaviour(this));
    }

    // ---- what it does ----

    public MagmaBurnerMode mode() {
        return mode == null ? MagmaBurnerMode.HEAT : mode.get();
    }

    /** Switches it to heat or to disperse, as the wrench on its side does. */
    public void setMode(MagmaBurnerMode value) {
        mode.setValue(value.ordinal());
    }

    public ServerFilteringBehaviour filtering() {
        return filtering;
    }

    public boolean passesFilter(ItemStack stack) {
        return filtering == null || filtering.test(stack);
    }

    /** Whether there is room for {@code stack}'s heat (heating); nearly out, it takes anything and fills up. */
    public boolean fits(ItemStack stack) {
        return heat() + MagmaFuel.ticks(stack) <= MagmaFuel.MAX || heat() < MagmaFuel.FADING;
    }

    /** Ticks of heat left, superheat included. */
    public int heat() {
        return burn + superheat;
    }

    public int burn() {
        return burn;
    }

    public int superheat() {
        return superheat;
    }

    /** How full it is, 0 to 1. */
    public float fill() {
        return Math.min(1, heat() / (float) MagmaFuel.MAX);
    }

    /** How big the cube is: 0 small (up to a third full), 1 medium (up to two thirds), 2 large. */
    public static int size(float fill) {
        return fill <= 1 / 3f ? 0 : fill <= 2 / 3f ? 1 : 2;
    }

    /**
     * Feeds it one of {@code stack} by hand, or (dispersing) as many as fit. Returns how many it took; nothing that
     * doesn't pass its filter or (heating) doesn't fit.
     */
    public int feedByHand(ItemStack stack) {
        if (level == null || !accepts(stack))
            return 0;
        if (mode() == MagmaBurnerMode.DISPERSE) {
            ItemStack in = feed.getItem(0);
            int count = Math.min(stack.getCount(), stack.getMaxStackSize() - in.getCount());
            feed.setItem(0, stack.copyWithCount(in.getCount() + count));
            return count;
        }
        eat(stack);
        return 1;
    }

    /**
     * Whether it takes {@code stack} by hand: it passes the filter, and (heating) its heat fits, or (dispersing) it
     * stacks with what is waiting. On the client, where what waits isn't known, any passing item.
     */
    public boolean accepts(ItemStack stack) {
        if (stack.isEmpty() || !passesFilter(stack))
            return false;
        if (mode() == MagmaBurnerMode.HEAT)
            return fits(stack);
        ItemStack in = feed.getItem(0);
        return in.isEmpty() || ItemStack.isSameItemSameComponents(in, stack) && in.getCount() < in.getMaxStackSize();
    }

    /** Burns one of {@code stack}: its heat, or superheat. */
    private void eat(ItemStack stack) {
        int ticks = Math.min(MagmaFuel.ticks(stack), MagmaFuel.MAX - heat());
        if (MagmaFuel.superheats(stack))
            superheat += ticks;
        else
            burn += ticks;
        if (level instanceof ServerLevel server) {
            BlockPos pos = getBlockPos();
            server.playSound(null, pos, SoundEvents.MAGMA_CUBE_SQUISH_SMALL, SoundSource.BLOCKS, 0.5f,
                0.8f + level.getRandom().nextFloat() * 0.3f);
            server.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 2, 0.15,
                0.05, 0.15, 0);
        }
        updateHeat();
        setChanged();
    }

    /**
     * What it gives a heat network: nothing when it has no fuel or disperses, else kindled, or seething while
     * superheated.
     */
    public HeatLevel contribution() {
        if (mode() == MagmaBurnerMode.DISPERSE || heat() == 0)
            return HeatLevel.NONE;
        return superheat > 0 ? HeatLevel.SEETHING : HeatLevel.KINDLED;
    }

    /** The heat network it is on; null if it touches no Heat Pipe. */
    public @Nullable HeatSummary network() {
        return network;
    }

    public void setNetwork(@Nullable HeatSummary value) {
        if (Objects.equals(network, value))
            return;
        network = value;
        updateHeat();
        notifyUpdate();
    }

    /** Whether it burns its fuel: on a network while that works, else while it has something above to heat. */
    public boolean working() {
        return network != null ? network.working() : heatsSomething();
    }

    @Override
    public void initialize() {
        super.initialize();
        if (level != null && !level.isClientSide())
            HeatNetworks.markDirty(level, worldPosition);
    }

    /** Whether it has something to heat: a basin or a boiler (a fluid tank) above it. */
    public boolean heatsSomething() {
        if (level == null)
            return false;
        BlockPos above = getBlockPos().above();
        return BasinBlock.isBasin(level, above) || level.getBlockState(above).getBlock() instanceof FluidTankBlock;
    }

    // ---- ticking ----

    @Override
    public void tick() {
        super.tick();
        if (level == null)
            return;
        if (level.isClientSide()) {
            tickClient();
            return;
        }
        // its network hears when it lights, goes out, is superheated or starts dispersing
        HeatLevel contribution = contribution();
        if (contribution != contributed) {
            contributed = contribution;
            HeatNetworks.markDirty(level, worldPosition);
        } else if (network != null && (level.getGameTime() + worldPosition.asLong()) % 100 == 0)
            // now and then anyway, should a change have slipped by
            HeatNetworks.markDirty(level, worldPosition);
        if (mode() == MagmaBurnerMode.DISPERSE) {
            disperse();
            updateHeat();
            return;
        }
        ItemStack in = feed.getItem(0);
        if (!in.isEmpty()) {
            // what funnels, chutes and belts put in: burnt at once, one at a time
            if (fits(in))
                eat(in.copyWithCount(1));
            in.shrink(1);
            feed.setItem(0, in.isEmpty() ? ItemStack.EMPTY : in);
        }
        if (magma.getFluid().getAmount() >= MagmaFuel.MAGMA_DROPLETS
            && burn + superheat + MagmaFuel.MAGMA_CREAM <= MagmaFuel.MAX && magma.drain(MagmaFuel.MAGMA_DROPLETS)) {
            burn += MagmaFuel.MAGMA_CREAM;
            setChanged();
        }
        if (working()) {
            if (superheat > 0)
                superheat--;
            else if (burn > 0)
                burn--;
        }
        updateHeat();
        if (size(fill()) != size(sentFill) || (fill() == 0) != (sentFill == 0))
            notifyUpdate();
    }

    /** The cube grows and shrinks to its size, and it smokes or flames as hot as it burns. */
    private void tickClient() {
        animationTicks++;
        float target = CUBE_SCALES[size(fill())];
        cubeScaleO = cubeScale < 0 ? target : cubeScale;
        cubeScale = cubeScale < 0 ? target : cubeScale + (target - cubeScale) * 0.1f;
        if (isVirtual())
            return;
        var random = level.getRandom();
        double x = worldPosition.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
        double y = worldPosition.getY() + 0.5 + random.nextDouble() * 0.3;
        double z = worldPosition.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
        switch (getBlockState().getValue(BlazeBurnerBlock.HEAT_LEVEL)) {
            case SEETHING -> {
                if (random.nextInt(3) == 0)
                    level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 0, 0.03, 0);
            }
            case KINDLED, FADING -> {
                if (random.nextInt(6) == 0)
                    level.addParticle(ParticleTypes.FLAME, x, y, z, 0, 0.02, 0);
            }
            case SMOULDERING -> {
                if (random.nextInt(20) == 0)
                    level.addParticle(ParticleTypes.SMOKE, x, y, z, 0, 0.02, 0);
            }
            default -> {
            }
        }
    }

    /** How big the cube is drawn, between ticks. */
    public float cubeScale(float partial) {
        return cubeScale < 0 ? CUBE_SCALES[size(fill())] : cubeScaleO + (cubeScale - cubeScaleO) * partial;
    }

    public int animationTicks() {
        return animationTicks;
    }

    /** Destroys one item a second. */
    private void disperse() {
        ItemStack in = feed.getItem(0);
        if (in.isEmpty()) {
            disperseIn = DISPERSE_TICKS;
            return;
        }
        if (--disperseIn > 0)
            return;
        disperseIn = DISPERSE_TICKS;
        in.shrink(1);
        feed.setItem(0, in.isEmpty() ? ItemStack.EMPTY : in);
        if (level instanceof ServerLevel server) {
            BlockPos pos = getBlockPos();
            server.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.25f,
                1.4f + level.getRandom().nextFloat() * 0.4f);
            server.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 2,
                0.15, 0.05, 0.15, 0.01);
        }
        setChanged();
    }

    /** How hot it is: superheated on a brulee, heated on fuel (fading when nearly out), smouldering without. */
    public HeatLevel heatLevel() {
        if (mode() == MagmaBurnerMode.DISPERSE)
            return HeatLevel.NONE;
        // on a network: as hot as the network, cold while it is overloaded
        if (network != null) {
            if (contribution() == HeatLevel.NONE || network.overloaded() || network.burners() == 0)
                return HeatLevel.SMOULDERING;
            if (network.level() == HeatLevel.KINDLED && superheat == 0 && burn < MagmaFuel.FADING)
                return HeatLevel.FADING;
            return network.level();
        }
        if (superheat > 0)
            return HeatLevel.SEETHING;
        if (burn > 0)
            return burn < MagmaFuel.FADING ? HeatLevel.FADING : HeatLevel.KINDLED;
        return HeatLevel.SMOULDERING;
    }

    private void updateHeat() {
        if (level == null || level.isClientSide())
            return;
        BlockState state = getBlockState();
        HeatLevel heat = heatLevel();
        if (state.getValue(BlazeBurnerBlock.HEAT_LEVEL) != heat)
            level.setBlockAndUpdate(getBlockPos(), state.setValue(BlazeBurnerBlock.HEAT_LEVEL, heat));
    }

    // ---- saving ----

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.putInt("Burn", burn);
        view.putInt("Superheat", superheat);
        if (clientPacket) {
            sentFill = fill();
            if (network != null)
                network.write(view.child("Network"));
            return;
        }
        feed.write(view);
        magma.write(view.child("Magma"));
        view.putInt("DisperseIn", disperseIn);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        burn = view.getIntOr("Burn", 0);
        superheat = view.getIntOr("Superheat", 0);
        if (clientPacket) {
            network = view.child("Network").map(HeatSummary::read).orElse(null);
            return;
        }
        feed.read(view);
        view.child("Magma").ifPresent(magma::read);
        disperseIn = view.getIntOr("DisperseIn", DISPERSE_TICKS);
    }
}
