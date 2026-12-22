package io.github.soryyyn.elsewhere.advancement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Map;
import net.minecraft.advancements.CriterionTriggerInstance;
import net.minecraft.advancements.triggers.CriterionTrigger;
import net.minecraft.resources.Identifier;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.PlayerAdvancements.TriggerInstanceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.ValidationContextSource;
import net.minecraft.world.phys.Vec3;

/**
 * An advancement criterion without conditions that the mod's own code fires when something happens, like Create's
 * {@code CreateTrigger}. An advancement names it as {@code "trigger": "create_elsewhere:<id>"}.
 */
public record ElsewhereTrigger(Identifier id) implements CriterionTrigger<ElsewhereTrigger.Conditions> {
    @Override
    public Codec<Conditions> codec() {
        return Conditions.CODEC;
    }

    /** Grants every advancement criterion that waits for it to the player. */
    public void trigger(ServerPlayer player) {
        PlayerAdvancements advancements = player.getAdvancements();
        Map<TriggerInstanceKey, Conditions> listeners = advancements.getTriggerMapForType(this);
        if (listeners == null)
            return;
        // a granted criterion stops listening, which takes it out of this map
        for (TriggerInstanceKey criterion : List.copyOf(listeners.keySet()))
            advancements.award(criterion.advancement(), criterion.criterion());
    }

    /** Fires it for every player within so many blocks of the spot. */
    public void triggerNear(ServerLevel level, Vec3 at, double blocks) {
        for (ServerPlayer player : level.players())
            if (player.distanceToSqr(at) <= blocks * blocks)
                trigger(player);
    }

    public static class Conditions implements CriterionTriggerInstance {
        public static final Codec<Conditions> CODEC = MapCodec.unitCodec(new Conditions());

        @Override
        public void validate(ValidationContextSource validator) {
        }
    }
}
