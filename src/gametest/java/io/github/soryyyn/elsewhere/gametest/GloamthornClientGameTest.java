package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.foundation.fluid.FluidHelper;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.end.GloamthornBlock;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.gloam.GloamTank;
import io.github.soryyyn.elsewhere.registry.EndBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.slf4j.Logger;

/**
 * In the End a drop off a Gloamthorn rises into a Fluid Tank, a Basin or a Gloam Siphon's opening up to 8 blocks over it. A
 * block in the way, 9 blocks of air or the Overworld: nothing arrives. It falls off when the block under it goes, and hurts
 * who falls onto it.
 */
public class GloamthornClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 100, DROPS = 3;
    private static final BlockPos NEAR = new BlockPos(200, Y, 200), BASIN = NEAR.east(3), FAR = NEAR.east(6), TOO_FAR = NEAR.east(9),
        BLOCKED = NEAR.east(12), OVERWORLD = new BlockPos(0, Y, 0);

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            drips(context, server);
            hurts(context, server);
            breaks(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Gloamthorn test failed: " + failures);
        LOGGER.info("Gloamthorn test passed");
    }

    private void drips(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        for (String command : List.of("gamerule random_tick_speed 0", "gamemode spectator @a", "execute in minecraft:the_end run forceload add 190 190 240 210",
            "execute in minecraft:the_end run fill 190 99 190 230 99 210 create_elsewhere:spirestone",
            "forceload add -8 -8 8 8", "fill -2 99 -2 2 99 2 minecraft:stone"))
            server.runCommand(command);
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            for (BlockPos pos : List.of(NEAR, BASIN, FAR, TOO_FAR, BLOCKED))
                end.setBlockAndUpdate(pos, EndBlocks.GLOAMTHORN.defaultBlockState());
            s.overworld().setBlockAndUpdate(OVERWORLD, EndBlocks.GLOAMTHORN.defaultBlockState());
        });
        for (String command : List.of(inEnd(NEAR.above(3), "create:fluid_tank"), inEnd(BASIN.above(3), "create:basin"),
            inEnd(FAR.above(ElsewhereConfig.GLOAMTHORN_BLOCKS), "create:fluid_tank"),
            inEnd(TOO_FAR.above(ElsewhereConfig.GLOAMTHORN_BLOCKS + 1), "create:fluid_tank"),
            inEnd(BLOCKED.above(2), "minecraft:glass"), inEnd(BLOCKED.above(3), "create:fluid_tank"),
            "setblock 0 103 0 create:fluid_tank"))
            server.runCommand(command);
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.getLevel(Level.END), 202.5, Y + 0.5, 204.5,
            Set.of(), 170, -8, true));
        context.runOnClient(mc -> mc.gui.hud.toggle());
        context.waitTicks(40);

        // Act
        for (int drop = 0; drop < DROPS; drop++) {
            server.runOnServer(s -> {
                for (BlockPos pos : List.of(NEAR, BASIN, FAR, TOO_FAR, BLOCKED))
                    sweat(s.getLevel(Level.END), pos);
                sweat(s.overworld(), OVERWORLD);
            });
            context.waitTicks(GloamthornBlock.SWELL_TICKS + 6);
            context.takeScreenshot("gloamthorn_drop_" + drop);
            context.waitTicks(GloamthornBlock.riseTicks(ElsewhereConfig.GLOAMTHORN_BLOCKS));
        }

        context.runOnClient(mc -> mc.gui.hud.toggle());

        // Assert
        int all = DROPS * ElsewhereConfig.GLOAMTHORN_MB;
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            check(EndBlocks.GLOAMTHORN.defaultBlockState().isRandomlyTicking(), "it sweats by itself, on random ticks");
            check(gloam(end, NEAR.above(3)) == all, "a tank 3 blocks up has " + gloam(end, NEAR.above(3)) + " of " + all + " mB");
            check(gloam(end, BASIN.above(3)) == all, "a Basin has " + gloam(end, BASIN.above(3)) + " of " + all + " mB");
            int far = gloam(end, FAR.above(ElsewhereConfig.GLOAMTHORN_BLOCKS));
            check(far == all, "a tank as far up as a drop goes has " + far + " of " + all + " mB");
            check(gloam(end, TOO_FAR.above(ElsewhereConfig.GLOAMTHORN_BLOCKS + 1)) == 0, "one block further up nothing arrives");
            check(gloam(end, BLOCKED.above(3)) == 0, "nothing gets past a block");
            check(gloam(s.overworld(), OVERWORLD.above(3)) == 0, "in the Overworld it is dry");
        });
    }

    /** Two pigs fall as far, one onto a Gloamthorn. */
    private void hurts(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runCommand("execute in minecraft:the_end run setblock 200 100 206 create_elsewhere:gloamthorn");

        // Act
        server.runCommand("execute in minecraft:the_end run summon minecraft:pig 200.5 106 206.5");
        server.runCommand("execute in minecraft:the_end run summon minecraft:pig 206.5 106 206.5");
        context.waitTicks(30);

        // Assert
        float[] health = server.computeOnServer(s -> new float[] {health(s, 200), health(s, 206)});
        check(health[0] < health[1] - 2, "a fall onto it hurts more: " + health[0] + " and " + health[1] + " health left");
    }

    private void breaks(ClientGameTestContext context, TestServerContext server) {
        // Act
        server.runCommand("execute in minecraft:the_end run setblock 209 99 200 minecraft:air");
        context.waitTicks(5);

        // Assert
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            check(end.getBlockState(TOO_FAR).isAir(), "it falls off when the block under it goes");
            check(!end.getEntities(EntityTypes.ITEM, new AABB(TOO_FAR).inflate(4), item ->
                item.getItem().is(EndBlocks.GLOAMTHORN.asItem())).isEmpty(), "and drops itself");
        });
    }

    private static float health(MinecraftServer server, int x) {
        return server.getLevel(Level.END).getEntities(EntityTypes.PIG, new AABB(x - 2, 95, 203, x + 3, 110, 210), Entity::isAlive)
            .stream().map(LivingEntity::getHealth).findFirst().orElse(0F);
    }

    private static void sweat(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        state.randomTick(level, pos, level.getRandom());
    }

    private static String inEnd(BlockPos pos, String block) {
        return "execute in minecraft:the_end run setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block;
    }

    private static int gloam(Level level, BlockPos pos) {
        FluidInventory tank = FluidHelper.getFluidInventory(level, pos, Direction.DOWN);
        int droplets = 0;
        for (int slot = 0; tank != null && slot < tank.size(); slot++)
            if (tank.getStack(slot).getFluid().isSame(ElsewhereFluids.GLOAM))
                droplets += tank.getStack(slot).getAmount();
        return droplets / GloamTank.MB;
    }

    private void check(boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
