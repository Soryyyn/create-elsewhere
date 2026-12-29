package io.github.soryyyn.elsewhere.client.mixin;

import com.zurrtum.create.catnip.data.IntAttached;
import com.zurrtum.create.client.Create;
import com.zurrtum.create.client.content.trains.schedule.DestinationSuggestions;
import com.zurrtum.create.client.content.trains.schedule.IScheduleInput;
import com.zurrtum.create.client.content.trains.schedule.ScheduleScreen;
import com.zurrtum.create.client.foundation.gui.ModularGuiLine;
import com.zurrtum.create.client.foundation.gui.menu.AbstractSimiContainerScreen;
import com.zurrtum.create.client.foundation.gui.widget.Label;
import com.zurrtum.create.content.trains.graph.EdgePointType;
import com.zurrtum.create.content.trains.schedule.ScheduleDataEntry;
import com.zurrtum.create.content.trains.schedule.ScheduleMenu;
import com.zurrtum.create.content.trains.station.GlobalStation;
import io.github.soryyyn.elsewhere.client.depths.pressure.station.UnstableStationClient;
import io.github.soryyyn.elsewhere.depths.pressure.station.TeleportInstruction;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The entry "Teleport to Unstable Station" suggests names as Create's "Travel to Station" does, but only those of Unstable Stations. */
@Mixin(ScheduleScreen.class)
public abstract class ScheduleScreenTeleportMixin extends AbstractSimiContainerScreen<ScheduleMenu> {
    /** Where the entry's words start: its name is as wide as the box, so it has no room for Create's margin. */
    @Unique
    private static final int NEAR_THE_EDGE = 55, CREATES = 59;

    @Shadow
    private @Nullable DestinationSuggestions destinationSuggestions;
    @Shadow
    private ModularGuiLine editorSubWidgets;
    @Shadow
    private Label scrollInputLabel;

    private ScheduleScreenTeleportMixin(ScheduleMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 0, 0);
    }

    @Shadow
    private void onDestinationEdited(String text) {
    }

    @Inject(method = "updateEditorSubwidgets", at = @At("RETURN"))
    private <T extends ScheduleDataEntry> void create_elsewhere$suggest(IScheduleInput<T> field, T input, CallbackInfo ci) {
        scrollInputLabel.setX(leftPos + (input instanceof TeleportInstruction ? NEAR_THE_EDGE : CREATES));
        if (!(input instanceof TeleportInstruction))
            return;
        editorSubWidgets.forEach(widget -> {
            if (!(widget instanceof EditBox box))
                return;
            destinationSuggestions = new DestinationSuggestions(minecraft, this, box, font, create_elsewhere$names(), false, topPos + 33);
            destinationSuggestions.setAllowSuggestions(true);
            destinationSuggestions.updateCommandInfo();
            box.setResponder(this::onDestinationEdited);
        });
    }

    private List<IntAttached<String>> create_elsewhere$names() {
        Vec3 here = minecraft.player.position();
        Stream<GlobalStation> stations = Create.RAILWAYS.trackNetworks.values().stream().flatMap(graph -> graph.getPoints(EdgePointType.STATION).stream());
        return stations.filter(UnstableStationClient::isUnstable)
            .map(station -> IntAttached.with((int) Vec3.atBottomCenterOf(station.blockEntityPos).distanceTo(here), station.name)).distinct().toList();
    }
}
