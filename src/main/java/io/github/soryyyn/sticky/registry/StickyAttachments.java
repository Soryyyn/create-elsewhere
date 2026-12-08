package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.bee.BeeVariant;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;

public final class StickyAttachments {
    /** Set on vanilla bees fed fungus or chorus fruit; synced so clients show the right texture. */
    public static final AttachmentType<BeeVariant> BEE_VARIANT = AttachmentRegistry.create(
        CreateSticky.asResource("bee_variant"), builder -> builder.persistent(BeeVariant.CODEC)
            .syncWith(BeeVariant.STREAM_CODEC, AttachmentSyncPredicate.all()));

    /** Honeyed track positions in a chunk (Honeyed Tracks); synced so clients draw the honey. */
    public static final AttachmentType<List<BlockPos>> HONEYED_TRACKS = AttachmentRegistry.create(
        CreateSticky.asResource("honeyed_tracks"), builder -> builder.persistent(BlockPos.CODEC.listOf())
            .syncWith(BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), AttachmentSyncPredicate.all()));

    private StickyAttachments() {
    }

    public static void register() {
    }
}
