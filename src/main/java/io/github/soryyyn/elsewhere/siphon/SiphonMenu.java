package io.github.soryyyn.elsewhere.siphon;

import io.github.soryyyn.elsewhere.gullet.GulletSplit;
import io.github.soryyyn.elsewhere.gullet.LinkMenu;
import io.github.soryyyn.elsewhere.registry.ElsewhereMenuTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** A Gloam Siphon's screen: the two items it is linked by and its filter, with the player's inventory below. */
public class SiphonMenu extends LinkMenu {
    public static final int LEFT = 9, LINK_X = 11, LINK_STEP = 19, LINK_Y = 35, FILTER_X = 56, INVENTORY_Y = 68;
    private static final int LINKS = 2;
    /** The slot of the filter, which is only shown like those of the link. */
    public static final int FILTER = LINKS;

    public final BlockPos pos;
    private final @Nullable GloamSiphonBlockEntity siphon;

    /** On the client, opened by the server: the rest is read from the block entity. */
    public SiphonMenu(int id, Inventory playerInventory, BlockPos pos) {
        this(id, playerInventory, pos, null);
    }

    /** On the server. */
    public SiphonMenu(int id, Inventory playerInventory, GloamSiphonBlockEntity siphon) {
        this(id, playerInventory, siphon.getBlockPos(), siphon);
    }

    private SiphonMenu(int id, Inventory playerInventory, BlockPos pos, @Nullable GloamSiphonBlockEntity siphon) {
        super(ElsewhereMenuTypes.GLOAM_SIPHON, id, LINKS + 1);
        this.pos = pos;
        this.siphon = siphon;
        for (int i = 0; i < LINKS; i++)
            addLinkSlot(i, LINK_X + LINK_STEP * i, LINK_Y);
        addLinkSlot(FILTER, FILTER_X, LINK_Y);
        addStandardInventorySlots(playerInventory, LEFT, INVENTORY_Y);
        readLink();
    }

    private void readLink() {
        if (siphon == null)
            return;
        links.setItem(0, siphon.channel().first().getStack());
        links.setItem(1, siphon.channel().last().getStack());
        links.setItem(FILTER, siphon.filter());
    }

    @Override
    public void broadcastChanges() {
        readLink();
        super.broadcastChanges();
    }

    @Override
    protected void linkChanged(int index, ItemStack item) {
        if (siphon == null)
            return;
        if (index == FILTER)
            siphon.setFilter(item);
        else
            siphon.frequency().setFrequency(index == 0, item);
    }

    /** @param button which {@link GulletSplit} */
    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (siphon == null || button < 0 || button >= GulletSplit.values().length)
            return false;
        siphon.setSplit(GulletSplit.values()[button]);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return siphon == null || Container.stillValidBlockEntity(siphon, player);
    }
}
