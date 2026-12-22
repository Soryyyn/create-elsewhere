package io.github.soryyyn.elsewhere.depths.pressure;

import com.mojang.serialization.Codec;
import com.zurrtum.create.content.contraptions.glue.SuperGlueEntity;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** Super Glue that also holds against the pressure of the void. It is Create's own glue with a mark on it. */
public final class AbyssalGlue {
    private static final AttachmentType<Boolean> ABYSSAL = AttachmentRegistry.create(CreateElsewhere.asResource("abyssal_glue"),
        builder -> builder.persistent(Codec.BOOL).syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));

    /** A contraption that remembers which of its blocks were glued with it. */
    public interface Holder {
        Set<BlockPos> create_elsewhere$held();
    }

    private AbyssalGlue() {
    }

    public static void register() {
    }

    public static boolean is(SuperGlueEntity glue) {
        return glue.hasAttached(ABYSSAL);
    }

    public static void mark(SuperGlueEntity glue) {
        glue.setAttached(ABYSSAL, true);
    }

    public static Iterable<BlockPos> blocks(AABB box) {
        return BlockPos.betweenClosed(Mth.floor(box.minX + 0.5), Mth.floor(box.minY + 0.5), Mth.floor(box.minZ + 0.5),
            Mth.ceil(box.maxX - 0.5) - 1, Mth.ceil(box.maxY - 0.5) - 1, Mth.ceil(box.maxZ - 0.5) - 1);
    }
}
