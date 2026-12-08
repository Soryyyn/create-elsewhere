package io.github.soryyyn.sticky.client.soles;

import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import io.github.soryyyn.sticky.soles.StickySoles;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Sticky Soles on the client, where the player moves: standing still on a contraption, you stay on the spot under your
 * feet (and turn with it) however it moves; walking moves the spot with you; jumping or walking off lets go until you
 * land on it again.
 */
public final class StickySolesClient {
    private static @Nullable AbstractContraptionEntity on;
    private static Vec3 spot = Vec3.ZERO;
    private static float heading;
    /** Off the contraption since walking or jumping: not pulled back until standing on it again. */
    private static boolean letGo;
    /** The contraption the last coat was used for, so getting back on the same one is free. */
    private static int paidFor = -1;

    private StickySolesClient() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(StickySolesClient::tick);
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            int rides = StickySoles.rides(stack);
            if (rides > 0) {
                lines.add(Component.translatable("create_sticky.sticky_soles", rides).withStyle(ChatFormatting.GOLD));
                lines.add(Component.translatable("create_sticky.sticky_soles.tooltip").withStyle(ChatFormatting.GRAY));
            }
        });
    }

    /** The contraption {@code player} is stuck to, if any (for tests). */
    public static @Nullable AbstractContraptionEntity stuckTo() {
        return on;
    }

    private static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.isPaused())
            return;
        if (StickySoles.rides(player.getItemBySlot(EquipmentSlot.FEET)) <= 0 || player.isSpectator()
            || player.getAbilities().flying || player.isPassenger()) {
            on = null;
            return;
        }
        if (on != null && (!on.isAlive() || on.level() != player.level()))
            on = null;
        AbstractContraptionEntity under = standingOn(player);
        if (on == null || under != null && under != on) {
            if (under == null)
                return;
            stick(player, under);
            return;
        }
        boolean moving = player.input.getMoveVector().lengthSquared() > 0 || player.input.keyPresses.jump();
        if (moving) {
            if (under == on) {
                spot = on.toLocalVector(player.position(), 1);
                letGo = false;
            } else
                letGo = true;
            turnWith(player);
            return;
        }
        if (letGo)
            return;
        Vec3 target = on.toGlobalVector(spot, 1);
        if (target.distanceToSqr(player.position()) > 16) {
            on = null;
            return;
        }
        player.setPos(target);
        player.setDeltaMovement(Vec3.ZERO);
        player.setOnGround(true);
        turnWith(player);
    }

    private static void stick(LocalPlayer player, AbstractContraptionEntity contraption) {
        on = contraption;
        spot = contraption.toLocalVector(player.position(), 1);
        heading = heading(contraption);
        letGo = false;
        if (contraption.getId() != paidFor) {
            paidFor = contraption.getId();
            ClientPlayNetworking.send(new StickySoles.Ride(contraption.getId()));
        }
    }

    /** Turns the player's view as the contraption turns. */
    private static void turnWith(LocalPlayer player) {
        float now = heading(on);
        float turn = Mth.wrapDegrees(now - heading);
        heading = now;
        if (turn != 0) {
            player.setYRot(player.getYRot() + turn);
            player.yRotO += turn;
        }
    }

    /** Which way the contraption's local north points in the world, as a yaw. */
    private static float heading(AbstractContraptionEntity contraption) {
        Vec3 a = contraption.toGlobalVector(spot, 1);
        Vec3 b = contraption.toGlobalVector(spot.add(0, 0, 1), 1);
        return (float) (Mth.atan2(b.z - a.z, b.x - a.x) * Mth.RAD_TO_DEG);
    }

    /** The contraption with a solid block under {@code player}'s feet, if any. */
    private static @Nullable AbstractContraptionEntity standingOn(LocalPlayer player) {
        for (AbstractContraptionEntity contraption : player.level().getEntitiesOfClass(AbstractContraptionEntity.class,
            player.getBoundingBox().inflate(2))) {
            if (contraption.getContraption() == null)
                continue;
            Vec3 feet = contraption.toLocalVector(player.position().add(0, -0.2, 0), 1);
            BlockPos pos = BlockPos.containing(feet);
            StructureTemplate.StructureBlockInfo block = contraption.getContraption().getBlocks().get(pos);
            if (block != null && !block.state().getCollisionShape(EmptyBlockGetter.INSTANCE, pos).isEmpty())
                return contraption;
        }
        return null;
    }
}
