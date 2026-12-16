package io.github.soryyyn.elsewhere.rift;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

/**
 * A package that a machine took out of a Gloam Rift.
 *
 * @param block the one it was taken from, from the Rift's middle
 * @param side  of that block
 */
public record RiftExit(ItemStack stack, BlockPos block, Direction side) {
    static final Codec<RiftExit> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        ItemStack.CODEC.fieldOf("stack").forGetter(RiftExit::stack),
        BlockPos.CODEC.fieldOf("block").forGetter(RiftExit::block),
        Direction.CODEC.fieldOf("side").forGetter(RiftExit::side)).apply(instance, RiftExit::new));
}
