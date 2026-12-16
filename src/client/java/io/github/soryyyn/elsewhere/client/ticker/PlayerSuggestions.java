package io.github.soryyyn.elsewhere.client.ticker;

import com.zurrtum.create.catnip.data.IntAttached;
import com.zurrtum.create.client.content.trains.schedule.DestinationSuggestions;
import io.github.soryyyn.elsewhere.tether.PlayerAddress;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;

/**
 * What Create's address fields suggest, the addresses on clipboards, and after an {@code @} the players who are online,
 * this one first.
 */
public class PlayerSuggestions extends DestinationSuggestions {
    private final Minecraft minecraft;
    private final EditBox field;
    private final List<IntAttached<String>> options;
    private final List<IntAttached<String>> players = new ArrayList<>();

    public PlayerSuggestions(Minecraft minecraft, Screen screen, EditBox field, Font font,
        List<IntAttached<String>> options, boolean anchorToBottom, int yOffset) {
        super(minecraft, screen, field, font, options, anchorToBottom, yOffset);
        this.minecraft = minecraft;
        this.field = field;
        this.options = options;
    }

    @Override
    public void updateCommandInfo() {
        options.removeAll(players);
        players.clear();
        if (field.getValue().startsWith(PlayerAddress.PREFIX) && minecraft.getConnection() != null)
            addPlayers();
        super.updateCommandInfo();
    }

    private void addPlayers() {
        String self = minecraft.getUser().getName();
        minecraft.getConnection().getListedOnlinePlayers().stream().map(PlayerInfo::getProfile)
            .map(profile -> profile.name()).sorted(String.CASE_INSENSITIVE_ORDER)
            .map(name -> IntAttached.with(name.equals(self) ? -1 : 1, PlayerAddress.of(name)))
            .filter(player -> options.stream().noneMatch(option -> option.getValue().equals(player.getValue())))
            .forEach(players::add);
        options.addAll(players);
    }
}
