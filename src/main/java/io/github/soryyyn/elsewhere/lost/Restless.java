package io.github.soryyyn.elsewhere.lost;

import com.mojang.serialization.Codec;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.unstablematter.Cloning;
import io.github.soryyyn.elsewhere.mixin.LivingEntityLootInvoker;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** A mob that can no longer die: it gets up again and leaves its loot every time. A death it has had does nothing to it until three others have. */
public final class Restless {
    /** How long it lies there and gets up, in ticks. Nothing can hurt it meanwhile. */
    public static final int DOWN = 24;
    private static final int REMEMBERED = 3;
    private static final List<TagKey<DamageType>> KINDS = List.of(DamageTypeTags.IS_FIRE, DamageTypeTags.IS_FALL, DamageTypeTags.IS_PROJECTILE, DamageTypeTags.IS_EXPLOSION);

    private static final AttachmentType<Boolean> RESTLESS = AttachmentRegistry.createPersistent(CreateElsewhere.asResource("restless"), Codec.BOOL);
    private static final AttachmentType<List<String>> DEATHS = AttachmentRegistry.createPersistent(CreateElsewhere.asResource("deaths"), Codec.STRING.listOf());
    /** When it last died; clients draw it lying down. */
    public static final AttachmentType<Long> FELL = AttachmentRegistry.create(CreateElsewhere.asResource("fell"),
        builder -> builder.syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all()));

    private Restless() {
    }

    static void register() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !holds(entity, source) || hurts(entity, source));
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> !holds(entity, source) || !getsUp(entity, source));
    }

    /** Copies stay dead: the Cloning Chamber makes many, this keeps one. */
    public static boolean take(LivingEntity entity) {
        if (entity instanceof Player || entity.is(Cloning.UNCLONABLE) || Cloning.isCopy(entity))
            return false;
        entity.setAttached(RESTLESS, true);
        return true;
    }

    private static boolean holds(LivingEntity entity, DamageSource source) {
        return entity.hasAttached(RESTLESS) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    private static boolean hurts(LivingEntity entity, DamageSource source) {
        if (isDown(entity))
            return false;
        boolean known = deaths(entity).contains(kind(source));
        if (known && entity.level() instanceof ServerLevel level && entity.tickCount % 3 == 0)
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, entity.getX(), entity.getY(0.9), entity.getZ(), 3, 0.2, 0.1, 0.2, 0.2);
        return !known;
    }

    private static boolean getsUp(LivingEntity entity, DamageSource source) {
        ServerLevel level = (ServerLevel) entity.level();
        ((LivingEntityLootInvoker) entity).create_elsewhere$dropAllDeathLoot(level, source);
        entity.setAttached(DEATHS, Stream.concat(Stream.of(kind(source)), deaths(entity).stream()).limit(REMEMBERED).toList());
        entity.setAttached(FELL, level.getGameTime());
        entity.setHealth(entity.getMaxHealth());
        entity.clearFire();
        level.playSound(null, entity.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.NEUTRAL, 1, 0.7f);
        level.sendParticles(ParticleTypes.SOUL, entity.getX(), entity.getY(0.5), entity.getZ(), 8, 0.4, 0.3, 0.4, 0.02);
        return true;
    }

    /** The deaths that do nothing to it now, the last one first. */
    public static List<String> deaths(LivingEntity entity) {
        return entity.getAttachedOrElse(DEATHS, List.of());
    }

    public static boolean isDown(LivingEntity entity) {
        Long fell = entity.getAttached(FELL);
        return fell != null && entity.level().getGameTime() - fell < DOWN;
    }

    private static String kind(DamageSource source) {
        for (TagKey<DamageType> kind : KINDS)
            if (source.is(kind))
                return kind.location().toString();
        return source.typeHolder().getRegisteredName();
    }
}
