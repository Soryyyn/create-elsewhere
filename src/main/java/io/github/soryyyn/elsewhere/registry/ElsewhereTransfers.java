package io.github.soryyyn.elsewhere.registry;

import com.zurrtum.create.infrastructure.transfer.FluidInventoryStorage;
import io.github.soryyyn.elsewhere.droneport.DroneportBlockEntity;
import io.github.soryyyn.elsewhere.siphon.SiphonTank;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;

/**
 * Exposes the Droneport's slots (packages in, arrived items out) and Gloam, the Cloning Chamber's Gloam and Gel Cube
 * slots, the Abyssal Pulley's Gloam, a Gloam Gullet's slots and a Gloam Siphon's liquid to Fabric Transfer users (Create
 * Fly itself finds the slots through the blocks' inventory providers).
 */
public final class ElsewhereTransfers {
    private ElsewhereTransfers() {
    }

    public static void register() {
        if (!FabricLoader.getInstance().isModLoaded("fabric-transfer-api-v1"))
            return;
        ItemStorage.SIDED.registerForBlockEntity((port, side) ->
            ContainerStorage.of(port.inventory, side == null ? Direction.UP : side), ElsewhereBlockEntityTypes.DRONEPORT);
        FluidStorage.SIDED.registerForBlockEntity((port, side) -> FluidInventoryStorage.of(port.gloam(), side),
            ElsewhereBlockEntityTypes.DRONEPORT);
        // a Gloam Gel Cube goes in from the top, the copper sheets of emptied ones come out of any side
        ItemStorage.SIDED.registerForBlockEntity((chamber, side) ->
            ContainerStorage.of(chamber.cubes(), side == null ? Direction.UP : side), ElsewhereBlockEntityTypes.CLONING_CHAMBER);
        // Gloam goes in from the top only, so a pipe pours it in (and pipes join it only there)
        FluidStorage.SIDED.registerForBlockEntity((chamber, side) -> side == null || side == Direction.UP
            ? FluidInventoryStorage.of(chamber.tank(), side) : null, ElsewhereBlockEntityTypes.CLONING_CHAMBER);
        // the Abyssal Pulley's Gloam comes out of its pipe side only
        FluidStorage.SIDED.registerForBlockEntity((pulley, side) -> side == null
                || io.github.soryyyn.elsewhere.abyssal.AbyssalPulleyBlock.hasPipeTowards(pulley.getBlockState(), side)
            ? FluidInventoryStorage.of(pulley.tank(), side) : null, ElsewhereBlockEntityTypes.ABYSSAL_PULLEY);
        ItemStorage.SIDED.registerForBlockEntity((gullet, side) ->
            ContainerStorage.of(gullet.inventory(side), side == null ? Direction.UP : side), ElsewhereBlockEntityTypes.GLOAM_GULLET);
        ItemStorage.SIDED.registerForBlockEntity((edge, side) ->
            ContainerStorage.of(edge.inventory(side), side == null ? Direction.UP : side),
            ElsewhereBlockEntityTypes.GLOAM_GULLET_EDGE);
        FluidStorage.SIDED.registerForBlockEntity((siphon, side) -> end(siphon.tank(side), side, false, siphon.receives()),
            ElsewhereBlockEntityTypes.GLOAM_SIPHON);
        FluidStorage.SIDED.registerForBlockEntity((entry, side) -> end(entry.tank(side), side, true, false),
            ElsewhereBlockEntityTypes.GLOAM_SIPHON_ENTRY);
    }

    /**
     * An end of a Gloam Siphon. Create's pipes let the liquid of any storage that supports extraction flow, without asking
     * whether it comes out.
     */
    private static @Nullable Storage<FluidVariant> end(@Nullable SiphonTank tank, @Nullable Direction side, boolean in,
        boolean out) {
        return tank == null ? null : FilteringStorage.of(FluidInventoryStorage.of(tank, side), in, out);
    }
}
