package io.github.soryyyn.elsewhere.depths.weather;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalEntityTypeTags;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * In a Black Frost every mob but a boss freezes where it is, one after another, and stays so in a block of ice, eyes open,
 * until it is over or somebody hits it.
 */
public final class FrozenMobs {
    /** In so many ticks the ice grows over one; the last begins to freeze so much later than the first. */
    private static final int FREEZES = 60, ONE_AFTER_ANOTHER = 160;
    /** So many ticks after it was last hit, the ice grows over it again. */
    private static final int AWAKE = 80;
    /** When it was last hit in a frost. */
    private static final AttachmentType<Long> WOKEN = AttachmentRegistry.create(CreateElsewhere.asResource("woken_in_frost"),
        builder -> builder.syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all()));

    private FrozenMobs() {
    }

    static void init() {
    }

    public static boolean isFrozen(Entity entity) {
        return ice(entity, 0) >= 1;
    }

    /** How far the ice has grown over it, from 0 to 1. Each begins at a time of its own, the same on the server and on every client. */
    public static float ice(Entity entity, float partialTicks) {
        if (!(entity instanceof Mob) || entity.is(ConventionalEntityTypeTags.BOSSES))
            return 0;
        float frozenFor = EndWeather.frozenFor(entity.level(), partialTicks);
        if (frozenFor <= 0)
            return 0;
        float ice = Mth.clamp((frozenFor - Math.floorMod(entity.getUUID().hashCode(), ONE_AFTER_ANOTHER)) / FREEZES, 0, 1);
        Long woken = entity.getAttached(WOKEN);
        return woken == null ? ice : Math.min(ice, Mth.clamp((entity.level().getGameTime() + partialTicks - woken - AWAKE) / FREEZES, 0, 1));
    }

    /** How far the ground has frozen over, from 0 to 1: it freezes while the mobs do, from the first to the last. */
    public static float ground(Level level, float partialTicks) {
        return Mth.clamp(EndWeather.frozenFor(level, partialTicks) / (ONE_AFTER_ANOTHER + FREEZES), 0, 1);
    }

    /** A hit breaks its ice. One that was woken stays awake while it is hit, and freezes again a while after the last hit. */
    public static void hit(ServerLevel level, Entity mob) {
        if (ice(mob, 0) > 0)
            wake(level, mob);
        else if (EndWeather.frozenFor(level, 0) > 0 && mob.hasAttached(WOKEN))
            mob.setAttached(WOKEN, level.getGameTime());
    }

    private static void wake(ServerLevel level, Entity mob) {
        mob.setAttached(WOKEN, level.getGameTime());
        mob.playSound(ElsewhereSounds.FROST_THAWS, 1, 1);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), mob.getX(), mob.getY() + mob.getBbHeight() / 2, mob.getZ(),
            (int) (30 * Math.max(1, mob.getBbHeight())), mob.getBbWidth() / 2 + 0.05, mob.getBbHeight() / 3, mob.getBbWidth() / 2 + 0.05, 0.1);
    }
}
