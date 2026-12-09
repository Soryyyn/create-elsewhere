package io.github.soryyyn.sticky.hive;

import com.zurrtum.create.content.logistics.box.PackageItem;
import io.github.soryyyn.sticky.registry.StickyItems;
import io.github.soryyyn.sticky.registry.StickyMenuTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The Apiary's screen: its bee slots, one slot per upgrade, the packages waiting for a bee and what bees brought in,
 * with the player's inventory below. Honey and bees out flying come along as data slots.
 */
public class ApiaryMenu extends AbstractContainerMenu {
    // where the slots sit on the screen (the item's top left corner)
    public static final int BEES_X = 8, TOP_Y = 20, UPGRADES_X = 116;
    public static final int WAITING_Y = 66, ARRIVED_Y = 98, INVENTORY_Y = 132;
    private static final int HIVE_SLOTS = ApiaryInventory.SIZE;

    public final BlockPos pos;
    private final Container hive;
    private final ContainerData data;
    private final @Nullable ApiaryBlockEntity blockEntity;

    /** On the client, opened by the server. */
    public ApiaryMenu(int id, Inventory playerInventory, BlockPos pos) {
        this(id, playerInventory, pos, new ApiaryInventory(() -> {
        }), new SimpleContainerData(3), null);
    }

    /** On the server. */
    public ApiaryMenu(int id, Inventory playerInventory, ApiaryBlockEntity hive) {
        this(id, playerInventory, hive.getBlockPos(), hive.inventory, hive.data, hive);
    }

    private ApiaryMenu(int id, Inventory playerInventory, BlockPos pos, Container hive, ContainerData data,
        @Nullable ApiaryBlockEntity blockEntity) {
        super(StickyMenuTypes.APIARY, id);
        this.pos = pos;
        this.hive = hive;
        this.data = data;
        this.blockEntity = blockEntity;
        for (int i = 0; i < ApiaryInventory.BEE_SLOTS; i++)
            addSlot(new BeeSlot(hive, ApiaryInventory.BEES + i, BEES_X + 18 * i, TOP_Y));
        for (HiveUpgrade upgrade : HiveUpgrade.values())
            addSlot(new OneSlot(hive, ApiaryInventory.slotOf(upgrade), UPGRADES_X + 18 * upgrade.ordinal(), TOP_Y));
        for (int i = 0; i < ApiaryInventory.WAITING_SLOTS; i++)
            addSlot(new Slot(hive, ApiaryInventory.WAITING + i, 8 + 18 * i, WAITING_Y));
        for (int i = 0; i < ApiaryInventory.ARRIVED_SLOTS; i++)
            addSlot(new Slot(hive, ApiaryInventory.ARRIVED + i, 8 + 18 * i, ARRIVED_Y));
        addStandardInventorySlots(playerInventory, 8, INVENTORY_Y);
        addDataSlots(data);
    }

    public int honeyMb() {
        return data.get(0);
    }

    public int capacityMb() {
        return data.get(1);
    }

    public int beesOut() {
        return data.get(2);
    }

    /** A Mechanical Bee: fits while the hive has fewer than four bees, home and out together. */
    private class BeeSlot extends Slot {
        BeeSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (!stack.is(StickyItems.MECHANICAL_BEE))
                return false;
            int home = 0;
            for (int i = 0; i < ApiaryInventory.BEE_SLOTS; i++)
                if (!hive.getItem(ApiaryInventory.BEES + i).isEmpty())
                    home++;
            return home + beesOut() < ApiaryInventory.BEE_SLOTS;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    /** An upgrade slot: takes its own upgrade, one. */
    private static class OneSlot extends Slot {
        OneSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem())
            return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (index < HIVE_SLOTS) {
            if (!moveItemStackTo(stack, HIVE_SLOTS, slots.size(), true))
                return ItemStack.EMPTY;
        } else if (stack.is(StickyItems.MECHANICAL_BEE)) {
            if (!moveItemStackTo(stack, ApiaryInventory.BEES, ApiaryInventory.BEES + ApiaryInventory.BEE_SLOTS, false))
                return ItemStack.EMPTY;
        } else if (HiveUpgrade.of(stack) != null) {
            int target = ApiaryInventory.slotOf(HiveUpgrade.of(stack));
            if (!moveItemStackTo(stack, target, target + 1, false))
                return ItemStack.EMPTY;
        } else if (PackageItem.isPackage(stack)) {
            if (!moveItemStackTo(stack, ApiaryInventory.WAITING,
                ApiaryInventory.WAITING + ApiaryInventory.WAITING_SLOTS, false))
                return ItemStack.EMPTY;
        } else
            return ItemStack.EMPTY;
        if (stack.isEmpty())
            slot.setByPlayer(ItemStack.EMPTY);
        else
            slot.setChanged();
        if (stack.getCount() == before.getCount())
            return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return blockEntity == null || Container.stillValidBlockEntity(blockEntity, player);
    }
}
