package io.github.soryyyn.elsewhere.rift;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * A package that fell or was pushed into a Gloam Rift's pool, as it was when the pool took it: the client goes on from there.
 *
 * @param entity the id of the package's entity, or -1
 * @param pos    of the middle of its underside, from the corner of the Rift's middle block
 * @param motion in blocks a tick
 * @param size   next to a package lying in the world
 */
public record RiftLanding(int entity, ItemStack stack, Vec3 pos, Vec3 motion, float yaw, float size) {
    static final Codec<RiftLanding> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.INT.fieldOf("entity").forGetter(RiftLanding::entity),
        ItemStack.CODEC.fieldOf("stack").forGetter(RiftLanding::stack),
        Vec3.CODEC.fieldOf("pos").forGetter(RiftLanding::pos),
        Vec3.CODEC.fieldOf("motion").forGetter(RiftLanding::motion),
        Codec.FLOAT.fieldOf("yaw").forGetter(RiftLanding::yaw),
        Codec.FLOAT.fieldOf("size").forGetter(RiftLanding::size)).apply(instance, RiftLanding::new));
}
