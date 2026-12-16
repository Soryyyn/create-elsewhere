package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.zurrtum.create.catnip.data.IntAttached;
import com.zurrtum.create.client.content.logistics.AddressEditBoxHelper;
import com.zurrtum.create.client.content.trains.schedule.DestinationSuggestions;
import io.github.soryyyn.elsewhere.client.ticker.PlayerSuggestions;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Create's address fields suggest players too. */
@Mixin(AddressEditBoxHelper.class)
public class AddressEditBoxHelperMixin {
    @WrapOperation(method = "createSuggestions", at = @At(value = "NEW",
        target = "com/zurrtum/create/client/content/trains/schedule/DestinationSuggestions"))
    private static DestinationSuggestions elsewhere$suggestPlayers(Minecraft minecraft, Screen screen, EditBox field,
        Font font, List<IntAttached<String>> options, boolean anchorToBottom, int yOffset,
        Operation<DestinationSuggestions> original) {
        return new PlayerSuggestions(minecraft, screen, field, font, options, anchorToBottom, yOffset);
    }
}
