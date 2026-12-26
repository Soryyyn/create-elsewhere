package io.github.soryyyn.elsewhere.unstablematter;

import com.mojang.serialization.Codec;
import io.github.soryyyn.elsewhere.CreateElsewhere;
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
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * Cloning mobs, like a lab does from tissue samples: the Sampling Syringe takes a sample from each mob it is used on (once
 * per mob, with a {@link #POKE_DAMAGE} poke, which turns that mob into an unstable copy itself), and {@link #SAMPLES} of one
 * kind grow unstable copies of it in a Cloning Chamber fed with Unstable Matter. The copies are the mob in Unstable Matter: its AI, half its
 * drops, a quarter of its experience, no breeding or trading; they stay copies when they split or turn into another mob,
 * and splat when they die, some leaving Stabilized Matter.
 */
public final class Cloning {
    public static final int SAMPLES = 30;
    /** The lightest violet in palettes/unstable_matter.gpl: the darks can't be seen as a thin line or a speck. */
    public static final int UNSTABLE_MATTER_VIOLET = 0x6A48C4;
    /** Unstable Matter's violets, dark to light, and two of its streaks: Unstable Matter particles pick one of these at random. */
    public static final int[] UNSTABLE_MATTER_PALETTE = {0x2B195B, 0x341E6F, 0x3D2482, 0x52309E, UNSTABLE_MATTER_VIOLET, 0xF773DB, 0x8BDCF7};
    public static final float POKE_DAMAGE = 0.5f;
    /** How much lower a copy sounds than its mob. The game plays nothing below a pitch of 0.5, and a mob's own goes down to 0.8. */
    public static final float COPY_PITCH = 0.65f;
    /** The syringe's poke: "was poked to death by". */
    public static final ResourceKey<DamageType> POKE = ResourceKey.create(Registries.DAMAGE_TYPE,
        CreateElsewhere.asResource("sampling_syringe"));
    /** Mobs the syringe takes no samples from: the bosses. */
    public static final TagKey<EntityType<?>> UNCLONABLE = TagKey.create(Registries.ENTITY_TYPE,
        CreateElsewhere.asResource("unclonable"));
    /** Set on an unstable copy; sent to clients, which draw it as unstable_matter. */
    public static final AttachmentType<Boolean> UNSTABLE_COPY = AttachmentRegistry.create(
        CreateElsewhere.asResource("unstable_copy"),
        builder -> builder.persistent(Codec.BOOL).syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));
    /** Set on a copy that can leave Stabilized Matter: one a chamber grew, not a sampled mob or the pieces it splits into. */
    public static final AttachmentType<Boolean> COAGULATES = AttachmentRegistry.createPersistent(
        CreateElsewhere.asResource("coagulates"), Codec.BOOL);
    /** The chance of Stabilized Matter from a copy that {@link #COAGULATES}. */
    public static final ResourceKey<LootTable> COAGULATED_LOOT = ResourceKey.create(Registries.LOOT_TABLE,
        CreateElsewhere.asResource("entities/stabilized_matter"));

    private Cloning() {
    }

    public static void register() {
        UseEntityCallback.EVENT.register(SamplingSyringeItem::sample);
        LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> {
            Entity entity = context.getOptional(LootContextParams.THIS_ENTITY);
            if (entity != null && isCopy(entity) && !table.is(COAGULATED_LOOT))
                halve(drops, context.getRandom());
        });
        // a copy that splits (slimes) or turns into another mob (zombie to drowned, tadpole to frog) stays a copy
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
        });
    }

    /** Unstable Matter flying off a copy. */
    private static void splat(LivingEntity entity, int bits, SoundEvent sound) {
        if (!(entity.level() instanceof ServerLevel level))
            return;
        float width = entity.getBbWidth();
        float height = entity.getBbHeight();
        level.sendParticles(ElsewhereParticleTypes.UNSTABLE_MATTER_BIT, entity.getX(), entity.getY(0.5), entity.getZ(), bits,
            width * 0.35, height * 0.3, width * 0.35, 0.1);
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), sound, entity.getSoundSource(), 0.6f,
            1.1f + level.getRandom().nextFloat() * 0.2f);
    }

    /** The syringe's poke, by {@code player}. */
    public static DamageSource poke(ServerLevel level, Player player) {
        return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(POKE), player);
    }

    public static boolean isCopy(Entity entity) {
        return Boolean.TRUE.equals(entity.getAttached(UNSTABLE_COPY));
    }

    public static void markCopy(Entity entity) {
        entity.setAttached(UNSTABLE_COPY, true);
    }

    /** A copy grown by a Cloning Chamber: it can leave Stabilized Matter. */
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
