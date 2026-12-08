package io.github.soryyyn.sticky.client.ponder;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.client.infrastructure.ponder.AllCreatePonderTags;
import com.zurrtum.create.client.ponder.api.registration.PonderPlugin;
import com.zurrtum.create.client.ponder.api.registration.PonderSceneRegistrationHelper;
import com.zurrtum.create.client.ponder.api.registration.PonderTagRegistrationHelper;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.registry.StickyItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/**
 * The mod's Ponder scenes (hold W over an item). Schematics are {@code assets/create_sticky/ponder/<name>.nbt}, written
 * by PonderSchematicsClientGameTest; the texts are {@code create_sticky.ponder.<scene>.*} in the lang file, checked by
 * PonderClientGameTest.
 */
public class StickyPonderPlugin implements PonderPlugin {
    @Override
    public String getModId() {
        return CreateSticky.ID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<Identifier> helper) {
        PonderSceneRegistrationHelper<ItemLike> items = helper.withKeyFunction(StickyPonderPlugin::id);
        items.forComponents(StickyItems.APIARY, StickyItems.BEE_CAGE, StickyItems.CAGED_BEE)
            .addStoryBoard("apiary/intro", HiveScenes::intro);
        items.forComponents(StickyItems.APIARY)
            .addStoryBoard("apiary/sending", HiveScenes::sending);
        items.forComponents(StickyItems.HIVE_LINK)
            .addStoryBoard("apiary/intro", HiveScenes::hiveLink);
        items.forComponents(StickyItems.POLLEN_DUSTER, StickyItems.POLLEN)
            .addStoryBoard("pollen_duster", DusterScenes::dusting);
        items.forComponents(Items.HONEYCOMB_BLOCK, AllItems.ENCASED_FAN)
            .addStoryBoard("bulk_waxing", HoneyScenes::bulkWaxing);
        items.forComponents(StickyItems.HONEY_GREASE, StickyItems.GREASE_TUBE)
            .addStoryBoard("honey_grease", HoneyScenes::grease);
        items.forComponents(StickyItems.SLIME_REBOUNDER)
            .addStoryBoard("slime_rebounder", ReboundScenes::rebounding);
        items.forComponents(AllItems.BELT_CONNECTOR)
            .addStoryBoard("sticky_belt", StickyBeltScenes::climbing);
        items.forComponents(AllItems.BELT_CONNECTOR, StickyItems.SCRAPER)
            .addStoryBoard("sticky_belt_scraper", StickyBeltScenes::scraping);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<Identifier> helper) {
        PonderTagRegistrationHelper<ItemLike> items = helper.withKeyFunction(StickyPonderPlugin::id);
        items.addToTag(AllCreatePonderTags.HIGH_LOGISTICS).add(StickyItems.APIARY).add(StickyItems.HIVE_LINK);
        items.addToTag(AllCreatePonderTags.KINETIC_APPLIANCES).add(StickyItems.POLLEN_DUSTER);
        items.addToTag(AllCreatePonderTags.LOGISTICS).add(StickyItems.SLIME_REBOUNDER).add(StickyItems.SCRAPER);
    }

    private static Identifier id(ItemLike item) {
        return BuiltInRegistries.ITEM.getKey(item.asItem());
    }
}
