package io.github.soryyyn.sticky.registry;

import com.zurrtum.create.infrastructure.transfer.FluidInventoryStorage;
import io.github.soryyyn.sticky.hive.MechanicalHiveBlockEntity;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Direction;

/**
 * Exposes every hive part's packages and honey (both the controller's) to Fabric Transfer users. Create Fly itself
 * finds them through the hive block's inventory providers.
 */
public final class StickyTransfers {
    private StickyTransfers() {
    }

    public static void register() {
        if (!FabricLoader.getInstance().isModLoaded("fabric-transfer-api-v1"))
            return;
        ItemStorage.SIDED.registerForBlockEntity((hive, side) -> {
            MechanicalHiveBlockEntity controller = hive.getControllerBE();
            return controller == null ? null
                : ContainerStorage.of(controller.inventory, side == null ? Direction.UP : side);
        }, StickyBlockEntityTypes.MECHANICAL_HIVE);
        FluidStorage.SIDED.registerForBlockEntity((hive, side) -> {
            MechanicalHiveBlockEntity controller = hive.getControllerBE();
            return controller == null ? null : FluidInventoryStorage.of(controller.honey(), side);
        }, StickyBlockEntityTypes.MECHANICAL_HIVE);
    }
}
