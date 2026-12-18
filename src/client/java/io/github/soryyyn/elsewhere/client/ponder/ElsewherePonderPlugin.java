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
        items.forComponents(ElsewhereItems.GLOAM_GULLET)
            .addStoryBoard("gloam_gullet_opening", GloamGulletScenes::opening)
            .addStoryBoard("gloam_gullet_feeding", GloamGulletScenes::feeding)
            .addStoryBoard("gloam_gullet_falling", GloamGulletScenes::falling)
            .addStoryBoard("gloam_gullet_dimensions", GloamGulletScenes::dimensions)
            .addStoryBoard("gloam_gullet_many", GloamGulletScenes::sharing)
            .addStoryBoard("gloam_gullet_many", GloamGulletScenes::linking);
        items.forComponents(ElsewhereItems.ABYSSAL_PULLEY)
            .addStoryBoard("abyssal_pulley", AbyssalPulleyScenes::drawing);
        items.forComponents(ElsewhereItems.CLONING_CHAMBER)
            .addStoryBoard("cloning_chamber_sampling", CloningScenes::sampling)
            .addStoryBoard("cloning_chamber_growing", CloningScenes::growing)
            .addStoryBoard("cloning_chamber_growing", CloningScenes::running);
        items.forComponents(ElsewhereItems.SAMPLING_SYRINGE)
            .addStoryBoard("cloning_chamber_sampling", CloningScenes::sampling);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<Identifier> helper) {
        PonderTagRegistrationHelper<ItemLike> items = helper.withKeyFunction(ElsewherePonderPlugin::id);
        items.addToTag(AllCreatePonderTags.HIGH_LOGISTICS).add(ElsewhereItems.GLOAM_TETHER)
            .add(ElsewhereItems.GLOAM_GULLET);
        items.addToTag(AllCreatePonderTags.FLUIDS).add(ElsewhereItems.ABYSSAL_PULLEY);
        items.addToTag(AllCreatePonderTags.KINETIC_APPLIANCES).add(ElsewhereItems.CLONING_CHAMBER);
    }

    private static Identifier id(ItemLike item) {
        return BuiltInRegistries.ITEM.getKey(item.asItem());
    }
}
