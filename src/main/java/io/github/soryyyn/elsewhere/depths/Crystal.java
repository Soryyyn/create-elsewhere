package io.github.soryyyn.elsewhere.depths;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

/** The crystals of the void, one for each layer. The deeper the layer, the rarer a comet is made of its crystal. */
public enum Crystal {
    PELAGITE(6, 0x6FB8FF), UMBRITE(3, 0xF3AF7B), HADALITE(1, 0x81F7B0);

    private static final int ALL = 10;
    private final int often;
    public final int colour;
    /** What a comet made of it leaves when it bursts. Most leave nothing. */
    public final ResourceKey<LootTable> leaves;

    Crystal(int often, int colour) {
        this.often = often;
        this.colour = colour;
        leaves = ResourceKey.create(Registries.LOOT_TABLE, CreateElsewhere.asResource("gameplay/comet/" + name().toLowerCase(Locale.ROOT)));
    }

    public BlockState block() {
        return (switch (this) {
            case PELAGITE -> DepthsBlocks.PELAGITE_BLOCK;
            case UMBRITE -> DepthsBlocks.UMBRITE_BLOCK;
            case HADALITE -> DepthsBlocks.HADALITE_BLOCK;
        }).defaultBlockState();
    }

    public static Crystal random(RandomSource random) {
        int left = random.nextInt(ALL);
        for (Crystal crystal : values())
            if ((left -= crystal.often) < 0)
                return crystal;
        return PELAGITE;
    }
}
