package io.github.soryyyn.sticky.bee;

import io.github.soryyyn.sticky.registry.StickyAttachments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.phys.Vec3;

/** The variant stored on vanilla bees, and letting bees out into the world. */
public final class Bees {
    private Bees() {
    }

    public static BeeVariant variant(Bee bee) {
        return bee.getAttachedOrElse(StickyAttachments.BEE_VARIANT, BeeVariant.COMMON);
    }

    /** Sets the bee's variant, common ones too: a bee with none set yet takes its biome's look ({@link BeeBiomes}). */
    public static void setVariant(Bee bee, BeeVariant variant) {
        bee.setAttached(StickyAttachments.BEE_VARIANT, variant);
    }

    /** Lets a live bee of {@code variant} out at {@code pos}. */
    public static void release(ServerLevel level, Vec3 pos, BeeVariant variant) {
        Bee bee = EntityTypes.BEE.create(level, EntitySpawnReason.TRIGGERED);
        if (bee == null)
            return;
        bee.snapTo(pos.x, pos.y, pos.z, level.getRandom().nextFloat() * 360, 0);
        setVariant(bee, variant);
        level.addFreshEntity(bee);
    }
}
