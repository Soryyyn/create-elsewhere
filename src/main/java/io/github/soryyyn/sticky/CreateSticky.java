package io.github.soryyyn.sticky;

import com.zurrtum.create.api.stress.BlockStressValues;
import io.github.soryyyn.sticky.grease.GreaseArmPoint;
import io.github.soryyyn.sticky.honey.StickyFluids;
import io.github.soryyyn.sticky.honey.BulkWaxing;
import io.github.soryyyn.sticky.flight.DroneFlights;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import io.github.soryyyn.sticky.registry.StickyBlocks;
import io.github.soryyyn.sticky.registry.StickyCreativeTab;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import io.github.soryyyn.sticky.registry.StickyEntityTypes;
import io.github.soryyyn.sticky.registry.StickyItems;
import io.github.soryyyn.sticky.registry.StickyMenuTypes;
import io.github.soryyyn.sticky.registry.StickyDisplaySources;
import io.github.soryyyn.sticky.registry.StickyParticleTypes;
import io.github.soryyyn.sticky.flight.FlightPath;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityDataRegistry;
import io.github.soryyyn.sticky.registry.StickyTransfers;
import io.github.soryyyn.sticky.buzzer.BuzzerNetwork;
import io.github.soryyyn.sticky.ticker.StickyPackets;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CreateSticky implements ModInitializer {
    public static final String ID = "create_sticky";
    public static final Logger LOGGER = LoggerFactory.getLogger("Create: Sticky Situation");

    public static Identifier asResource(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }

    @Override
    public void onInitialize() {
        // before any drone is synced: its flight path travels with it
        FabricEntityDataRegistry.register(asResource("flight_path"), FlightPath.SERIALIZER);
        StickyDataComponents.register();
        StickyFluids.register();
        StickyBlocks.register();
        StickyBlockEntityTypes.register();
        StickyItems.register();
        StickyMenuTypes.register();
        StickyEntityTypes.register();
        StickyCreativeTab.register();
        StickyTransfers.register();
        StickyDisplaySources.register();
        StickyParticleTypes.register();
        BulkWaxing.register();
        GreaseArmPoint.register();
        BlockStressValues.IMPACTS.register(StickyBlocks.CYLINDER_PLAYER, () -> 1.0);
        BlockStressValues.IMPACTS.register(StickyBlocks.CLONING_CHAMBER, () -> 2.0);
        BlockStressValues.IMPACTS.register(StickyBlocks.SQUEEZER, () -> io.github.soryyyn.sticky.StickyConfig.SQUEEZER_IMPACT);
        // for the item's tooltip: what one engine gives at most, at 1 RPM (it works out its own at runtime)
        BlockStressValues.CAPACITIES.register(StickyBlocks.OOZE_ENGINE,
            () -> io.github.soryyyn.sticky.StickyConfig.OOZE_ENGINE_MAX_SU / io.github.soryyyn.sticky.slimeline.OozeEngineBlockEntity.MAX_SPEED);
        io.github.soryyyn.sticky.ooze.Cloning.register();
        io.github.soryyyn.sticky.slimeline.SlimeNetworks.register();
        DroneFlights.register();
        StickyPackets.register();
        BuzzerNetwork.register();
    }
}
