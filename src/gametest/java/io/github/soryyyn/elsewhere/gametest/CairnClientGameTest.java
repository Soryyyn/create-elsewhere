package io.github.soryyyn.elsewhere.gametest;

import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import io.github.soryyyn.elsewhere.end.Cairn;
import io.github.soryyyn.elsewhere.end.EndLand;
import io.github.soryyyn.elsewhere.gloam.Cloning;
import io.github.soryyyn.elsewhere.registry.ElsewhereEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * A Cairn settles and keeps still while a player looks straight at it, and walks when nobody does. Hit, it runs even so. A
 * fall does it no harm. It leaves about one Cairnlight, more with Looting. Cairns appear in the Steps by themselves.
 */
public class CairnClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 150, KILLS = 120;
    private static final Vec3 PLAYER = new Vec3(0.5, Y, 8.5), CAIRN = new Vec3(0.5, Y, 0.5);

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule spawn_mobs false", "gamerule advance_time false", "time set 6000", "gamemode creative @a",
                "forceload add -24 -24 24 24", "fill -20 149 -20 20 149 20 create_elsewhere:deepturf"))
                server.runCommand(command);
            context.runOnClient(mc -> mc.gui.hud.toggle());
            keepsStill(context, server);
            runs(context, server);
            falls(context, server);
            leaves(server);
            poses(context, server);
            livesInTheSteps(context, server);
            context.runOnClient(mc -> mc.gui.hud.toggle());
        }
        if (!failures.isEmpty())
            throw new AssertionError("Cairn test failed: " + failures);
        LOGGER.info("Cairn test passed");
    }

    private void keepsStill(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        look(server, 180, 12);
        server.runOnServer(s -> summon(s, CAIRN));
        context.waitTicks(20);

        // Act
        double watched = walked(context, server);

        // Assert
        check(server.computeOnServer(s -> cairn(s).isSettled()), "looked at, it is settled");
        check(watched < 0.1, "and keeps still, also when it wants to go somewhere: " + watched + " blocks");
        context.takeScreenshot("cairn_settled");

        // Act
        look(server, 210, 12);
        context.waitTicks(50);
        context.takeScreenshot("cairn_lifted");
        double unwatched = walked(context, server);

        // Assert
        check(!server.computeOnServer(s -> cairn(s).isSettled()), "30 degrees past it, it isn't");
        check(unwatched > 2, "and walks: " + unwatched + " blocks");
    }

    private void runs(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            cairn(s).getNavigation().stop();
            cairn(s).snapTo(CAIRN);
        });
        look(server, 180, 12);
        context.waitTicks(20);

        // Act
        server.runOnServer(s -> cairn(s).hurtServer(s.overworld(), s.overworld().damageSources().playerAttack(player(s)), 1));
        double away = 0;
        for (int i = 0; i < 16; i++) {
            context.waitTicks(5);
            away = Math.max(away, server.computeOnServer(s -> cairn(s).position().distanceTo(CAIRN)));
        }

        // Assert
        check(away > 2, "hit, it runs although it is looked at: " + away + " blocks");
    }

    private void falls(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            cairn(s).setHealth(cairn(s).getMaxHealth());
            cairn(s).snapTo(CAIRN.add(0, 30, 0));
        });

        // Act
        context.waitTicks(70);

        // Assert
        check(server.computeOnServer(s -> cairn(s).onGround() && cairn(s).getHealth() == cairn(s).getMaxHealth()),
            "a fall of 30 blocks does it no harm");
        server.runCommand("kill @e[type=create_elsewhere:cairn]");
    }

    private void leaves(TestServerContext server) {
        // Act
        double plain = server.computeOnServer(s -> cairnlights(s, 0)), looting = server.computeOnServer(s -> cairnlights(s, 3));

        // Assert
        check(plain > 0.7 && plain < 1.3, "it leaves " + plain + " Cairnlights on average");
        check(looting > plain + 0.8, "and " + looting + " with Looting III");
    }

    /** Pictures of one that is lifted, one settled, one as a Gloam copy and one that dies. */
    private void poses(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        context.waitTicks(70);
        server.runOnServer(s -> {
            for (int i = 0; i < 4; i++) {
                Cairn cairn = summon(s, new Vec3(-3 + i * 2, Y, 0.5));
                cairn.setNoAi(i != 1);
                if (i == 2)
                    Cloning.markCopy(cairn);
                if (i == 3)
                    cairn.setHealth(0);
            }
            player(s).teleportTo(s.overworld(), -1, Y, 5.2, Set.of(), 180, 16, true);
        });

        // Act
        context.waitTicks(11);
        context.takeScreenshot("cairn_poses");

        // Assert
        check(server.computeOnServer(s -> cairns(s.overworld(), new AABB(BlockPos.containing(CAIRN)).inflate(20)).size() >= 3),
            "they stand there");
        server.runCommand("kill @e[type=create_elsewhere:cairn]");
    }

    private void livesInTheSteps(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos steps = server.computeOnServer(s -> {
            Pair<BlockPos, Holder<Biome>> found = s.getLevel(Level.END).findClosestBiome3d(
                biome -> biome.is(EndLand.STEPS.biome), new BlockPos(0, 64, 0), 6400, 32, 64);
            return found == null ? null : found.getFirst();
        });
        check(steps != null, "there are Steps: " + steps);
        if (steps == null)
            return;
        server.runOnServer(s -> {
            s.getLevel(Level.END).setBlockAndUpdate(steps.atY(109), Blocks.BARRIER.defaultBlockState());
            player(s).teleportTo(s.getLevel(Level.END), steps.getX() + 0.5, 110, steps.getZ() + 0.5, Set.of(), 0, 40, true);
        });
        context.waitTicks(40);

        // Act
        server.runCommand("gamerule spawn_mobs true");
        AABB round = new AABB(steps).inflate(128);
        Map<UUID, Boolean> cameInTheSteps = new HashMap<>();
        int waited = 0;
        while (waited < 600 && cameInTheSteps.size() < 6) {
            context.waitTicks(2);
            waited += 2;
            server.runOnServer(s -> cairns(s.getLevel(Level.END), round).forEach(cairn -> cameInTheSteps.computeIfAbsent(
                cairn.getUUID(), id -> s.getLevel(Level.END).getBiome(cairn.blockPosition()).is(EndLand.STEPS.biome))));
        }

        // Assert
        List<Vec3> found = server.computeOnServer(s -> cairns(s.getLevel(Level.END), round).stream().map(Entity::position).toList());
        check(found.size() >= 6, found.size() + " Cairns came to the Steps within " + waited / 20 + " seconds");
        check(!cameInTheSteps.containsValue(false), "all of them in it: " + cameInTheSteps.values());
        if (found.isEmpty())
            return;
        server.runCommand("gamemode spectator @a");
        Vec3 at = found.getFirst();
        server.runOnServer(s -> {
            int floor = s.getLevel(Level.END).getHeight(Heightmap.Types.MOTION_BLOCKING, (int) at.x - 5, (int) at.z - 5);
            player(s).teleportTo(s.getLevel(Level.END), at.x - 5, Math.max(floor, at.y) + 0.5, at.z - 5, Set.of(), -45, 12, true);
        });
        context.waitTicks(20);
        context.waitFor(mc -> mc.level != null && mc.levelRenderer.hasRenderedAllSections(), 1200);
        context.takeScreenshot("cairn_in_the_steps");
    }

    /** How far it gets in 3 seconds when it wants to go 8 blocks. */
    private static double walked(ClientGameTestContext context, TestServerContext server) {
        Vec3 from = server.computeOnServer(s -> {
            cairn(s).getNavigation().moveTo(CAIRN.x - 8, Y, CAIRN.z, 1);
            return cairn(s).position();
        });
        context.waitTicks(60);
        return server.computeOnServer(s -> cairn(s).position().distanceTo(from));
    }

    /** How many each of them leaves, killed by one who wields a sword with that much Looting. */
    private static double cairnlights(MinecraftServer server, int looting) {
        ServerLevel level = server.overworld();
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        if (looting > 0)
            sword.enchant(server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING), looting);
        Cow butcher = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
        butcher.snapTo(CAIRN);
        butcher.setItemSlot(EquipmentSlot.MAINHAND, sword);
        for (int i = 0; i < KILLS; i++)
            summon(server, CAIRN).hurtServer(level, level.damageSources().mobAttack(butcher), 1000);
        var items = level.getEntities(EntityTypes.ITEM, new AABB(BlockPos.containing(CAIRN)).inflate(6), item -> true);
        int lights = items.stream().filter(item -> item.getItem().is(ElsewhereItems.CAIRNLIGHT)).mapToInt(item -> item.getItem().getCount()).sum();
        items.forEach(Entity::discard);
        return (double) lights / KILLS;
    }

    private static Cairn summon(MinecraftServer server, Vec3 at) {
        Cairn cairn = ElsewhereEntityTypes.CAIRN.create(server.overworld(), EntitySpawnReason.COMMAND);
        cairn.snapTo(at.x, at.y, at.z, 0, 0);
        cairn.setPersistenceRequired();
        server.overworld().addFreshEntity(cairn);
        return cairn;
    }

    private static Cairn cairn(MinecraftServer server) {
        return cairns(server.overworld(), new AABB(BlockPos.containing(CAIRN)).inflate(40)).getFirst();
    }

    private static List<? extends Cairn> cairns(ServerLevel level, AABB box) {
        return level.getEntities(ElsewhereEntityTypes.CAIRN, box, Entity::isAlive);
    }

    private static void look(TestServerContext server, float yaw, float pitch) {
        server.runOnServer(s -> player(s).teleportTo(s.overworld(), PLAYER.x, PLAYER.y, PLAYER.z, Set.of(), yaw, pitch, true));
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private void check(boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
