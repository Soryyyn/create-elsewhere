package io.github.soryyyn.elsewhere.registry;

import com.zurrtum.create.infrastructure.transfer.FluidInventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Direction;

/**
 * Exposes the Cloning Chamber's Unstable Matter, a Condenser's and a Crystallization Chamber's slots and liquid, a Voidport's and an
 * Unstable Station's slots, to Fabric Transfer users (Create Fly itself finds the slots through the blocks' inventory providers).
 */
public final class ElsewhereTransfers {
    private ElsewhereTransfers() {
    }

    public static void register() {
        if (!FabricLoader.getInstance().isModLoaded("fabric-transfer-api-v1"))
            return;
        // Unstable Matter goes in from the top only, so a pipe pours it in (and pipes join it only there)
        FluidStorage.SIDED.registerForBlockEntity((chamber, side) -> side == null || side == Direction.UP
            ? FluidInventoryStorage.of(chamber.tank(), side) : null, ElsewhereBlockEntityTypes.CLONING_CHAMBER);
        ItemStorage.SIDED.registerForBlockEntity((condenser, side) ->
            ContainerStorage.of(condenser.pot(), side == null ? Direction.UP : side), PressureMachines.CONDENSER_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((chamber, side) ->
            ContainerStorage.of(chamber.hold(), side == null ? Direction.UP : side), PressureMachines.CRYSTALLIZATION_CHAMBER_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((voidport, side) ->
            ContainerStorage.of(voidport.matter(), side == null ? Direction.UP : side), PressureMachines.VOIDPORT_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((station, side) ->
            ContainerStorage.of(station.stock(), side == null ? Direction.UP : side), PressureMachines.UNSTABLE_STATION_ENTITY);
        FluidStorage.SIDED.registerForBlockEntity((condenser, side) -> condenser.tank(side) == null ? null
            : FluidInventoryStorage.of(condenser.tank(), side), PressureMachines.CONDENSER_ENTITY);
        FluidStorage.SIDED.registerForBlockEntity((chamber, side) -> FluidInventoryStorage.of(chamber.water(), side),
            PressureMachines.CRYSTALLIZATION_CHAMBER_ENTITY);
    }
}
