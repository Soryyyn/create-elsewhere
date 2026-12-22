package io.github.soryyyn.elsewhere.lost;

import com.mojang.serialization.Codec;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.unstablematter.Cloning;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** A doll of one kind of mob. Who hurts it, uses something on it or moves it does that to every mob of its kind nearby. */
public final class Likeness {
    private static final double REACH = 16;
    private static final double SIZE = 0.65;
    /** How long they keep looking where a turned doll looks, in ticks. */
    private static final int STARE = 50;
    /** Further than any contraption moves in a tick: the doll was teleported. */
    private static final double JUMP = 4;

    private static final AttachmentType<Boolean> LIKENESS = AttachmentRegistry.create(CreateElsewhere.asResource("likeness"),
        builder -> builder.persistent(Codec.BOOL).syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));
    /** When a doll on a seat last held the mob where it is. */
    private static final AttachmentType<Long> HELD = AttachmentRegistry.create(CreateElsewhere.asResource("held_by_likeness"));

    private static final Map<Mob, Pose> DOLLS = new HashMap<>();

    private record Pose(Vec3 at, float head, long turned) {
    }

    private Likeness() {
    }

    static void register() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!is(entity) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY))
                return true;
            bound((Mob) entity).forEach(mob -> mob.hurtServer((ServerLevel) mob.level(), source, amount));
            return false;
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (is(entity))
                still((Mob) entity);
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            if (entity instanceof Mob mob)
                DOLLS.remove(mob);
        });
        ServerTickEvents.END_LEVEL_TICK.register(level -> DOLLS.replaceAll((doll, pose) -> doll.level() == level ? tick(level, doll, pose) : pose));
    }

    public static boolean is(Entity entity) {
        return entity.hasAttached(LIKENESS);
    }

    public static boolean take(Mob mob) {
        if (mob.is(Cloning.UNCLONABLE) || Cloning.isCopy(mob))
            return false;
        mob.setAttached(LIKENESS, true);
        mob.setPersistenceRequired();
        mob.setSilent(true);
        mob.getAttribute(Attributes.SCALE).setBaseValue(SIZE);
        still(mob);
        return true;
    }

    private static void still(Mob doll) {
        doll.removeAllGoals(goal -> true);
        doll.getBrain().removeAllBehaviors();
        DOLLS.put(doll, new Pose(doll.position(), doll.getYHeadRot(), Long.MIN_VALUE / 2));
    }

    private static List<Mob> bound(Mob doll) {
        return doll.level().getEntitiesOfClass(Mob.class, doll.getBoundingBox().inflate(REACH), mob -> mob.getType() == doll.getType() && !is(mob) && mob.isAlive());
    }

    /** Each of them takes its own from the hand, until it is empty. */
    public static InteractionResult use(Mob doll, Player player, InteractionHand hand, Vec3 location) {
        boolean full = !player.getItemInHand(hand).isEmpty(), used = false;
        for (Mob mob : bound(doll)) {
            if (full && player.getItemInHand(hand).isEmpty())
                break;
            used |= player.interactOn(mob, hand, location).consumesAction();
        }
        return used ? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS;
    }

    public static boolean holds(Entity entity) {
        Long held = entity.getAttached(HELD);
        return held != null && entity.level().getGameTime() - held < 2;
    }

    private static Pose tick(ServerLevel level, Mob doll, Pose last) {
        long now = level.getGameTime();
        boolean hangs = doll.isPassenger();
        Vec3 by = doll.position().subtract(last.at);
        long turned = Math.abs(Mth.wrapDegrees(doll.getYHeadRot() - last.head)) > 0.5f ? now : last.turned;
        for (Mob mob : bound(doll)) {
            if (hangs) {
                mob.setAttached(HELD, now);
                mob.setDeltaMovement(mob.getDeltaMovement().multiply(1, 0, 1));
            }
            Vec3 step = hangs ? by : new Vec3(by.x, Math.max(by.y, 0), by.z);
            if (step.lengthSqr() > 1.0E-6 && step.length() < JUMP)
                mob.move(MoverType.SELF, step);
            if (hangs)
                mob.resetFallDistance();
            if (hangs && !mob.onGround() || now - turned < STARE)
                mob.getNavigation().stop();
            if (now - turned < STARE)
                mob.setYHeadRot(Mth.approachDegrees(mob.getYHeadRot(), doll.getYHeadRot(), 30));
        }
        return new Pose(doll.position(), doll.getYHeadRot(), turned);
    }
}
