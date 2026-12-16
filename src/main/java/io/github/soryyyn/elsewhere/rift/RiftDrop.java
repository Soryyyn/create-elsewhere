package io.github.soryyyn.elsewhere.rift;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

/**
 * A package that falls out of a Gloam Rift's underside.
 *
 * @param depth how far below the Rift its underside ends up, in blocks
 * @param onto  whether it comes to lie on something there, like a belt, and doesn't go into it
 * @param ticks it takes
 */
public record RiftDrop(ItemStack stack, float depth, boolean onto, int ticks) {
    static final Codec<RiftDrop> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        ItemStack.CODEC.fieldOf("stack").forGetter(RiftDrop::stack),
        Codec.FLOAT.fieldOf("depth").forGetter(RiftDrop::depth),
        Codec.BOOL.fieldOf("onto").forGetter(RiftDrop::onto),
        Codec.INT.fieldOf("ticks").forGetter(RiftDrop::ticks)).apply(instance, RiftDrop::new));
}
