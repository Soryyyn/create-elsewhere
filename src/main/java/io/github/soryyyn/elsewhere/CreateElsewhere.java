package io.github.soryyyn.elsewhere;

import com.zurrtum.create.api.stress.BlockStressValues;
import io.github.soryyyn.elsewhere.end.EndBiomes;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.registry.ElsewhereCreativeTab;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereMenuTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import io.github.soryyyn.elsewhere.registry.ElsewhereTransfers;
import io.github.soryyyn.elsewhere.registry.EndBlocks;
import io.github.soryyyn.elsewhere.tether.TetherDeliveries;
import io.github.soryyyn.elsewhere.tether.TetherNetwork;
import io.github.soryyyn.elsewhere.unmaker.Unmaking;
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
        ElsewhereDataComponents.register();
        ElsewhereFluids.register();
        ElsewhereBlocks.register();
        ElsewhereBlockEntityTypes.register();
        ElsewhereItems.register();
        EndBlocks.register();
        ElsewhereMenuTypes.register();
        ElsewhereEntityTypes.register();
        ElsewhereCreativeTab.register();
        ElsewhereTransfers.register();
        ElsewhereParticleTypes.register();
        ElsewhereSounds.register();
        BlockStressValues.IMPACTS.register(ElsewhereBlocks.ABYSSAL_PULLEY, () -> 16.0);
        BlockStressValues.IMPACTS.register(ElsewhereBlocks.UNMAKER, () -> 8.0);
        Unmaking.register();
        io.github.soryyyn.elsewhere.gloam.Cloning.register();
        ElsewherePackets.register();
        TetherDeliveries.register();
        TetherNetwork.register();
        EndBiomes.register();
    }
}
