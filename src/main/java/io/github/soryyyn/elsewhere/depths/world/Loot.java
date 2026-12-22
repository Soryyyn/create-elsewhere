package io.github.soryyyn.elsewhere.depths.world;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;

/** What lies in the barrels and chests of the void, by place. */
enum Loot {
    HUT, LOST_RIG, DIGGING, RUINS;

    final ResourceKey<LootTable> table =
        ResourceKey.create(Registries.LOOT_TABLE, CreateElsewhere.asResource("chests/" + name().toLowerCase(Locale.ROOT)));
}
