package io.github.soryyyn.elsewhere.gullet;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * A package that fell or was pushed into a Gloam Gullet's pool, as it was when the pool took it: the client goes on from there.
 *
 * @param entity the id of the package's entity, or -1
 * @param pos    of the middle of its underside, from the corner of the Gullet's middle block
 * @param motion in blocks a tick
 * @param size   next to a package lying in the world
 */
public record GulletLanding(int entity, ItemStack stack, Vec3 pos, Vec3 motion, float yaw, float size) {
    static final Codec<GulletLanding> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.INT.fieldOf("entity").forGetter(GulletLanding::entity),
        ItemStack.CODEC.fieldOf("stack").forGetter(GulletLanding::stack),
        Vec3.CODEC.fieldOf("pos").forGetter(GulletLanding::pos),
        Vec3.CODEC.fieldOf("motion").forGetter(GulletLanding::motion),
        Codec.FLOAT.fieldOf("yaw").forGetter(GulletLanding::yaw),
        Codec.FLOAT.fieldOf("size").forGetter(GulletLanding::size)).apply(instance, GulletLanding::new));
}
