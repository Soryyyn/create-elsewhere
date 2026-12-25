package io.github.soryyyn.elsewhere.client.ponder;

import com.zurrtum.create.client.infrastructure.ponder.AllCreatePonderTags;
import com.zurrtum.create.client.ponder.api.registration.PonderPlugin;
import com.zurrtum.create.client.ponder.api.registration.PonderSceneRegistrationHelper;
import com.zurrtum.create.client.ponder.api.registration.PonderTagRegistrationHelper;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.registry.ElsewhereDisplaySources;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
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
        items.forComponents(ElsewhereItems.CLONING_CHAMBER)
            .addStoryBoard("cloning_chamber_sampling", CloningScenes::sampling)
            .addStoryBoard("cloning_chamber_growing", CloningScenes::growing)
            .addStoryBoard("cloning_chamber_growing", CloningScenes::running);
        items.forComponents(ElsewhereItems.SAMPLING_SYRINGE)
            .addStoryBoard("cloning_chamber_sampling", CloningScenes::sampling);
        items.forComponents(PressureBlocks.VOID_LUNG)
            .addStoryBoard("void_lung", PressureScenes::lung)
            .addStoryBoard("atmospheric_engine", PressureScenes::engine);
        items.forComponents(PressureBlocks.VACUUM_TANK)
            .addStoryBoard("vacuum_tank", PressureScenes::tank)
            .addStoryBoard("atmospheric_engine", PressureScenes::engine);
        items.forComponents(PressureBlocks.ATMOSPHERIC_ENGINE)
            .addStoryBoard("atmospheric_engine", PressureScenes::engine);
        items.forComponents(PressureBlocks.FOOT_VALVE)
            .addStoryBoard("foot_valve", FootValveScenes::drawing);
        items.forComponents(PressureBlocks.VACUUM_REGULATOR)
            .addStoryBoard("vacuum_regulator", RegulatorScenes::setting);
        items.forComponents(PressureMachines.INTAKE)
            .addStoryBoard("intake", IntakeScenes::drawing);
        items.forComponents(PressureMachines.VOIDPORT)
            .addStoryBoard("voidport", VoidportScenes::sending);
        items.forComponents(PressureBlocks.VACUUM_CANISTER, PressureBlocks.CANISTER_PUMP, PressureBlocks.CANISTER_RACK)
            .addStoryBoard("vacuum_canister", CanisterScenes::carrying);
        items.forComponents(PressureMachines.CONDENSER)
            .addStoryBoard("condenser", PressureScenes::condenser);
        items.forComponents(PressureMachines.CRYSTALLIZATION_CHAMBER)
            .addStoryBoard("crystallization_chamber", PressureScenes::chamber);
        items.forComponents(PressureMachines.DECOMPRESSOR)
            .addStoryBoard("decompressor", DecompressorScenes::pulling);
        items.forComponents(PressureMachines.VOID_DOME)
            .addStoryBoard("void_dome", DomeScenes::bubble);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<Identifier> helper) {
        PonderTagRegistrationHelper<ItemLike> items = helper.withKeyFunction(ElsewherePonderPlugin::id);
        items.addToTag(AllCreatePonderTags.FLUIDS).add(ElsewhereItems.CLONING_CHAMBER)
            .add(PressureBlocks.VACUUM_TANK).add(PressureMachines.DECOMPRESSOR)
            .add(PressureBlocks.VACUUM_CANISTER).add(PressureBlocks.CANISTER_PUMP).add(PressureBlocks.CANISTER_RACK);
        items.addToTag(AllCreatePonderTags.HIGH_LOGISTICS).add(PressureMachines.VOIDPORT);
        items.addToTag(AllCreatePonderTags.ARM_TARGETS).add(PressureBlocks.CANISTER_PUMP).add(PressureBlocks.CANISTER_RACK);
        items.addToTag(AllCreatePonderTags.KINETIC_SOURCES).add(PressureBlocks.ATMOSPHERIC_ENGINE);
        items.addToTag(AllCreatePonderTags.KINETIC_APPLIANCES).add(PressureMachines.VOID_DOME);
        ElsewhereDisplaySources.PULLING.forEach(items.addToTag(AllCreatePonderTags.DISPLAY_SOURCES)::add);
    }

    private static Identifier id(ItemLike item) {
        return BuiltInRegistries.ITEM.getKey(item.asItem());
    }
}
