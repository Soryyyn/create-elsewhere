package io.github.soryyyn.elsewhere.siphon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.soryyyn.elsewhere.gullet.GulletChannel;
import io.github.soryyyn.elsewhere.gullet.GulletSplit;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

/**
 * What a Gloam Siphon is set to, to copy it to another one.
 *
 * @param receives whether the one it is copied to is a receiver. Clipboards leave that as it is.
 */
public record SiphonSettings(GulletChannel link, Optional<ItemStackTemplate> filter, boolean nearestFirst,
    boolean receives) {
    public static final Codec<SiphonSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
        GulletChannel.CODEC.fieldOf("link").forGetter(SiphonSettings::link),
        ItemStackTemplate.CODEC.optionalFieldOf("filter").forGetter(SiphonSettings::filter),
        Codec.BOOL.optionalFieldOf("nearest_first", false).forGetter(SiphonSettings::nearestFirst),
        Codec.BOOL.optionalFieldOf("receives", false).forGetter(SiphonSettings::receives)
    ).apply(i, SiphonSettings::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, SiphonSettings> STREAM_CODEC =
        ByteBufCodecs.fromCodecWithRegistries(CODEC);

    public ItemStack filterItem() {
        return filter.map(ItemStackTemplate::create).orElse(ItemStack.EMPTY);
    }

    GulletSplit split() {
        return nearestFirst ? GulletSplit.NEAREST : GulletSplit.ROUND_ROBIN;
    }
}
