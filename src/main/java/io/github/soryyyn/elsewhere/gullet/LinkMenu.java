package io.github.soryyyn.elsewhere.gullet;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A menu whose first slots hold the two items of one or more links. They are only shown: a click sets or clears one, and
 * the player keeps theirs.
 */
public abstract class LinkMenu extends AbstractContainerMenu {
    protected final Container links;

    protected LinkMenu(MenuType<?> type, int id, int size) {
        super(type, id);
        links = new SimpleContainer(size);
    }

    protected void addLinkSlot(int index, int x, int y) {
        addSlot(new LinkSlot(links, index, x, y));
    }

    /** The player set or cleared the item in a slot. */
    protected abstract void linkChanged(int index, ItemStack item);

    public static boolean isLink(Slot slot) {
        return slot instanceof LinkSlot;
    }

    private static class LinkSlot extends Slot {
        LinkSlot(Container links, int slot, int x, int y) {
            super(links, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }

    @Override
    public void clicked(int index, int button, ContainerInput input, Player player) {
        if (index < 0 || !isLink(slots.get(index))) {
            super.clicked(index, button, input, player);
            return;
        }
        if (input != ContainerInput.PICKUP && input != ContainerInput.QUICK_MOVE && input != ContainerInput.THROW)
            return;
        ItemStack item = input == ContainerInput.PICKUP ? getCarried().copyWithCount(1) : ItemStack.EMPTY;
        links.setItem(index, item);
        linkChanged(index, item);
    }

    @Override
    public boolean canDragTo(Slot slot) {
        return !isLink(slot);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack carried, Slot slot) {
        return !isLink(slot);
    }
}
