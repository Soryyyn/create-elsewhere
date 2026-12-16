package io.github.soryyyn.elsewhere.tether;

import com.zurrtum.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import io.github.soryyyn.elsewhere.gullet.GulletChannel;
import io.github.soryyyn.elsewhere.gullet.LinkMenu;
import io.github.soryyyn.elsewhere.registry.ElsewhereMenuTypes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** A Gloam Tether's links page: the two items of each link. It closes once the Tether leaves the player's hand. */
public class TetherLinksMenu extends LinkMenu {
    private static final int LINKS_X = 12, LINKS_Y = 37, LINK_STEP = 19, COLUMN = 59, ROW = 25, COLUMNS = 3;
    public static final int INVENTORY_Y = 99;

    private final @Nullable ItemStack tether;

    /** On the client. */
    public TetherLinksMenu(int id, Inventory playerInventory) {
        this(id, playerInventory, null);
    }

    /** On the server. */
    TetherLinksMenu(int id, Inventory playerInventory, @Nullable ItemStack tether) {
        super(ElsewhereMenuTypes.TETHER_LINKS, id, 2 * GloamTetherItem.MAX_LINKS);
        this.tether = tether;
        for (int i = 0; i < 2 * GloamTetherItem.MAX_LINKS; i++)
            addLinkSlot(i, LINKS_X + COLUMN * (i / 2 % COLUMNS) + LINK_STEP * (i % 2), LINKS_Y + ROW * (i / 2 / COLUMNS));
        addStandardInventorySlots(playerInventory, 9, INVENTORY_Y);
        if (tether == null)
            return;
        List<GulletChannel> page = GloamTetherItem.page(tether);
        for (int i = 0; i < Math.min(page.size(), GloamTetherItem.MAX_LINKS); i++) {
            links.setItem(2 * i, page.get(i).first().getStack());
            links.setItem(2 * i + 1, page.get(i).last().getStack());
        }
    }

    @Override
    protected void linkChanged(int index, ItemStack item) {
        if (tether == null)
            return;
        List<GulletChannel> page = new ArrayList<>();
        for (int i = 0; i < GloamTetherItem.MAX_LINKS; i++)
            page.add(new GulletChannel(Frequency.of(links.getItem(2 * i)), Frequency.of(links.getItem(2 * i + 1))));
        GloamTetherItem.setPage(tether, page);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return tether == null || GloamTetherItem.held(player) == tether;
    }
}
