package io.github.soryyyn.elsewhere.client.depths.pressure.station;

import com.zurrtum.create.catnip.data.Pair;
import com.zurrtum.create.client.content.trains.schedule.destination.TextScheduleInstructionRender;
import com.zurrtum.create.client.foundation.gui.widget.FilterEditBox;
import com.zurrtum.create.client.foundation.utility.CreateLang;
import io.github.soryyyn.elsewhere.depths.pressure.station.TeleportInstruction;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.StringUtils;

/** How a schedule shows the entry "Teleport to Unstable Station". */
public class TeleportInstructionRender extends TextScheduleInstructionRender<TeleportInstruction> {
    private static final String KEY = "create_elsewhere.schedule.instruction.teleport";

    @Override
    public Pair<ItemStack, Component> getSummary(TeleportInstruction input) {
        return Pair.of(getSecondLineIcon(), Component.literal(input.getLabelText()));
    }

    @Override
    public List<Component> getTitleAs(TeleportInstruction input, String type) {
        MutableComponent name = CreateLang.translateDirect("generic.in_quotes", Component.literal(input.getLabelText()));
        return List.of(Component.translatable(KEY + ".summary").withStyle(ChatFormatting.GOLD), name);
    }

    @Override
    public ItemStack getSecondLineIcon() {
        return new ItemStack(PressureMachines.UNSTABLE_STATION);
    }

    @Override
    public List<Component> getSecondLineTooltip(int slot) {
        return List.of(Component.translatable(KEY + ".edit_box"), Component.translatable(KEY + ".edit_box_1").withStyle(ChatFormatting.GRAY),
            Component.translatable(KEY + ".edit_box_2").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Create allows a station's name no more wildcards either. */
    @Override
    protected void modifyEditBox(FilterEditBox box) {
        box.setFilter(text -> StringUtils.countMatches(text, '*') <= 3);
    }
}
