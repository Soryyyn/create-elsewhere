package io.github.soryyyn.elsewhere.depths.pressure.machine;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereTriggers;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import io.github.soryyyn.elsewhere.unstablematter.UnstableMatterTank;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Boils ender pearls away into Unstable Matter under glass, only at -10 atm: a pearl a cycle, which takes it when it
 * starts and draws a lung's 1 atm while it boils. Once its gauge shows less than -10 it waits until it is back at a full
 * -10. It never fills by itself; pumps keep it at -10. Mined, its item keeps its pressure.
 */
public class BellJarBlockEntity extends SmartBlockEntity implements PressureHolder {
    public static final float SIZE = 1;
    /** Pressure a pearl draws over its cycle: what a lung at -1 atm holds. */
    public static final float DRAWS = 1;
    public static final int CYCLE = 100;
    /** Millibuckets of Unstable Matter a pearl boils into. */
    public static final int YIELD = 100;
    public static final int TANK = 1000;
    public static final int PEARLS = 16;
    private static final String PRESSURE = "Pressure";
    private static final int[] SLOTS = {0};
    private final Pearls pearls = new Pearls();
    private final BellJarMatter matter = new BellJarMatter(TANK * UnstableMatterTank.MB, this::setChanged);
    private float pressure;
    private int progress;
    private boolean boiling, pulls;
    private float shown, shownBefore;
    private boolean seen;

    public BellJarBlockEntity(BlockPos pos, BlockState state) {
        super(PressureMachines.BELL_JAR_ENTITY, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    public WorldlyContainer pearls() {
        return pearls;
    }

    public BellJarMatter matter() {
        return matter;
    }

    public int pearlCount() {
        return pearls.getItem(0).getCount();
    }

    public boolean boiling() {
        return boiling;
    }

    /** How far the pearl boiling now is gone, from 0 to 1. */
    public float progress() {
        return progress / (float) CYCLE;
    }

    /**
     * Whether it pulls hard enough to boil a pearl: from a full -10 atm until its gauge falls below -10, then not before it
     * is full again. A pump slower than a pearl draws would otherwise hold it on the edge, stopping and starting every tick.
     */
    public boolean pulls() {
        return pulls;
    }

    /** Client: how full of Unstable Matter to draw it, from 0 to 1, eased towards what the server says. */
    public float matterLevel(float partialTick) {
        return shownBefore + (shown - shownBefore) * partialTick;
    }

    /** Puts pearls in by hand, as many as fit, and says whether any went in. */
    public boolean add(ItemStack stack) {
        if (!stack.is(Items.ENDER_PEARL))
            return false;
        ItemStack in = pearls.getItem(0);
        int moved = Math.min(stack.getCount(), PEARLS - in.getCount());
        if (moved <= 0)
            return false;
        pearls.setItem(0, stack.copyWithCount(in.getCount() + moved));
        stack.shrink(moved);
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null)
            return;
        if (level.isClientSide()) {
            clientTick();
            return;
        }
        boil();
        int needle = PressureHolder.needle(atm());
        boolean pulled = pulls;
        pulls = pulls ? needle == (int) Pressure.DEEPEST : reaches(Pressure.DEEPEST);
        if (pulls != pulled)
            sendData();
        BlockState state = getBlockState();
        if (state.getValue(BellJarBlock.ATM) != needle)
            level.setBlockAndUpdate(worldPosition, state.setValue(BellJarBlock.ATM, needle));
        setChanged();
        if (level.getGameTime() % 10 == 0)
            sendData();
    }

    private void boil() {
        if (!boiling) {
            if (!pulls || pearls.isEmpty() || matter.room() < YIELD)
                return;
            pearls.removeItem(0, 1);
            boiling = true;
            progress = 0;
            level.playSound(null, worldPosition, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.6F, 0.6F);
            sendData();
            return;
        }
        float draw = DRAWS / CYCLE;
        if (!pulls || pressure < draw)
            return;
        pressure -= draw;
        progress++;
        if (progress % 40 == 1)
            level.playSound(null, worldPosition, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS, 0.25F, 0.6F);
        if (progress < CYCLE)
            return;
        matter.add(YIELD);
        if (level instanceof ServerLevel server)
            ElsewhereTriggers.PEARL_BOILED.triggerNear(server, Vec3.atCenterOf(worldPosition), 16);
        boiling = false;
        progress = 0;
        sendData();
    }

    private void clientTick() {
        float target = matter.millibuckets() / (float) TANK;
        if (!seen)
            shown = target;
        seen = true;
        shownBefore = shown;
        shown += (target - shown) * 0.25F;
        if (Math.abs(target - shown) < 0.001F)
            shown = target;
        if (!boiling || !pulls)
            return;
        progress = Math.min(CYCLE, progress + 1);
        RandomSource random = level.getRandom();
        if (random.nextInt(5) == 0)
            level.addParticle(ElsewhereParticleTypes.UNSTABLE_MATTER_RISE, worldPosition.getX() + 0.5 + (random.nextFloat() - 0.5) * 0.15,
                worldPosition.getY() + 0.55, worldPosition.getZ() + 0.5 + (random.nextFloat() - 0.5) * 0.15, 0, 0, 0);
    }

    @Override
    public float pressure() {
        return pressure;
    }

    @Override
    public float size() {
        return SIZE;
    }

    @Override
    public float fill(float most, boolean simulate) {
        float taken = Mth.clamp(most, 0, capacity() - pressure);
        if (!simulate && taken > 0) {
            pressure += taken;
            setChanged();
        }
        return taken;
    }

    @Override
    public float drain(float most, boolean simulate) {
        float given = Mth.clamp(most, 0, pressure);
        if (!simulate && given > 0) {
            pressure -= given;
            setChanged();
        }
        return given;
    }

    @Override
    public void destroy() {
        super.destroy();
        if (level instanceof ServerLevel)
            Containers.dropContents(level, worldPosition, pearls);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.putFloat(PRESSURE, pressure);
        view.putInt("Progress", progress);
        view.putBoolean("Boiling", boiling);
        view.putBoolean("Pulls", pulls);
        ContainerHelper.saveAllItems(view.child("Pearls"), pearls.getItems());
        matter.write(view.child("Matter"));
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        pressure = view.getFloatOr(PRESSURE, 0);
        progress = view.getIntOr("Progress", 0);
        boiling = view.getBooleanOr("Boiling", false);
        pulls = view.getBooleanOr("Pulls", false);
        pearls.getItems().replaceAll(stack -> ItemStack.EMPTY);
        view.child("Pearls").ifPresent(items -> ContainerHelper.loadAllItems(items, pearls.getItems()));
        matter.setFluid(FluidStack.EMPTY);
        view.child("Matter").ifPresent(matter::read);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        pressure = components.getOrDefault(ElsewhereDataComponents.STORED_PRESSURE, 0F);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (pressure > 0)
            components.set(ElsewhereDataComponents.STORED_PRESSURE, pressure);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard(PRESSURE);
    }

    /** Ender pearls, up to 16, from a hand, a hopper or a funnel on the top or a side. None come out. */
    private class Pearls extends SimpleContainer implements WorldlyContainer {
        Pearls() {
            super(1);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return stack.is(Items.ENDER_PEARL);
        }

        @Override
        public int getMaxStackSize() {
            return PEARLS;
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return SLOTS;
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
            return side != Direction.DOWN && canPlaceItem(slot, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return false;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            BellJarBlockEntity.this.setChanged();
        }
    }
}
