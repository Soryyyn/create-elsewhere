package io.github.soryyyn.elsewhere.registry;

import com.zurrtum.create.infrastructure.transfer.FluidInventoryStorage;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonBlockEntity;
import io.github.soryyyn.elsewhere.siphon.SiphonTank;
import io.github.soryyyn.elsewhere.unmaker.UnmakerBlock;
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
 * Exposes the Cloning Chamber's, the Abyssal Pulley's and the Unmaker's Gloam, a Gloam Gullet's slots and a Gloam
 * Siphon's liquid to Fabric Transfer users (Create Fly itself finds the slots through the blocks' inventory providers).
 */
public final class ElsewhereTransfers {
    private ElsewhereTransfers() {
    }

    public static void register() {
        if (!FabricLoader.getInstance().isModLoaded("fabric-transfer-api-v1"))
            return;
        // Gloam goes in from the top only, so a pipe pours it in (and pipes join it only there)
        FluidStorage.SIDED.registerForBlockEntity((chamber, side) -> side == null || side == Direction.UP
            ? FluidInventoryStorage.of(chamber.tank(), side) : null, ElsewhereBlockEntityTypes.CLONING_CHAMBER);
        // the Abyssal Pulley's Gloam comes out of its pipe side only
        FluidStorage.SIDED.registerForBlockEntity((pulley, side) -> side == null
                || io.github.soryyyn.elsewhere.abyssal.AbyssalPulleyBlock.hasPipeTowards(pulley.getBlockState(), side)
            ? FluidInventoryStorage.of(pulley.tank(), side) : null, ElsewhereBlockEntityTypes.ABYSSAL_PULLEY);
        FluidStorage.SIDED.registerForBlockEntity((unmaker, side) -> side == null
                || UnmakerBlock.hasPipeTowards(unmaker.getBlockState(), side)
            ? FluidInventoryStorage.of(unmaker.tank(), side) : null, ElsewhereBlockEntityTypes.UNMAKER);
        ItemStorage.SIDED.registerForBlockEntity((unmaker, side) -> side == Direction.UP
            ? ContainerStorage.of(unmaker.leaving(), side)
            : ContainerStorage.of(unmaker.input(), side == null ? Direction.DOWN : side), ElsewhereBlockEntityTypes.UNMAKER);
        ItemStorage.SIDED.registerForBlockEntity((gullet, side) ->
            ContainerStorage.of(gullet.inventory(side), side == null ? Direction.UP : side), ElsewhereBlockEntityTypes.GLOAM_GULLET);
        ItemStorage.SIDED.registerForBlockEntity((edge, side) ->
            ContainerStorage.of(edge.inventory(side), side == null ? Direction.UP : side),
            ElsewhereBlockEntityTypes.GLOAM_GULLET_EDGE);
        FluidStorage.SIDED.registerForBlockEntity(ElsewhereTransfers::mouth, ElsewhereBlockEntityTypes.GLOAM_SIPHON);
    }

    /**
     * The mouth of a Gloam Siphon. Create's pipes let the liquid of any storage that supports extraction flow, without
     * asking whether it comes out.
     */
    private static @Nullable Storage<FluidVariant> mouth(GloamSiphonBlockEntity siphon, @Nullable Direction side) {
        SiphonTank tank = siphon.tank(side);
        return tank == null ? null
            : FilteringStorage.of(FluidInventoryStorage.of(tank, side), !siphon.isReceiver(), siphon.receives());
    }
}
