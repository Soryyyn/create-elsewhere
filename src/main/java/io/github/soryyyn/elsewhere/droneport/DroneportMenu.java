package io.github.soryyyn.elsewhere.droneport;

import com.zurrtum.create.content.logistics.box.PackageItem;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereMenuTypes;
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
 * The Droneport's screen: its drone slots, one slot per module, the packages waiting for a drone and what drones brought in,
 * with the player's inventory below. Wax and drones out flying come along as data slots.
 */
public class DroneportMenu extends AbstractContainerMenu {
    // where the slots sit on the screen (the item's top left corner)
    public static final int DRONES_X = 8, TOP_Y = 20, MODULES_X = 116;
    public static final int WAITING_Y = 66, ARRIVED_Y = 98, INVENTORY_Y = 132;
    private static final int PORT_SLOTS = DroneportInventory.SIZE;

    public final BlockPos pos;
    private final Container port;
    private final ContainerData data;
    private final @Nullable DroneportBlockEntity blockEntity;

    /** On the client, opened by the server. */
    public DroneportMenu(int id, Inventory playerInventory, BlockPos pos) {
        this(id, playerInventory, pos, new DroneportInventory(() -> {
        }), new SimpleContainerData(4), null);
    }

    /** On the server. */
    public DroneportMenu(int id, Inventory playerInventory, DroneportBlockEntity port) {
        this(id, playerInventory, port.getBlockPos(), port.inventory, port.data, port);
    }

    private DroneportMenu(int id, Inventory playerInventory, BlockPos pos, Container port, ContainerData data,
        @Nullable DroneportBlockEntity blockEntity) {
        super(ElsewhereMenuTypes.DRONEPORT, id);
        this.pos = pos;
        this.port = port;
        this.data = data;
        this.blockEntity = blockEntity;
        for (int i = 0; i < DroneportInventory.DRONE_SLOTS; i++)
            addSlot(new DroneSlot(port, DroneportInventory.DRONES + i, DRONES_X + 18 * i, TOP_Y));
        for (PortModule module : PortModule.values())
            addSlot(new OneSlot(port, DroneportInventory.slotOf(module), MODULES_X + 18 * module.ordinal(), TOP_Y));
        for (int i = 0; i < DroneportInventory.WAITING_SLOTS; i++)
            addSlot(new Slot(port, DroneportInventory.WAITING + i, 8 + 18 * i, WAITING_Y));
        for (int i = 0; i < DroneportInventory.ARRIVED_SLOTS; i++)
            addSlot(new Slot(port, DroneportInventory.ARRIVED + i, 8 + 18 * i, ARRIVED_Y));
        addStandardInventorySlots(playerInventory, 8, INVENTORY_Y);
        addDataSlots(data);
    }

    public int waxMb() {
        return data.get(0);
    }

    public int capacityMb() {
        return data.get(1);
    }

    public int dronesOut() {
        return data.get(2);
    }

    /** Whether a block sits on the port's hatch. */
    public boolean hatchBlocked() {
        return data.get(3) != 0;
    }

    /** A Wax Drone: fits while the port has fewer than four drones, home and out together. */
    private class DroneSlot extends Slot {
        DroneSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (!stack.is(ElsewhereItems.WAX_DRONE))
                return false;
            int home = 0;
            for (int i = 0; i < DroneportInventory.DRONE_SLOTS; i++)
                if (!port.getItem(DroneportInventory.DRONES + i).isEmpty())
                    home++;
            return home + dronesOut() < DroneportInventory.DRONE_SLOTS;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    /** A module slot: takes its own module, one. */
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
        if (index < PORT_SLOTS) {
            if (!moveItemStackTo(stack, PORT_SLOTS, slots.size(), true))
                return ItemStack.EMPTY;
        } else if (stack.is(ElsewhereItems.WAX_DRONE)) {
            if (!moveItemStackTo(stack, DroneportInventory.DRONES, DroneportInventory.DRONES + DroneportInventory.DRONE_SLOTS, false))
                return ItemStack.EMPTY;
        } else if (PortModule.of(stack) != null) {
            int target = DroneportInventory.slotOf(PortModule.of(stack));
            if (!moveItemStackTo(stack, target, target + 1, false))
                return ItemStack.EMPTY;
        } else if (PackageItem.isPackage(stack)) {
            if (!moveItemStackTo(stack, DroneportInventory.WAITING,
                DroneportInventory.WAITING + DroneportInventory.WAITING_SLOTS, false))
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
