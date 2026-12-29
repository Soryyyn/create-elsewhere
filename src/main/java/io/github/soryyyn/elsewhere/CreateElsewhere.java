package io.github.soryyyn.elsewhere;

import io.github.soryyyn.elsewhere.depths.Depths;
import io.github.soryyyn.elsewhere.depths.VoidResistance;
import io.github.soryyyn.elsewhere.depths.pressure.AbyssalGlue;
import io.github.soryyyn.elsewhere.depths.pressure.station.Passages;
import io.github.soryyyn.elsewhere.depths.pressure.voidport.NameVoidportPayload;
import io.github.soryyyn.elsewhere.depths.weather.Weathers;
import io.github.soryyyn.elsewhere.depths.DepthsParticles;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.registry.ElsewhereCreativeTab;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereDisplaySources;
import io.github.soryyyn.elsewhere.registry.ElsewhereEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereRecipes;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import io.github.soryyyn.elsewhere.registry.ElsewhereTransfers;
import io.github.soryyyn.elsewhere.registry.ElsewhereTriggers;
import io.github.soryyyn.elsewhere.registry.MachineParts;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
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
        ElsewhereDataComponents.register();
        ElsewhereFluids.register();
        DepthsParticles.register();
        ElsewhereBlocks.register();
        DepthsBlocks.register();
        DepthsItems.register();
        MachineParts.register();
        PressureBlocks.register();
        PressureMachines.register();
        ElsewhereDisplaySources.register();
        ElsewhereBlockEntityTypes.register();
        ElsewhereItems.register();
        ElsewhereEntityTypes.register();
        ElsewhereCreativeTab.register();
        ElsewhereTransfers.register();
        ElsewhereParticleTypes.register();
        ElsewhereSounds.register();
        ElsewhereTriggers.register();
        ElsewhereRecipes.register();
        Depths.register();
        VoidResistance.register();
        AbyssalGlue.register();
        NameVoidportPayload.register();
        Passages.register();
        Weathers.register();
        io.github.soryyyn.elsewhere.unstablematter.Cloning.register();
    }
}
