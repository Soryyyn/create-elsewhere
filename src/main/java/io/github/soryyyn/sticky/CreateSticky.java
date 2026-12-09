package io.github.soryyyn.sticky;

import com.zurrtum.create.api.stress.BlockStressValues;
import io.github.soryyyn.sticky.registry.StickyParticles;
import io.github.soryyyn.sticky.grease.GreaseArmPoint;
import io.github.soryyyn.sticky.honey.StickyFluids;
import io.github.soryyyn.sticky.honey.BulkWaxing;
import io.github.soryyyn.sticky.bee.BeeInteractions;
import io.github.soryyyn.sticky.flight.BeeFlights;
import io.github.soryyyn.sticky.registry.StickyAttachments;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import io.github.soryyyn.sticky.registry.StickyBlocks;
import io.github.soryyyn.sticky.registry.StickyCreativeTab;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import io.github.soryyyn.sticky.registry.StickyEntityTypes;
import io.github.soryyyn.sticky.registry.StickyItems;
import io.github.soryyyn.sticky.registry.StickyTransfers;
import io.github.soryyyn.sticky.link.HiveLinkNetwork;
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
        StickyDataComponents.register();
        StickyFluids.register();
        StickyAttachments.register();
        StickyBlocks.register();
        StickyBlockEntityTypes.register();
        StickyItems.register();
        StickyParticles.register();
        StickyEntityTypes.register();
        StickyCreativeTab.register();
        StickyTransfers.register();
        BeeInteractions.register();
        io.github.soryyyn.sticky.bee.BeeBiomes.register();
        BulkWaxing.register();
        GreaseArmPoint.register();
        // like an encased fan
        BlockStressValues.IMPACTS.register(StickyBlocks.POLLEN_DUSTER, () -> 2.0);
        BlockStressValues.IMPACTS.register(StickyBlocks.CYLINDER_PLAYER, () -> 1.0);
        BeeFlights.register();
        StickyPackets.register();
        HiveLinkNetwork.register();
    }
}
