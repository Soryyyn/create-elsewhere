package io.github.soryyyn.elsewhere.depths.pressure.machine;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.content.processing.recipe.HeatCondition;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Cooks a Potion of Slow Falling over heat until nothing is left in the pot but thin air, a minute a potion, twice as
 * fast seething. Two potions pull -1 atm, as hard as it gets at home; pumps and engines take it out.
 */
public class CondenserBlockEntity extends SmartBlockEntity implements PressureHolder {
    public static final float SIZE = 2;
    /** As hard as it pulls when full: a kitchen makes no stronger vacuum than this. */
    public static final float MOST = 1;
    /** Ticks a potion takes over kindled heat. */
    public static final int COOKS = 1200;
    public static final int POTION = 0, BOTTLES = 1;
    private static final String PRESSURE = "Pressure";
    private static final int[] SLOTS = {POTION, BOTTLES};
    private final Pot pot = new Pot();
    private float pressure;
    private int progress;
    private boolean cooking;

    public CondenserBlockEntity(BlockPos pos, BlockState state) {
        super(PressureMachines.CONDENSER_ENTITY, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    public static boolean isThinAir(ItemStack stack) {
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        return stack.is(Items.POTION) && contents != null && (contents.is(Potions.SLOW_FALLING) || contents.is(Potions.LONG_SLOW_FALLING));
    }

    public WorldlyContainer pot() {
        return pot;
    }

    public boolean cooking() {
        return cooking;
    }

    /** How far the potion in the pot is cooked, from 0 to 1. */
    public float progress() {
        return progress / (float) COOKS;
    }

    public boolean hasPotion() {
        return !pot.getItem(POTION).isEmpty();
    }

    /** How fast the heat under it cooks: 0 for none or smouldering, 1 kindled, 2 seething. */
    public int heat() {
        if (level == null)
            return 0;
        HeatLevel heat = BasinBlockEntity.getHeatLevelOf(level.getBlockState(worldPosition.below()));
        return HeatCondition.SUPERHEATED.testBlazeBurner(heat) ? 2 : HeatCondition.HEATED.testBlazeBurner(heat) ? 1 : 0;
    }

    /** Puts a potion of thin air in by hand. */
    public boolean addPotion(ItemStack stack) {
        if (!isThinAir(stack) || hasPotion())
            return false;
        pot.setItem(POTION, stack.copyWithCount(1));
        return true;
    }

    /** Takes the empty bottles out by hand. */
    public ItemStack takeBottles() {
        ItemStack bottles = pot.getItem(BOTTLES);
        pot.setItem(BOTTLES, ItemStack.EMPTY);
        return bottles;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null)
            return;
        if (level.isClientSide()) {
            if (cooking && level.getRandom().nextInt(4) == 0)
                level.addParticle(ParticleTypes.WHITE_SMOKE, worldPosition.getX() + 0.5 + (level.getRandom().nextFloat() - 0.5) * 0.2,
                    worldPosition.getY() + 1.15, worldPosition.getZ() + 0.5 + (level.getRandom().nextFloat() - 0.5) * 0.2, 0, 0.04, 0);
            return;
        }
        int heat = heat();
        ItemStack bottles = pot.getItem(BOTTLES);
        boolean cooks = heat > 0 && hasPotion() && pressure < SIZE * MOST && bottles.getCount() < Items.GLASS_BOTTLE.getDefaultMaxStackSize();
        if (cooks) {
            int step = Math.min(heat, COOKS - progress);
            progress += step;
            pressure = Math.min(SIZE * MOST, pressure + step / (float) COOKS);
            if (level.getGameTime() % 80 == 0)
                level.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.5F, 0.6F);
            if (progress >= COOKS) {
                progress = 0;
                pot.setItem(POTION, ItemStack.EMPTY);
                pot.setItem(BOTTLES, bottles.isEmpty() ? new ItemStack(Items.GLASS_BOTTLE) : bottles.copyWithCount(bottles.getCount() + 1));
                level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 0.7F);
            }
        }
        if (cooks != cooking) {
            cooking = cooks;
            sendData();
        }
        showFull();
        setChanged();
        if (level.getGameTime() % 10 == 0)
            sendData();
    }

    private void showFull() {
        BlockState state = getBlockState();
        int needle = PressureHolder.needle(atm());
        if (state.getValue(CondenserBlock.ATM) != needle)
            level.setBlockAndUpdate(worldPosition, state.setValue(CondenserBlock.ATM, needle));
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
        return 0;
    }

    @Override
    public float drain(float most, boolean simulate) {
        float given = Math.max(0, Math.min(most, pressure));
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
            Containers.dropContents(level, worldPosition, pot);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.putFloat(PRESSURE, pressure);
        view.putInt("Progress", progress);
        view.putBoolean("Cooking", cooking);
        ContainerHelper.saveAllItems(view.child("Pot"), pot.getItems());
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        pressure = view.getFloatOr(PRESSURE, 0);
        progress = view.getIntOr("Progress", 0);
        cooking = view.getBooleanOr("Cooking", false);
        pot.getItems().replaceAll(stack -> ItemStack.EMPTY);
        view.child("Pot").ifPresent(items -> ContainerHelper.loadAllItems(items, pot.getItems()));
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

    /** A potion goes in, the empty bottles come out. */
    private class Pot extends SimpleContainer implements WorldlyContainer {
        Pot() {
            super(2);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot == POTION && isThinAir(stack);
        }

        @Override
        public int getMaxStackSize() {
            return Items.GLASS_BOTTLE.getDefaultMaxStackSize();
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return SLOTS;
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
            return slot == POTION && getItem(POTION).isEmpty() && isThinAir(stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return slot == BOTTLES;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            CondenserBlockEntity.this.setChanged();
        }
    }
}
