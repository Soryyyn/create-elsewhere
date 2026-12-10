package io.github.soryyyn.sticky;

import com.zurrtum.create.api.stress.BlockStressValues;
import io.github.soryyyn.sticky.harvest.CombHiveArmPoint;
import io.github.soryyyn.sticky.grease.GreaseArmPoint;
import io.github.soryyyn.sticky.honey.StickyFluids;
import io.github.soryyyn.sticky.honey.BulkWaxing;
import io.github.soryyyn.sticky.flight.BeeFlights;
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
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PoiHelper;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityDataRegistry;
import io.github.soryyyn.sticky.registry.StickyTransfers;
import io.github.soryyyn.sticky.buzzer.BuzzerNetwork;
import io.github.soryyyn.sticky.ticker.StickyPackets;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CreateSticky implements ModInitializer {
    public static final String ID = "create_sticky";
    public static final Logger LOGGER = LoggerFactory.getLogger("Create: Sticky Situation");

    public static Identifier asResource(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }

    @Override
    @SuppressWarnings("removal") // PoiHelper: Fabric's only way to add a point of interest type yet
    public void onInitialize() {
        // before any bee is synced: its flight path travels with it
        FabricEntityDataRegistry.register(asResource("flight_path"), FlightPath.SERIALIZER);
        StickyDataComponents.register();
        StickyFluids.register();
        StickyBlocks.register();
        StickyBlockEntityTypes.register();
        StickyItems.register();
        io.github.soryyyn.sticky.registry.StickyRecipes.register();
        StickyMenuTypes.register();
        StickyEntityTypes.register();
        StickyCreativeTab.register();
        StickyTransfers.register();
        StickyDisplaySources.register();
        StickyParticleTypes.register();
        BulkWaxing.register();
        GreaseArmPoint.register();
        // the Comb Hive is a beehive to bees: the vanilla block entity, a bee home
        BlockEntityTypes.BEEHIVE.addValidBlock(StickyBlocks.COMB_HIVE);
        PoiHelper.register(asResource("comb_hive"), 0, 1, StickyBlocks.COMB_HIVE);
        CombHiveArmPoint.register();
        BlockStressValues.IMPACTS.register(StickyBlocks.CYLINDER_PLAYER, () -> 1.0);
        BlockStressValues.IMPACTS.register(StickyBlocks.OOZE_WELL, () -> 8.0);
        BlockStressValues.IMPACTS.register(StickyBlocks.DETONATION_HOOD, () -> 4.0);
        // a Bendy Shaft rubs in its goo
        BlockStressValues.IMPACTS.register(StickyBlocks.BENDY_COUPLING, () -> 0.5);
        // a boiler reads a Magma Burner's heat as it reads a blaze burner's
        com.zurrtum.create.api.boiler.BoilerHeater.REGISTRY.register(StickyBlocks.MAGMA_BURNER,
            com.zurrtum.create.api.boiler.BoilerHeater.BLAZE_BURNER);
        // and a Heat Pipe's: its network's heat
        com.zurrtum.create.api.boiler.BoilerHeater.REGISTRY.register(StickyBlocks.HEAT_PIPE,
            com.zurrtum.create.api.boiler.BoilerHeater.BLAZE_BURNER);
        io.github.soryyyn.sticky.heat.HeatNetworks.register();
        BeeFlights.register();
        StickyPackets.register();
        BuzzerNetwork.register();
    }
}
