package io.github.soryyyn.sticky.client.ponder;

import com.zurrtum.create.client.infrastructure.ponder.AllCreatePonderTags;
import com.zurrtum.create.client.ponder.api.registration.PonderPlugin;
import com.zurrtum.create.client.ponder.api.registration.PonderSceneRegistrationHelper;
import com.zurrtum.create.client.ponder.api.registration.PonderTagRegistrationHelper;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.registry.StickyItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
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
        // no scenes for now: the mechanics still change
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<Identifier> helper) {
        PonderTagRegistrationHelper<ItemLike> items = helper.withKeyFunction(StickyPonderPlugin::id);
        items.addToTag(AllCreatePonderTags.HIGH_LOGISTICS).add(StickyItems.DRONEPORT).add(StickyItems.BUZZER);
    }

    private static Identifier id(ItemLike item) {
        return BuiltInRegistries.ITEM.getKey(item.asItem());
    }
}
