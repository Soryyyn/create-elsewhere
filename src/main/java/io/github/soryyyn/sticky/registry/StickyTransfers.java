package io.github.soryyyn.sticky.registry;

import com.zurrtum.create.infrastructure.transfer.FluidInventoryStorage;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Direction;

/**
 * Exposes the Apiary's slots (packages in, arrived items out) and honey, and the Detonation Chamber's slots (TNT and
 * batches in, what blasts made out), to Fabric Transfer users (Create Fly itself
 * finds them through the hive block's inventory providers), and the Ooze Well's tank at its flanges to everyone.
 */
public final class StickyTransfers {
    private StickyTransfers() {
    }

    public static void register() {
        if (!FabricLoader.getInstance().isModLoaded("fabric-transfer-api-v1"))
            return;
        ItemStorage.SIDED.registerForBlockEntity((hive, side) ->
            ContainerStorage.of(hive.inventory, side == null ? Direction.UP : side), StickyBlockEntityTypes.APIARY);
        FluidStorage.SIDED.registerForBlockEntity((hive, side) -> FluidInventoryStorage.of(hive.honey(), side),
            StickyBlockEntityTypes.APIARY);
        ItemStorage.SIDED.registerForBlockEntity((chamber, side) ->
            ContainerStorage.of(chamber.inventory, side == null ? Direction.UP : side),
            StickyBlockEntityTypes.DETONATION_CHAMBER);
        // the Ooze Well only at its flanges: Create finds it here too, the block not being an inventory provider
        FluidStorage.SIDED.registerForBlockEntity((well, side) -> side != null
                && io.github.soryyyn.sticky.ooze.OozeWellBlock.isOutlet(well.getBlockState(), side)
                ? FluidInventoryStorage.of(well.tank, side) : null, StickyBlockEntityTypes.OOZE_WELL);
    }
}
