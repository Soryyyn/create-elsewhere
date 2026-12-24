package io.github.soryyyn.elsewhere.depths;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.depths.dome.Domes;
import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.mixin.MobEffectInstanceAccessor;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.level.Level;

/** The void does no harm to who has this effect, but the harder it pulls where they are, the faster the effect runs out. */
public final class VoidResistance {
    public static final Holder<MobEffect> EFFECT = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
        CreateElsewhere.asResource("void_resistance"), new MobEffect(MobEffectCategory.BENEFICIAL, 0x3D2482) {
        });
    public static final Holder<Potion> POTION = potion("void_resistance", ElsewhereConfig.VOID_RESISTANCE_TICKS);
    public static final Holder<Potion> LONG_POTION = potion("long_void_resistance", ElsewhereConfig.LONG_VOID_RESISTANCE_TICKS);

    private static final int TOLD_EVERY = 40;

    private VoidResistance() {
    }

    private static Holder<Potion> potion(String name, int ticks) {
        return Registry.registerForHolder(BuiltInRegistries.POTION, CreateElsewhere.asResource(name),
            new Potion(CreateElsewhere.ID + ".void_resistance", new MobEffectInstance(EFFECT, ticks)));
    }

    public static void register() {
    }

    /** So many times as fast as anywhere else the effect runs out where they are. A Void Dome keeps the void's pull out. */
    public static float speed(LivingEntity entity) {
        return Domes.shelters(entity) ? 1 : Math.max(1, Pressure.at(entity.level(), entity.getY()));
    }

    /** Whether the void will have them in a few seconds. */
    public static boolean creaks(LivingEntity entity) {
        MobEffectInstance effect = entity.getEffect(EFFECT);
        return effect != null && Pressure.inVoid(entity.level(), entity.getY()) && !Domes.shelters(entity)
            && effect.endsWithin((int) (ElsewhereConfig.VOID_RESISTANCE_CREAK_TICKS * speed(entity)));
    }

    /** Before the game takes its own tick off, on both sides, so that the timer on the screen runs as fast. */
    public static void tick(LivingEntity entity) {
        MobEffectInstance effect = entity.getEffect(EFFECT);
        if (effect == null || effect.isInfiniteDuration() || effect.getDuration() <= 0)
            return;
        Level level = entity.level();
        float speed = speed(entity);
        if (speed > 1) {
            long now = level.getGameTime();
            double more = speed - 1;
            int taken = (int) (Math.floor(now * more) - Math.floor((now - 1) * more));
            // the game itself has to take the last tick: that is when it ends an effect
            ((MobEffectInstanceAccessor) effect).create_elsewhere$setDuration(Math.max(1, effect.getDuration() - taken));
            if (now % TOLD_EVERY == 0 && entity instanceof ServerPlayer player)
                player.connection.send(new ClientboundUpdateMobEffectPacket(player.getId(), effect, false));
        }
        if (!level.isClientSide() && creaks(entity)) {
            float left = effect.getDuration() / speed / ElsewhereConfig.VOID_RESISTANCE_CREAK_TICKS;
            if (entity.getRandom().nextInt(Math.round(Mth.lerp(left, 6, 40))) == 0)
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), ElsewhereSounds.VOID_RESISTANCE_CREAK, entity.getSoundSource(),
                    1, 1.3F - left * 0.5F);
        }
    }
}
