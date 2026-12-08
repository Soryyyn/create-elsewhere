package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.logistics.depot.DepotBehaviour;
import com.zurrtum.create.content.logistics.depot.EjectorBlockEntity;
import io.github.soryyyn.sticky.rebound.SlimeRebounderBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The Slime Rebounder: a Weighted Ejector throws items at a rebounder, which throws them on to the next one (one block
 * away, the shortest throw) and that one onto a depot. A belt can't feed a rebounder. A pig and the player dropped onto
 * a rebounder only land softly; thrown at it by an ejector, they bounce on to its target.
 */
public class RebounderClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final BlockPos EJECTOR = new BlockPos(0, Y1, 0);
    private static final BlockPos FIRST = new BlockPos(4, Y1, 0);
    private static final BlockPos SECOND = new BlockPos(5, Y1, 0);
    private static final BlockPos DEPOT = new BlockPos(10, Y1, 0);
    private static final BlockPos BELT_FED = new BlockPos(0, Y1, -4);
    private static final BlockPos PIG_EJECTOR = new BlockPos(-4, Y1, 5);
    private static final BlockPos PIG_PAD = new BlockPos(0, Y1, 5);
    private static final BlockPos PIG_LANDING = new BlockPos(5, Y1, 5);
    private static final BlockPos PLAYER_EJECTOR = new BlockPos(-4, Y1, 9);
    private static final BlockPos PLAYER_PAD = new BlockPos(0, Y1, 9);
    private static final int THROW = 5;

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            context.runOnClient(mc -> {
                if (!mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
            for (String command : scene())
                server.runCommand(command);
            context.waitTicks(10);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                if (level.getBlockEntity(EJECTOR) instanceof EjectorBlockEntity ejector)
                    ejector.setTarget(FIRST.getX() - EJECTOR.getX(), 0);
                else
                    check(false, "no ejector");
                for (BlockPos at : List.of(PIG_EJECTOR, PLAYER_EJECTOR))
                    if (level.getBlockEntity(at) instanceof EjectorBlockEntity ejector)
                        ejector.setTarget(PIG_PAD.getX() - PIG_EJECTOR.getX(), 0);
                    else
                        check(false, "no ejector at " + at);
                target(level, FIRST, SECOND.getX() - FIRST.getX());
                target(level, SECOND, DEPOT.getX() - SECOND.getX());
                target(level, BELT_FED, THROW);
                target(level, PIG_PAD, THROW);
                target(level, PLAYER_PAD, THROW);
            });
            context.waitTicks(5);
            server.runOnServer(s -> {
                SlimeRebounderBlockEntity first = rebounder(s.overworld(), FIRST);
                check(first != null && first.getLauncher() != null && SECOND.equals(first.getTargetPosition()),
                    "the first rebounder aims at the second: " + (first == null ? null : first.getTargetPosition()));
            });

            // items: ejector -> rebounder -> rebounder one block on -> depot
            server.runOnServer(s -> {
                DepotBehaviour ejectorPlate = BlockEntityBehaviour.get(s.overworld(), EJECTOR, DepotBehaviour.TYPE);
                check(ejectorPlate != null, "the ejector has its plate");
                if (ejectorPlate != null) {
                    ejectorPlate.setCenteredHeldItem(new TransportedItemStack(new ItemStack(Items.IRON_INGOT, 4)));
                    ejectorPlate.blockEntity.notifyUpdate();
                }
            });
            shot(context, server, "rebounder_row", new Vec3(5, Y1 + 3, 7), Vec3.atCenterOf(FIRST));
            waitUntil(context, server, s -> held(s, DEPOT).is(Items.IRON_INGOT) && held(s, DEPOT).getCount() == 4, 300,
                "the iron bounced over two rebounders onto the depot");
            server.runOnServer(s -> {
                List<ItemEntity> dropped = s.overworld().getEntitiesOfClass(ItemEntity.class,
                    new AABB(EJECTOR).expandTowards(12, 3, 0).inflate(2), e -> e.isAlive() && e.getItem().is(Items.IRON_INGOT));
                check(dropped.isEmpty(), "no iron dropped on the way: " + dropped.size());
            });

            // a belt running into a rebounder can't feed it
            context.waitTicks(60);
            server.runOnServer(s -> {
                SlimeRebounderBlockEntity fed = rebounder(s.overworld(), BELT_FED);
                DirectBeltInputBehaviour input = BlockEntityBehaviour.get(s.overworld(), BELT_FED,
                    DirectBeltInputBehaviour.TYPE);
                check(fed != null && input != null && !input.canInsertFromSide(Direction.EAST),
                    "belts, funnels and chutes can't insert into a rebounder");
            });

            // a pig dropped onto a rebounder only lands softly; thrown at it by an ejector, it bounces on, onto one
            // without a target, where it stays
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                Pig pig = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
                if (pig != null) {
                    pig.snapTo(PIG_PAD.getX() + 0.5, PIG_PAD.getY() + 5, PIG_PAD.getZ() + 0.5, 0, 0);
                    level.addFreshEntity(pig);
                }
            });
            waitUntil(context, server, s -> pig(s) != null && pig(s).onGround(), 100, "the dropped pig landed");
            context.waitTicks(30);
            server.runOnServer(s -> {
                Pig pig = pig(s);
                check(pig != null && pig.blockPosition().below().equals(PIG_PAD), "the dropped pig stays on the rebounder: "
                    + (pig == null ? null : pig.blockPosition()));
                check(pig != null && pig.getHealth() == pig.getMaxHealth(), "the dropped pig took no fall damage on slime: "
                    + (pig == null ? null : pig.getHealth()));
                // dropped onto the ejector: Create's ejector fires when something moves on it
                if (pig != null)
                    pig.teleportTo(PIG_EJECTOR.getX() + 0.5, PIG_EJECTOR.getY() + 2, PIG_EJECTOR.getZ() + 0.5);
            });
            waitUntil(context, server, s -> {
                Pig pig = pig(s);
                return pig != null && pig.onGround() && pig.blockPosition().below().equals(PIG_LANDING);
            }, 300, "the pig the ejector threw at the rebounder bounced on, onto the next one");
            server.runOnServer(s -> {
                Pig pig = pig(s);
                check(pig != null && pig.getHealth() == pig.getMaxHealth(), "the thrown pig took no fall damage on slime: "
                    + (pig == null ? null : pig.getHealth()));
            });

            // the same for the player (thrown on the client, where players move)
            server.runCommand("gamemode survival @a");
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
                player.teleportTo(s.overworld(), PLAYER_PAD.getX() + 0.5, PLAYER_PAD.getY() + 6, PLAYER_PAD.getZ() + 0.5,
                    Set.of(), -90, 30, true);
            });
            waitUntil(context, server, s -> player(s).onGround() && player(s).getY() < PLAYER_PAD.getY() + 1.5, 100,
                "the dropped player landed");
            context.waitTicks(30);
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                check(player.blockPosition().below().equals(PLAYER_PAD), "the dropped player stays on the rebounder: "
                    + player.blockPosition());
                check(player.getHealth() == player.getMaxHealth(), "the dropped player took no fall damage on slime: "
                    + player.getHealth());
                player.teleportTo(s.overworld(), PLAYER_EJECTOR.getX() + 0.5, PLAYER_EJECTOR.getY() + 1,
                    PLAYER_EJECTOR.getZ() + 0.5, Set.of(), -90, 30, true);
            });
            waitUntil(context, server, s -> player(s).getX() > PLAYER_PAD.getX() + THROW - 1.5 && player(s).onGround(),
                300, "the player the ejector threw at the rebounder bounced on, east");
            server.runCommand("gamemode creative @a");
            shot(context, server, "rebounder_close", new Vec3(2.5, Y1 + 1.5, 2.5), Vec3.atCenterOf(FIRST));
        }
        if (!failures.isEmpty())
            throw new AssertionError("Rebounder test failed: " + failures);
        LOGGER.info("Rebounder test passed");
    }

    private static List<String> scene() {
        return List.of(
            "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
            "gamerule spawn_mobs false", "gamemode creative @a",
            "fill -4 " + Y + " -8 18 " + Y + " 12 minecraft:smooth_stone",
            "fill -4 " + Y1 + " -8 18 " + (Y + 12) + " 12 minecraft:air",
            "kill @e[type=!player]",
            // an ejector facing east takes its shaft from the side
            setblock(EJECTOR.north(), "create:creative_motor[facing=south]"),
            setblock(EJECTOR, "create:weighted_ejector[facing=east]"),
            setblock(FIRST, "create_sticky:slime_rebounder[facing=east]"),
            setblock(SECOND, "create_sticky:slime_rebounder[facing=east]"),
            setblock(DEPOT, "create:depot"),
            setblock(BELT_FED, "create_sticky:slime_rebounder[facing=east]"),
            setblock(PIG_EJECTOR.north(), "create:creative_motor[facing=south]"),
            setblock(PIG_EJECTOR, "create:weighted_ejector[facing=east]"),
            setblock(PIG_PAD, "create_sticky:slime_rebounder[facing=east]"),
            setblock(PIG_LANDING, "create_sticky:slime_rebounder[facing=east]"),
            setblock(PLAYER_EJECTOR.north(), "create:creative_motor[facing=south]"),
            setblock(PLAYER_EJECTOR, "create:weighted_ejector[facing=east]"),
            setblock(PLAYER_PAD, "create_sticky:slime_rebounder[facing=east]"));
    }

    private static String setblock(BlockPos pos, String block) {
        return "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block;
    }

    private void target(ServerLevel level, BlockPos pos, int horizontal) {
        SlimeRebounderBlockEntity rebounder = rebounder(level, pos);
        if (rebounder == null) {
            check(false, "no rebounder at " + pos);
            return;
        }
        rebounder.setTarget(horizontal, 0, Direction.EAST);
    }

    private static SlimeRebounderBlockEntity rebounder(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof SlimeRebounderBlockEntity rebounder ? rebounder : null;
    }

    private static ItemStack held(MinecraftServer server, BlockPos pos) {
        DepotBehaviour depot = BlockEntityBehaviour.get(server.overworld(), pos, DepotBehaviour.TYPE);
        return depot == null ? ItemStack.EMPTY : depot.getHeldItemStack();
    }

    private static Pig pig(MinecraftServer server) {
        return server.overworld().getEntitiesOfClass(Pig.class, new AABB(PIG_PAD).inflate(12)).stream().findFirst().orElse(null);
    }

    private void check(boolean ok, String what) {
        if (ok) {
            LOGGER.info("Rebounder test: {} ok", what);
        } else {
            LOGGER.error("Rebounder test: {} FAILED", what);
            failures.add(what);
        }
    }

    private void waitUntil(ClientGameTestContext context, TestServerContext server,
        Function<MinecraftServer, Boolean> condition, int maxTicks, String what) {
        for (int waited = 0; waited <= maxTicks; waited += 2) {
            if (server.computeOnServer(condition::apply)) {
                check(true, what + " (" + waited + " ticks)");
                return;
            }
            context.waitTicks(2);
        }
        check(false, what + " (not within " + maxTicks + " ticks)");
    }

    private static void shot(ClientGameTestContext context, TestServerContext server, String name, Vec3 feet,
        Vec3 target) {
        server.runOnServer(s -> look(player(s), feet, target));
        context.waitTicks(30);
        context.takeScreenshot(name);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static void look(ServerPlayer player, Vec3 feet, Vec3 target) {
        Vec3 eye = feet.add(0, player.getEyeHeight(), 0);
        Vec3 d = target.subtract(eye);
        float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
        float pitch = (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(player.level(), feet.x, feet.y, feet.z, Set.of(), yaw, pitch, true);
    }
}
