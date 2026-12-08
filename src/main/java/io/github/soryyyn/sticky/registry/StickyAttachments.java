package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.bee.BeeVariant;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

public final class StickyAttachments {
    /** Set on vanilla bees fed fungus or chorus fruit; synced so clients show the right texture. */
    public static final AttachmentType<BeeVariant> BEE_VARIANT = AttachmentRegistry.create(
        CreateSticky.asResource("bee_variant"), builder -> builder.persistent(BeeVariant.CODEC)
            .syncWith(BeeVariant.STREAM_CODEC, AttachmentSyncPredicate.all()));

    private StickyAttachments() {
    }

    public static void register() {
    }
}
