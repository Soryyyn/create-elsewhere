package io.github.soryyyn.elsewhere.client.depths.pressure.machine;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CrystallizationChamberBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.Seed;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Goggles on a Crystallization Chamber: its water and pressure, what grows in it, and what it is missing to start. */
public class ChamberGoggles extends TooltipBehaviour<CrystallizationChamberBlockEntity> implements IHaveGoggleInformation {
    public ChamberGoggles(CrystallizationChamberBlockEntity chamber) {
        super(chamber);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        int height = blockEntity.height();
        CondenserGoggles.lang().add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        CondenserGoggles.lang().translate("goggles.crystallization_chamber.water", blockEntity.water().millibuckets(),
            CrystallizationChamberBlockEntity.WATER * height).forGoggles(tooltip, 1);
        CondenserGoggles.lang().translate("goggles.pressure", PressureHolder.shown(blockEntity.atm())).forGoggles(tooltip, 1);
        Seed growing = blockEntity.growing();
        if (growing != null) {
            CondenserGoggles.lang().translate("goggles.crystallization_chamber.growing", growing.shard().map(item -> item.getName(item.getDefaultInstance())).orElse(Component.empty()),
                Math.round(blockEntity.progress() * 100)).forGoggles(tooltip, 1);
            if (!blockEntity.pulls(growing))
                needsAtm(tooltip, growing);
            return true;
        }
        String missing = missing(height);
        Seed seed = Seed.of(blockEntity.hold().getItem(CrystallizationChamberBlockEntity.DUST));
        if (missing != null)
            CondenserGoggles.lang().translate("goggles.crystallization_chamber." + missing, height).style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        else if (seed != null && !blockEntity.pulls(seed))
            needsAtm(tooltip, seed);
        return true;
    }

    private static void needsAtm(List<Component> tooltip, Seed seed) {
        CondenserGoggles.lang().translate("goggles.crystallization_chamber.no_pressure", -seed.atm).style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
    }

    /** What the pillar needs before it starts a cycle, if anything. */
    private @Nullable String missing(int height) {
        ItemStack dust = blockEntity.hold().getItem(CrystallizationChamberBlockEntity.DUST);
        if (blockEntity.water().millibuckets() < CrystallizationChamberBlockEntity.WATER * height)
            return "no_water";
        if (Seed.of(dust) == null || dust.getCount() < height)
            return "no_dust";
        return null;
    }
}
