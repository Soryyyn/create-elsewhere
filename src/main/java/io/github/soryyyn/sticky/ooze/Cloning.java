package io.github.soryyyn.sticky.ooze;

import com.mojang.serialization.Codec;
import io.github.soryyyn.sticky.CreateSticky;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * Cloning mobs, like a lab does from tissue samples: the Ooze Syringe takes a sample from each mob it is used on (once
 * per mob), and {@link #SAMPLES} of one kind grow ooze copies of it in a Cloning Chamber fed with Mysterious Ooze. The
 * copies are the mob in ooze: its AI, half its drops, a quarter of its experience, no breeding or trading.
 */
public final class Cloning {
    public static final int SAMPLES = 50;
    /** Kept on a sampled mob (as a scoreboard tag), so it gives no second sample. */
    public static final String SAMPLED_TAG = "create_sticky.sampled";
    /** Mobs the syringe takes no samples from: the bosses. */
    public static final TagKey<EntityType<?>> UNCLONABLE = TagKey.create(Registries.ENTITY_TYPE,
        CreateSticky.asResource("unclonable"));
    /** Set on an ooze copy; sent to clients, which draw it as ooze. */
    public static final AttachmentType<Boolean> OOZE_COPY = AttachmentRegistry.create(
        CreateSticky.asResource("ooze_copy"),
        builder -> builder.persistent(Codec.BOOL).syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));

    private Cloning() {
    }

    public static void register() {
        UseEntityCallback.EVENT.register(OozeSyringeItem::sample);
        LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> {
            Entity entity = context.getOptional(LootContextParams.THIS_ENTITY);
            if (entity != null && isCopy(entity))
                halve(drops, context.getRandom());
        });
    }

    public static boolean isCopy(Entity entity) {
        return Boolean.TRUE.equals(entity.getAttached(OOZE_COPY));
    }

    public static void markCopy(Entity entity) {
        entity.setAttached(OOZE_COPY, true);
        entity.addTag(SAMPLED_TAG);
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
