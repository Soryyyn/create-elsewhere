package io.github.soryyyn.elsewhere;

import com.zurrtum.create.api.stress.BlockStressValues;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.flight.DroneFlights;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.registry.ElsewhereCreativeTab;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereMenuTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereDisplaySources;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import io.github.soryyyn.elsewhere.flight.FlightPath;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityDataRegistry;
import io.github.soryyyn.elsewhere.registry.ElsewhereTransfers;
import io.github.soryyyn.elsewhere.tether.TetherNetwork;
import io.github.soryyyn.elsewhere.tether.TetherDeliveries;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity;
import io.github.soryyyn.elsewhere.ticker.ElsewherePackets;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CreateElsewhere implements ModInitializer {
    public static final String ID = "create_elsewhere";
    public static final Logger LOGGER = LoggerFactory.getLogger("Create: Elsewhere");

    public static Identifier asResource(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }

    @Override
    public void onInitialize() {
        // before any drone is synced: its flight path travels with it
        FabricEntityDataRegistry.register(asResource("flight_path"), FlightPath.SERIALIZER);
        ElsewhereDataComponents.register();
        ElsewhereFluids.register();
        ElsewhereBlocks.register();
        ElsewhereBlockEntityTypes.register();
        ElsewhereItems.register();
        ElsewhereMenuTypes.register();
        ElsewhereEntityTypes.register();
        ElsewhereCreativeTab.register();
        ElsewhereTransfers.register();
        ElsewhereDisplaySources.register();
        ElsewhereParticleTypes.register();
        BlockStressValues.IMPACTS.register(ElsewhereBlocks.CLONING_CHAMBER, () -> 2.0);
        BlockStressValues.IMPACTS.register(ElsewhereBlocks.ABYSSAL_PULLEY, () -> 16.0);
        io.github.soryyyn.elsewhere.gloam.Cloning.register();
        io.github.soryyyn.elsewhere.gel.GelCubes.register();
        DroneFlights.register();
        ElsewherePackets.register();
        GloamGulletBlockEntity.register();
        TetherDeliveries.register();
        TetherNetwork.register();
    }
}
