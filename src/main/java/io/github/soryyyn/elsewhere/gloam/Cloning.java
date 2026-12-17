package io.github.soryyyn.elsewhere.gloam;

import com.mojang.serialization.Codec;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.ConversionType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * Cloning mobs, like a lab does from tissue samples: the Sampling Syringe takes a sample from each mob it is used on (once
 * per mob, with a {@link #POKE_DAMAGE} poke), and {@link #SAMPLES} of one kind grow gloam copies of it in a Cloning
 * Chamber fed with Gloam. The copies are the mob in gloam: its AI, half its drops, a quarter of its
 * experience, no breeding or trading; they stay copies when they split or turn into another mob, and splat when they
 * die, leaving Coagulated Gloam.
 */
public final class Cloning {
    public static final int SAMPLES = 30;
    /** Gloam's violet, lightened: the darks of palettes/gloam.gpl can't be seen as a thin line or a speck. */
    public static final int GLOAM_VIOLET = 0x6A48C4;
    /** Gloam's violets, dark to light, and two of its streaks: gloam particles pick one of these at random. */
    public static final int[] GLOAM_PALETTE = {0x2B195B, 0x3D2482, 0x45206E, 0x52309E, GLOAM_VIOLET, 0xF773DB, 0x8BDCF7};
    public static final float POKE_DAMAGE = 0.5f;
    /** The syringe's poke: "was poked to death by". */
    public static final ResourceKey<DamageType> POKE = ResourceKey.create(Registries.DAMAGE_TYPE,
        CreateElsewhere.asResource("sampling_syringe"));
    /** Set on a sampled mob, so it gives no second sample; sent to clients, which mark it for syringe holders. */
    public static final AttachmentType<Boolean> SAMPLED = AttachmentRegistry.create(
        CreateElsewhere.asResource("sampled"),
        builder -> builder.persistent(Codec.BOOL).syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));
    /** Mobs the syringe takes no samples from: the bosses. */
    public static final TagKey<EntityType<?>> UNCLONABLE = TagKey.create(Registries.ENTITY_TYPE,
        CreateElsewhere.asResource("unclonable"));
    /** Set on a gloam copy; sent to clients, which draw it as gloam. */
    public static final AttachmentType<Boolean> GLOAM_COPY = AttachmentRegistry.create(
        CreateElsewhere.asResource("gloam_copy"),
        builder -> builder.persistent(Codec.BOOL).syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));
    /** Set on a copy that leaves Coagulated Gloam: the one a chamber grew, not the pieces it splits into. */
    public static final AttachmentType<Boolean> COAGULATES = AttachmentRegistry.createPersistent(
        CreateElsewhere.asResource("coagulates"), Codec.BOOL);

    private Cloning() {
    }

    public static void register() {
        UseEntityCallback.EVENT.register(SamplingSyringeItem::sample);
        LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> {
            Entity entity = context.getOptional(LootContextParams.THIS_ENTITY);
            if (entity != null && isCopy(entity))
                halve(drops, context.getRandom());
        });
        // a copy that splits (slimes) or turns into another mob (zombie to drowned, tadpole to frog) stays a copy; a
        // sampled mob that turns into another (villager to witch) starts afresh and can be sampled as that one
        ServerLivingEntityEvents.MOB_CONVERSION.register((from, to, params) -> {
            if (isCopy(from))
                markCopy(to);
            if (coagulates(from) && params.type() != ConversionType.SPLIT_ON_DEATH)
                to.setAttached(COAGULATES, true);
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (taken > 0 && entity.isAlive() && isCopy(entity))
                splat(entity, 10, SoundEvents.SLIME_HURT_SMALL);
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (isCopy(entity))
                splat(entity, 48, SoundEvents.SLIME_DEATH);
            if (coagulates(entity) && entity.level() instanceof ServerLevel level
                && level.getGameRules().get(GameRules.MOB_DROPS))
                entity.spawnAtLocation(level, ElsewhereItems.COAGULATED_GLOAM);
        });
    }

    /** Gloam flying off a copy. */
    private static void splat(LivingEntity entity, int bits, SoundEvent sound) {
        if (!(entity.level() instanceof ServerLevel level))
            return;
        float width = entity.getBbWidth();
        float height = entity.getBbHeight();
        level.sendParticles(ElsewhereParticleTypes.GLOAM_BIT, entity.getX(), entity.getY(0.5), entity.getZ(), bits,
            width * 0.35, height * 0.3, width * 0.35, 0.1);
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), sound, entity.getSoundSource(), 0.6f,
            1.1f + level.getRandom().nextFloat() * 0.2f);
    }

    /** The syringe's poke, by {@code player}. */
    public static DamageSource poke(ServerLevel level, Player player) {
        return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(POKE), player);
    }

    public static boolean isSampled(Entity entity) {
        return Boolean.TRUE.equals(entity.getAttached(SAMPLED));
    }

    public static void markSampled(Entity entity) {
        entity.setAttached(SAMPLED, true);
    }

    public static boolean isCopy(Entity entity) {
        return Boolean.TRUE.equals(entity.getAttached(GLOAM_COPY));
    }

    public static void markCopy(Entity entity) {
        entity.setAttached(GLOAM_COPY, true);
    }

    /** A copy fresh out of a Cloning Chamber. */
    public static void markGrown(Entity entity) {
        markCopy(entity);
        entity.setAttached(COAGULATES, true);
    }

    public static boolean coagulates(Entity entity) {
        return Boolean.TRUE.equals(entity.getAttached(COAGULATES));
    }

    public static boolean unclonable(EntityType<?> type) {
        return type.builtInRegistryHolder().is(UNCLONABLE);
    }

    /** Half of each stack, an odd one left rounding up or down by chance. */
    public static void halve(java.util.List<ItemStack> drops, RandomSource random) {
        drops.replaceAll(stack -> stack.copyWithCount(stack.getCount() / 2
            + (stack.getCount() % 2 == 1 && random.nextBoolean() ? 1 : 0)));
        drops.removeIf(ItemStack::isEmpty);
    }
}
