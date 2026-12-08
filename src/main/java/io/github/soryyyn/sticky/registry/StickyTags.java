package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public final class StickyTags {
    /** What a Pollen Duster grows: crops, sweet berries and cocoa. */
    public static final TagKey<Block> DUSTABLE = TagKey.create(Registries.BLOCK, CreateSticky.asResource("dustable"));

    private StickyTags() {
    }
}
