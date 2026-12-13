package io.github.soryyyn.sticky.registry;

import com.zurrtum.create.infrastructure.transfer.FluidInventoryStorage;
import io.github.soryyyn.sticky.droneport.DroneportBlockEntity;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Direction;

/**
 * Exposes the Droneport's slots (packages in, arrived items out) and wax to Fabric Transfer users (Create Fly itself
 * finds them through the port block's inventory providers), and the ooze tanks of the Cloning Chamber and the Squeezer.
 */
public final class StickyTransfers {
    private StickyTransfers() {
    }

    public static void register() {
        if (!FabricLoader.getInstance().isModLoaded("fabric-transfer-api-v1"))
            return;
        ItemStorage.SIDED.registerForBlockEntity((port, side) ->
            ContainerStorage.of(port.inventory, side == null ? Direction.UP : side), StickyBlockEntityTypes.DRONEPORT);
        FluidStorage.SIDED.registerForBlockEntity((port, side) -> FluidInventoryStorage.of(port.wax(), side),
            StickyBlockEntityTypes.DRONEPORT);
        // ooze goes in from the top only, so a pipe pours it in (and pipes join it only there)
        FluidStorage.SIDED.registerForBlockEntity((chamber, side) -> side == null || side == Direction.UP
            ? FluidInventoryStorage.of(chamber.tank(), side) : null, StickyBlockEntityTypes.CLONING_CHAMBER);
        // a Squeezer takes ooze for the hoses in at its sides (not at its shaft or where it sits)
        FluidStorage.SIDED.registerForBlockEntity((squeezer, side) -> side == null
            || side.getAxis() != squeezer.getBlockState().getValue(io.github.soryyyn.sticky.slimeline.SqueezerBlock.FACING).getAxis()
            ? FluidInventoryStorage.of(squeezer.tank(), side) : null, StickyBlockEntityTypes.SQUEEZER);
    }
}
