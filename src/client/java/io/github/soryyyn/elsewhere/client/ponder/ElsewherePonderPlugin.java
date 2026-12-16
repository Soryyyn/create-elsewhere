package io.github.soryyyn.elsewhere.client.ponder;

import com.zurrtum.create.client.infrastructure.ponder.AllCreatePonderTags;
import com.zurrtum.create.client.ponder.api.registration.PonderPlugin;
import com.zurrtum.create.client.ponder.api.registration.PonderSceneRegistrationHelper;
import com.zurrtum.create.client.ponder.api.registration.PonderTagRegistrationHelper;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ItemLike;

/**
 * The mod's Ponder scenes (hold W over an item). Schematics are {@code assets/create_elsewhere/ponder/<name>.nbt}, written
 * by PonderSchematicsClientGameTest; the texts are {@code create_elsewhere.ponder.<scene>.*} in the lang file, checked by
 * PonderClientGameTest.
 */
public class ElsewherePonderPlugin implements PonderPlugin {
    @Override
    public String getModId() {
        return CreateElsewhere.ID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<Identifier> helper) {
        PonderSceneRegistrationHelper<ItemLike> items = helper.withKeyFunction(ElsewherePonderPlugin::id);
        items.forComponents(ElsewhereItems.GLOAM_RIFT)
            .addStoryBoard("gloam_rift_opening", GloamRiftScenes::opening)
            .addStoryBoard("gloam_rift_feeding", GloamRiftScenes::feeding)
            .addStoryBoard("gloam_rift_falling", GloamRiftScenes::falling)
            .addStoryBoard("gloam_rift_dimensions", GloamRiftScenes::dimensions)
            .addStoryBoard("gloam_rift_many", GloamRiftScenes::sharing)
            .addStoryBoard("gloam_rift_many", GloamRiftScenes::linking);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<Identifier> helper) {
        PonderTagRegistrationHelper<ItemLike> items = helper.withKeyFunction(ElsewherePonderPlugin::id);
        items.addToTag(AllCreatePonderTags.HIGH_LOGISTICS).add(ElsewhereItems.DRONEPORT).add(ElsewhereItems.BUZZER)
            .add(ElsewhereItems.GLOAM_RIFT);
    }

    private static Identifier id(ItemLike item) {
        return BuiltInRegistries.ITEM.getKey(item.asItem());
    }
}
