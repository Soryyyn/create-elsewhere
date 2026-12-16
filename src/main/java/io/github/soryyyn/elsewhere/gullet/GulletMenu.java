package io.github.soryyyn.elsewhere.gullet;

import com.zurrtum.create.content.logistics.box.PackageItem;
import io.github.soryyyn.elsewhere.registry.ElsewhereMenuTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * A Gloam Gullet's screen: the two items it is linked by, what waits to be sent and what arrived, with the player's
 * inventory below. The two items are only shown: a click sets or clears them, and the player keeps theirs.
 */
public class GulletMenu extends AbstractContainerMenu {
    public static final int LEFT = 9, LINK_X = 11, LINK_STEP = 19, LINK_Y = 45;
    public static final int WAITING_Y = 76, ARRIVED_Y = 107, INVENTORY_Y = 134;
    private static final int LINKS = 2, WAITING = LINKS, ARRIVED = WAITING + GulletInventory.WAITING_SLOTS,
        PLAYER = LINKS + GulletInventory.SIZE;
    /** {@link #clickMenuButton} ids: a {@link GulletDirection}, then a {@link GulletSplit}. */
    public static final int DIRECTION_BUTTONS = 0, SPLIT_BUTTONS = GulletDirection.values().length;

    public final BlockPos pos;
    private final Container link = new SimpleContainer(LINKS);
    private final @Nullable GloamGulletBlockEntity gullet;

    /** On the client, opened by the server: the slots come with the menu, the rest is read from the block entity. */
    public GulletMenu(int id, Inventory playerInventory, BlockPos pos) {
        this(id, playerInventory, pos, new GulletInventory(() ->
            playerInventory.player.level().getBlockEntity(pos) instanceof GloamGulletBlockEntity gullet
                && gullet.direction().sends(), () -> {
        }), null);
    }

    /** On the server. */
    public GulletMenu(int id, Inventory playerInventory, GloamGulletBlockEntity gullet) {
        this(id, playerInventory, gullet.getBlockPos(), gullet.inventory, gullet);
    }

    private GulletMenu(int id, Inventory playerInventory, BlockPos pos, Container packages,
        @Nullable GloamGulletBlockEntity gullet) {
        super(ElsewhereMenuTypes.GLOAM_GULLET, id);
        this.pos = pos;
        this.gullet = gullet;
        for (int i = 0; i < LINKS; i++)
            addSlot(new LinkSlot(i, LINK_X + LINK_STEP * i, LINK_Y));
        for (int i = 0; i < GulletInventory.SIZE; i++) {
            boolean waiting = GulletInventory.isWaiting(i);
            addSlot(new PackageSlot(packages, i, LEFT + 18 * (waiting ? i : i - GulletInventory.ARRIVED),
                waiting ? WAITING_Y : ARRIVED_Y));
        }
        addStandardInventorySlots(playerInventory, LEFT, INVENTORY_Y);
        readLink();
    }

    private void readLink() {
        if (gullet == null)
            return;
        link.setItem(0, gullet.channel().first().getStack());
        link.setItem(1, gullet.channel().last().getStack());
    }

    @Override
    public void broadcastChanges() {
        readLink();
        super.broadcastChanges();
    }

    public static boolean isLink(Slot slot) {
        return slot instanceof LinkSlot;
    }

    private class LinkSlot extends Slot {
        LinkSlot(int slot, int x, int y) {
            super(link, slot, x, y);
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

    private static class PackageSlot extends Slot {
        PackageSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return container.canPlaceItem(getContainerSlot(), stack);
        }
    }

    @Override
    public void clicked(int index, int button, ContainerInput input, Player player) {
        if (index < 0 || index >= LINKS) {
            super.clicked(index, button, input, player);
            return;
        }
        if (input != ContainerInput.PICKUP && input != ContainerInput.QUICK_MOVE && input != ContainerInput.THROW)
            return;
        ItemStack item = input == ContainerInput.PICKUP ? getCarried().copyWithCount(1) : ItemStack.EMPTY;
        link.setItem(index, item);
        if (gullet != null)
            gullet.frequency().setFrequency(index == 0, item);
    }

    @Override
    public boolean canDragTo(Slot slot) {
        return !isLink(slot);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack carried, Slot slot) {
        return !isLink(slot);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (gullet == null || button < 0 || button >= SPLIT_BUTTONS + GulletSplit.values().length)
            return false;
        if (button < SPLIT_BUTTONS)
            gullet.setMode(GulletDirection.values()[button], gullet.split());
        else
            gullet.setMode(gullet.direction(), GulletSplit.values()[button - SPLIT_BUTTONS]);
        return true;
    }

    /** The screen's address field. */
    public void setAddress(String address) {
        if (gullet != null)
            gullet.setAddress(address);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || isLink(slot))
            return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        boolean moved = index < PLAYER ? moveItemStackTo(stack, PLAYER, slots.size(), true)
            : PackageItem.isPackage(stack) && moveItemStackTo(stack, WAITING, ARRIVED, false);
        if (!moved)
            return ItemStack.EMPTY;
        if (stack.isEmpty())
            slot.setByPlayer(ItemStack.EMPTY);
        else
            slot.setChanged();
        slot.onTake(player, stack);
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return gullet == null || Container.stillValidBlockEntity(gullet, player);
    }
}
