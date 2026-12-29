package io.github.soryyyn.elsewhere.client.depths.pressure.station;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import com.zurrtum.create.content.trains.station.GlobalStation;
import io.github.soryyyn.elsewhere.client.depths.pressure.VacuumGoggles;
import io.github.soryyyn.elsewhere.depths.pressure.station.UnstableStationBlockEntity;
import java.util.List;
import net.minecraft.network.chat.Component;

/** Goggles on an Unstable Station: its name, its vacuum and matter, and what the train that stands there waits for. */
public class UnstableStationGoggles extends TooltipBehaviour<UnstableStationBlockEntity> implements IHaveGoggleInformation {
    public UnstableStationGoggles(UnstableStationBlockEntity station) {
        super(station);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GlobalStation station = blockEntity.getStation();
        VacuumGoggles.lang().add(station == null ? blockEntity.getBlockState().getBlock().getName() : Component.literal(station.name)).text(":").forGoggles(tooltip);
        VacuumGoggles.stored(tooltip, blockEntity);
        int pieces = blockEntity.matter().pieces();
        if (pieces > 0)
            VacuumGoggles.lang().translate("goggles.unstable_station.matter", pieces).forGoggles(tooltip, 1);
        VacuumGoggles.needs(tooltip, blockEntity, blockEntity.wrong());
        switch (blockEntity.waits()) {
            case VACUUM -> {
                if (blockEntity.strength() != 0)
                    VacuumGoggles.missing(tooltip, "goggles.unstable_station.vacuum");
            }
            case MATTER -> VacuumGoggles.missing(tooltip, "goggles.unstable_station.no_matter", blockEntity.wagons());
            case NAME -> VacuumGoggles.missing(tooltip, "goggles.unstable_station.name");
            case ROOM -> VacuumGoggles.missing(tooltip, "goggles.unstable_station.room");
            case NONE -> {
            }
        }
        return true;
    }
}
