package io.github.soryyyn.elsewhere.lost;

import com.zurrtum.create.content.kinetics.base.GeneratingKineticBlockEntity;
import io.github.soryyyn.elsewhere.registry.LostMachines;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Lives off food: each point of hunger it fills keeps it beating for 10 seconds. The more kinds there were among its last
 * three meals, the faster it beats.
 */
public class HeartBlockEntity extends GeneratingKineticBlockEntity {
    public static final int MEALS = 3, SLOWEST = 16, TICKS_PER_POINT = 200;
    private final SimpleContainer stomach = new SimpleContainer(MEALS) {
        /** A slot for each kind, so that one kind never fills it up. */
        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            if (!isFood(stack))
                return false;
            for (int i = 0; i < MEALS; i++)
                if (i != slot && getItem(i).is(stack.getItem()))
                    return false;
            return true;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            HeartBlockEntity.this.setChanged();
        }
    };
    private final List<Item> meals = new ArrayList<>();
    private int left;

    public HeartBlockEntity(BlockPos pos, BlockState state) {
        super(LostMachines.HEART_ENTITY, pos, state);
    }

    public static boolean isFood(ItemStack stack) {
        FoodProperties food = stack.get(DataComponents.FOOD);
        return food != null && food.nutrition() > 0;
    }

    public SimpleContainer stomach() {
        return stomach;
    }

    public int kinds() {
        return new HashSet<>(meals).size();
    }

    public boolean starves() {
        return left <= 0;
    }

    /** Whether the next tick brings the next meal. */
    public boolean digested() {
        return left <= 1;
    }

    /** How long a beat takes: faster the faster it turns. */
    public int beatTicks() {
        return Math.max(8, Math.round(640 / Math.max(1, Math.abs(getSpeed()))));
    }

    /** Takes one of them, if there is room for it. */
    boolean feed(ItemStack food) {
        for (int i = 0; i < MEALS; i++) {
            ItemStack there = stomach.getItem(i);
            if (!stomach.canPlaceItem(i, food) || !there.isEmpty() && !(ItemStack.isSameItemSameComponents(there, food)
                && there.getCount() < there.getMaxStackSize()))
                continue;
            if (there.isEmpty())
                stomach.setItem(i, food.copyWithCount(1));
            else
                there.grow(1);
            stomach.setChanged();
            return true;
        }
        return false;
    }

    @Override
    public void initialize() {
        super.initialize();
        if (!hasSource() || getGeneratedSpeed() > getTheoreticalSpeed())
            updateGeneratedRotation();
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide() && getSpeed() != 0 && level.getGameTime() % beatTicks() == 0)
            level.playLocalSound(worldPosition, SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, 0.25f, 1.1f, false);
        if (level.isClientSide() || left > 0 && --left > 0)
            return;
        boolean lived = getSpeed() != 0;
        if (!eat() && !lived && getGeneratedSpeed() == 0)
            return;
        updateGeneratedRotation();
    }

    /** What it ate least lately. */
    private boolean eat() {
        ItemStack next = ItemStack.EMPTY;
        for (ItemStack food : stomach.getItems())
            if (!food.isEmpty() && (next.isEmpty() || meals.lastIndexOf(food.getItem()) < meals.lastIndexOf(next.getItem())))
                next = food;
        if (next.isEmpty())
            return false;
        left = next.get(DataComponents.FOOD).nutrition() * TICKS_PER_POINT;
        meals.add(next.getItem());
        if (meals.size() > MEALS)
            meals.removeFirst();
        next.shrink(1);
        stomach.setChanged();
        level.playSound(null, worldPosition, SoundEvents.PLAYER_BURP, SoundSource.BLOCKS, 0.3f, 0.5f);
        return true;
    }

    @Override
    public float getGeneratedSpeed() {
        return starves() ? 0 : SLOWEST << Math.max(0, kinds() - 1);
    }

    @Override
    public void destroy() {
        super.destroy();
        if (level != null && !level.isClientSide())
            Containers.dropContents(level, worldPosition, stomach);
    }

    @Override
    public boolean isNoisy() {
        return false;
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.putInt("Left", left);
        view.store("Meals", BuiltInRegistries.ITEM.byNameCodec().listOf(), meals);
        ContainerHelper.saveAllItems(view.child("Stomach"), stomach.getItems());
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        left = view.getIntOr("Left", 0);
        meals.clear();
        view.read("Meals", BuiltInRegistries.ITEM.byNameCodec().listOf()).ifPresent(meals::addAll);
        stomach.getItems().replaceAll(stack -> ItemStack.EMPTY);
        view.child("Stomach").ifPresent(items -> ContainerHelper.loadAllItems(items, stomach.getItems()));
    }
}
