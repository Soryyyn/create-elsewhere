package io.github.soryyyn.elsewhere.gullet;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

/**
 * A package that falls out of a Gloam Gullet's underside.
 *
 * @param depth how far below the Gullet its underside ends up, in blocks
 * @param onto  whether it comes to lie on something there, like a belt, and doesn't go into it
 * @param ticks it takes
 */
public record GulletDrop(ItemStack stack, float depth, boolean onto, int ticks) {
    static final Codec<GulletDrop> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        ItemStack.CODEC.fieldOf("stack").forGetter(GulletDrop::stack),
        Codec.FLOAT.fieldOf("depth").forGetter(GulletDrop::depth),
        Codec.BOOL.fieldOf("onto").forGetter(GulletDrop::onto),
        Codec.INT.fieldOf("ticks").forGetter(GulletDrop::ticks)).apply(instance, GulletDrop::new));
}
