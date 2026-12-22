package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllHandle;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.glue.SuperGlueEntity;
import com.zurrtum.create.content.contraptions.pulley.PulleyBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.infrastructure.packet.c2s.SuperGlueSelectionPacket;
import io.github.soryyyn.elsewhere.depths.Crystal;
import io.github.soryyyn.elsewhere.depths.CrystalRopeItem;
import io.github.soryyyn.elsewhere.depths.Swing;
import io.github.soryyyn.elsewhere.depths.pressure.AbyssalGlue;
import io.github.soryyyn.elsewhere.depths.weather.Comet;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/** A gondola on its way down: it swings, and the pressure takes what isn't in Abyssal Glue. */
public class GondolaClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos PLAIN = new BlockPos(500, 40, 0), ABYSSAL = new BlockPos(500, 40, 24);
    private static final int BLOCKS = 25 + 16;
    /** Where the player stood on it while it swung. */
    private double highest, lowest, furthest;

    private final List<String> failures = new ArrayList<>();

    private record Hangs(double x, double y, double z, int blocks) {
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false", "gamemode creative @a"))
                server.runCommand(command);
            dive(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Gondola test failed: " + failures);
    }

    private void dive(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            for (BlockPos pulley : List.of(PLAIN, ABYSSAL))
                build(end, pulley);
            player.teleportTo(end, ABYSSAL.getX() + 2.5, ABYSSAL.getY() - 3, ABYSSAL.getZ() + 0.5, Set.of(), 90, 10, true);
        });
        context.waitTicks(20);
        server.runOnServer(s -> {
            glue(s.getPlayerList().getPlayers().getFirst(), PLAIN, AllItems.SUPER_GLUE);
            glue(s.getPlayerList().getPlayers().getFirst(), ABYSSAL, ElsewhereItems.ABYSSAL_GLUE);
        });
        check(server.computeOnServer(s -> glue(s.getLevel(Level.END), ABYSSAL).stream().allMatch(AbyssalGlue::is)), "Abyssal Glue leaves Abyssal Glue");
        check(server.computeOnServer(s -> glue(s.getLevel(Level.END), PLAIN).stream().noneMatch(AbyssalGlue::is)), "Super Glue leaves Super Glue");
        check(context.computeOnClient(mc -> mc.level.getEntitiesOfClass(SuperGlueEntity.class, new AABB(ABYSSAL).inflate(8)).stream().allMatch(AbyssalGlue::is)),
            "the client knows which glue it is");
        context.waitTicks(40);

        // Act
        server.runOnServer(s -> {
            turn(s.getLevel(Level.END), PLAIN, -256);
            turn(s.getLevel(Level.END), ABYSSAL, -256);
        });
        double most = 0, apart = 0, near = 0;
        int whole = 0;
        for (int i = 0; i < 400; i++) {
            context.waitTicks(1);
            Hangs there = server.computeOnServer(s -> hangs(s.getLevel(Level.END), ABYSSAL)), here = context.computeOnClient(mc -> hangs(mc.level, ABYSSAL));
            if (there == null || here == null)
                continue;
            double off = Math.hypot(there.x - ABYSSAL.getX(), there.z - ABYSSAL.getZ());
            most = Math.max(most, off);
            apart = Math.max(apart, Math.hypot(there.x - here.x, there.z - here.z));
            whole = there.blocks;
            if (there.y > 20)
                near = Math.max(near, off);
            if (i == 160)
                context.takeScreenshot(TestScreenshotOptions.of("gondola_down").disableCounterPrefix());
            if (there.y < -100)
                break;
        }
        server.runOnServer(s -> {
            turn(s.getLevel(Level.END), PLAIN, -16);
            turn(s.getLevel(Level.END), ABYSSAL, -16);
        });
        context.waitTicks(500);

        // Assert
        Hangs plain = server.computeOnServer(s -> hangs(s.getLevel(Level.END), PLAIN)), abyssal = server.computeOnServer(s -> hangs(s.getLevel(Level.END), ABYSSAL));
        LOGGER.info("GONDOLA plain {}, abyssal {}, swings up to {}, client off by {}", plain, abyssal, most, apart);
        check(plain != null && abyssal != null, "both still hang there");
        if (plain == null || abyssal == null)
            return;
        check(near < 0.1, "it doesn't swing near the pulley: " + near);
        check(whole == BLOCKS && abyssal.blocks == BLOCKS, "all of it holds in Abyssal Glue: " + abyssal);
        check(plain.blocks <= BLOCKS - 2 && plain.blocks > 0, "the pressure takes blocks in Super Glue: " + plain);
        check(context.computeOnClient(mc -> hangs(mc.level, PLAIN)).blocks == plain.blocks, "the client sees them gone");
        check(most > 0.4 && most < 2, "it swings by some blocks: " + most);
        check(apart < 0.3, "server and client agree where it hangs: " + apart);
        double beside = context.computeOnClient(mc -> {
            Hangs here = hangs(mc.level, ABYSSAL);
            return Math.hypot(mc.player.getX() - here.x - 0.5, mc.player.getZ() - here.z - 0.5);
        });
        double over = context.computeOnClient(mc -> mc.player.getY() - hangs(mc.level, ABYSSAL).y);
        check(beside < 3.2 && over > 0 && over < 1.6, "who stands on it is carried along: " + beside + " beside it, " + over + " over it");
        context.takeScreenshot(TestScreenshotOptions.of("gondola_deep").disableCounterPrefix());

        // Act
        server.runOnServer(s -> {
            turn(s.getLevel(Level.END), PLAIN, 256);
            turn(s.getLevel(Level.END), ABYSSAL, 256);
        });
        for (int i = 0; i < 400 && server.computeOnServer(s -> hangs(s.getLevel(Level.END), ABYSSAL)).y < -50; i++)
            context.waitTicks(1);
        comet(context, server);
        server.runOnServer(s -> turn(s.getLevel(Level.END), ABYSSAL, 256));
        for (int i = 0; i < 600 && server.computeOnServer(s -> hangs(s.getLevel(Level.END), ABYSSAL)) != null; i++)
            context.waitTicks(1);
        context.waitTicks(5);

        // Assert
        check(server.computeOnServer(s -> !s.getLevel(Level.END).getBlockState(ABYSSAL.offset(2, -1, 2)).isAir()), "it is put down under the pulley");
        check(server.computeOnServer(s -> glue(s.getLevel(Level.END), ABYSSAL).size() == 1 && glue(s.getLevel(Level.END), ABYSSAL).stream().allMatch(AbyssalGlue::is)),
            "its glue is Abyssal Glue again");
    }

    /** The largest there is, meant for who stands on a gondola. */
    private void comet(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runCommand("gamemode survival @a");
        server.runOnServer(s -> {
            turn(s.getLevel(Level.END), ABYSSAL, 16);
            s.getPlayerList().getPlayers().getFirst().setHealth(20);
        });
        context.waitTicks(20);
        double calm = swings(context, server, 60);

        // Act
        server.runOnServer(s -> {
            ServerPlayer stands = s.getPlayerList().getPlayers().getFirst();
            Comet.fall(s.getLevel(Level.END), Crystal.PELAGITE, Comet.LARGEST, stands.position(), 150, stands, true);
        });
        server.runOnServer(s -> Swing.shake(s.getLevel(Level.END), hangs(s.getLevel(Level.END), ABYSSAL).y, 0.45f));
        int waited = 0;
        while (waited++ < 300 && server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getHealth()) == 20)
            context.waitTicks(1);
        highest = furthest = 0;
        lowest = 9;
        double knocked = swings(context, server, 120);

        // Assert
        float health = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getHealth());
        LOGGER.info("GONDOLA hit after {} ticks, {} health left, swings by up to {} a tick before and {} after", waited, health, calm, knocked);
        check(health < 20 && health > 2, "a comet hurts who stands on it: " + health);
        check(knocked > calm * 3, "and makes it swing: " + calm + ", " + knocked);
        check(server.computeOnServer(s -> hangs(s.getLevel(Level.END), ABYSSAL)).blocks == BLOCKS, "but takes none of its blocks");
        check(highest < 1.3 && lowest > 0.7 && furthest < 2, "and throws nobody off: " + lowest + " to " + highest + " over it, " + furthest + " beside it");
        server.runCommand("gamemode creative @a");
    }

    /** The furthest it moves to the side within one tick, out of so many. */
    private double swings(ClientGameTestContext context, TestServerContext server, int ticks) {
        double before = Double.NaN, most = 0;
        for (int i = 0; i < ticks; i++) {
            context.waitTicks(1);
            double x = server.computeOnServer(s -> hangs(s.getLevel(Level.END), ABYSSAL)).x;
            Vec3 stands = context.computeOnClient(mc -> {
                Hangs here = hangs(mc.level, ABYSSAL);
                return mc.player.position().subtract(here.x + 0.5, here.y, here.z + 0.5);
            });
            highest = Math.max(highest, stands.y);
            lowest = Math.min(lowest, stands.y);
            furthest = Math.max(furthest, Math.max(Math.abs(stands.x), Math.abs(stands.z)));
            if (i > 0)
                most = Math.max(most, Math.abs(x - before));
            before = x;
        }
        return most;
    }

    private static void build(ServerLevel end, BlockPos pulley) {
        Block planks = Blocks.SPRUCE_PLANKS, fence = Blocks.SPRUCE_FENCE;
        for (int u = -2; u <= 2; u++)
            for (int v = -2; v <= 2; v++) {
                end.setBlockAndUpdate(pulley.offset(u, -4, v), planks.defaultBlockState());
                if (Math.abs(u) == 2 || Math.abs(v) == 2)
                    end.setBlockAndUpdate(pulley.offset(u, -3, v), Block.updateFromNeighbourShapes(fence.defaultBlockState(), end, pulley.offset(u, -3, v)));
            }
        end.setBlockAndUpdate(pulley, block("create:rope_pulley").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
        ((CrystalRopeItem.Holder) end.getBlockEntity(pulley)).create_elsewhere$rope(new ItemStack(DepthsItems.PELAGITE_ROPE));
    }

    private static void glue(ServerPlayer player, BlockPos pulley, Item glue) {
        ItemStack before = player.getMainHandItem();
        ServerLevel end = player.level();
        BlockPos from = pulley.offset(-2, -4, -2), to = pulley.offset(2, -3, 2);
        player.teleportTo(end, to.getX() + 0.5, to.getY() + 1, to.getZ() + 0.5, Set.of(), 90, 10, true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(glue));
        AllHandle.onSuperGlueSelection(player.connection, new SuperGlueSelectionPacket(from, to));
        player.setItemInHand(InteractionHand.MAIN_HAND, before);
        player.teleportTo(end, ABYSSAL.getX() + 1.5, ABYSSAL.getY() - 3, ABYSSAL.getZ() + 0.5, Set.of(), 90, 10, true);
    }

    private static List<SuperGlueEntity> glue(ServerLevel end, BlockPos pulley) {
        return end.getEntitiesOfClass(SuperGlueEntity.class, new AABB(pulley).inflate(8));
    }

    private static void turn(ServerLevel end, BlockPos pulley, int rpm) {
        BlockPos motor = pulley.east();
        if (!end.getBlockState(motor).is(block("create:creative_motor")))
            end.setBlockAndUpdate(motor, block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        ((CreativeMotorBlockEntity) end.getBlockEntity(motor)).generatedSpeed.setValue(rpm);
    }

    private static Hangs hangs(Level level, BlockPos pulley) {
        if (!(level.getBlockEntity(pulley) instanceof PulleyBlockEntity rope))
            return null;
        Entity entity = rope.getAttachedContraption();
        if (!(entity instanceof AbstractContraptionEntity gondola) || gondola.isRemoved())
            return null;
        int blocks = (int) gondola.getContraption().getBlocks().values().stream().filter(block -> !block.state().isAir()).count();
        return new Hangs(gondola.getX(), gondola.getY(), gondola.getZ(), blocks);
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
    }

    private void check(boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
