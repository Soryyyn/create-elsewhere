package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.api.boiler.BoilerHeater;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import io.github.soryyyn.sticky.heat.HeatPipeBlock;
import io.github.soryyyn.sticky.heat.HeatPipeBlockEntity;
import io.github.soryyyn.sticky.heat.HeatPipeSide;
import io.github.soryyyn.sticky.heat.HeatSummary;
import io.github.soryyyn.sticky.magma.MagmaBurnerBlockEntity;
import io.github.soryyyn.sticky.magma.MagmaBurnerMode;
import io.github.soryyyn.sticky.registry.StickyBlocks;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Heat Pipes: a lit Magma Burner on a pipe heats up to 4 basins and boilers sitting on the pipes; one target more
 * overloads the network (all cold, the burner pauses and keeps its fuel), a second burner carries it again; the network
 * is as hot as its coldest lit burner; a dispersing or unfed burner doesn't count; a broken pipe splits it in two.
 */
public class HeatClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    /** The first burner, on the west end of a pipe running east. */
    private static final BlockPos B1 = pipe(0).above();
    /** The second burner, on the sixth pipe. */
    private static final BlockPos B2 = pipe(6).above();
    /** A burner without fuel, on the last pipe. */
    private static final BlockPos COLD = pipe(7).above();
    /** A burner beside the third pipe: not on the network, burners join only the pipe they stand on. */
    private static final BlockPos SIDE = new BlockPos(3, Y1, 1);
    /** The boiler: a fluid tank on the fifth pipe. */
    private static final BlockPos TANK = pipe(5).above();

    private final List<String> failures = new ArrayList<>();

    private static BlockPos pipe(int x) {
        return new BlockPos(x, Y1, 0);
    }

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
            for (String command : List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
                "gamemode survival @a",
                "fill -6 " + Y + " -6 12 " + Y + " 8 minecraft:smooth_stone",
                "fill -6 " + Y1 + " -6 12 " + (Y + 10) + " 8 minecraft:air",
                "tp @a 3 " + Y1 + " 6"))
                server.runCommand(command);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                level.setBlock(B1, StickyBlocks.MAGMA_BURNER.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(COLD, StickyBlocks.MAGMA_BURNER.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(SIDE, StickyBlocks.MAGMA_BURNER.defaultBlockState(), Block.UPDATE_ALL);
                for (int x = 0; x <= 7; x++)
                    placePipe(level, pipe(x));
                for (int x = 1; x <= 4; x++)
                    level.setBlock(pipe(x).above(), com.zurrtum.create.AllBlocks.BASIN.defaultBlockState(),
                        Block.UPDATE_ALL);
            });
            context.waitTicks(5);

            // shaped by what is around: joined along the line, a plate under each basin
            server.runOnServer(s -> {
                var first = s.overworld().getBlockState(pipe(0));
                check(first.getValue(HeatPipeBlock.UP) == HeatPipeSide.RIM
                    && first.getValue(HeatPipeBlock.EAST) == HeatPipeSide.PIPE
                    && first.getValue(HeatPipeBlock.WEST) == HeatPipeSide.NONE,
                    "the first pipe opens up into the burner on it and joins the next: " + first);
                var state = s.overworld().getBlockState(pipe(1));
                check(state.getValue(HeatPipeBlock.WEST) == HeatPipeSide.PIPE
                    && state.getValue(HeatPipeBlock.EAST) == HeatPipeSide.PIPE
                    && state.getValue(HeatPipeBlock.UP) == HeatPipeSide.TARGET
                    && state.getValue(HeatPipeBlock.DOWN) == HeatPipeSide.NONE,
                    "the next one joins pipes both ways and opens under its basin: " + state);
                check(s.overworld().getBlockState(pipe(3)).getValue(HeatPipeBlock.SOUTH) == HeatPipeSide.NONE,
                    "a burner beside a pipe isn't joined");
                // no fuel yet: cold, 4 targets, no burner
                check(summary(s, 1).equals(new HeatSummary(0, 4, HeatLevel.NONE)), "unlit: cold, load 4: "
                    + summary(s, 1));
                check(pipeHeat(s, 1) == HeatLevel.NONE && basinHeat(s, 1) == HeatLevel.NONE, "no heat yet");
            });

            // one lit burner heats all 4 basins
            server.runOnServer(s -> use(s, B1, new ItemStack(Items.COAL_BLOCK)));
            context.waitTicks(3);
            int[] burn = new int[1];
            server.runOnServer(s -> {
                check(summary(s, 3).equals(new HeatSummary(1, 4, HeatLevel.KINDLED)), "lit: Heat 4 / 4, kindled: "
                    + summary(s, 3));
                for (int x = 1; x <= 4; x++)
                    check(basinHeat(s, x) == HeatLevel.KINDLED, "basin " + x + " is heated through the pipe");
                check(heat(s, B1) == HeatLevel.KINDLED, "the burner is kindled");
                burn[0] = burner(s, B1).burn();
            });
            context.waitTicks(20);
            server.runOnServer(s -> check(burner(s, B1).burn() <= burn[0] - 18, "it burns its usual time: "
                + burn[0] + " -> " + burner(s, B1).burn()));

            // a boiler on the fifth pipe: 5 targets for one burner, overloaded
            server.runOnServer(s -> s.overworld().setBlock(TANK, com.zurrtum.create.AllBlocks.FLUID_TANK
                .defaultBlockState(), Block.UPDATE_ALL));
            context.waitTicks(3);
            server.runOnServer(s -> {
                check(summary(s, 1).overloaded() && summary(s, 1).load() == 5, "5 targets overload one burner: "
                    + summary(s, 1));
                check(pipeHeat(s, 1) == HeatLevel.NONE && basinHeat(s, 2) == HeatLevel.NONE,
                    "overloaded: the whole network is cold");
                check(heat(s, B1) == HeatLevel.SMOULDERING, "the burner smoulders: " + heat(s, B1));
                burn[0] = burner(s, B1).burn();
            });
            context.waitTicks(20);
            server.runOnServer(s -> {
                check(burner(s, B1).burn() == burn[0], "overloaded, it keeps its fuel: " + burn[0] + " -> "
                    + burner(s, B1).burn());
                check(use(s, B1, new ItemStack(Items.COAL)).consumesAction()
                    && burner(s, B1).burn() > burn[0], "and still takes fuel");
            });

            // a second burner beside the pipes: room for 8
            server.runOnServer(s -> {
                s.overworld().setBlock(B2, StickyBlocks.MAGMA_BURNER.defaultBlockState(), Block.UPDATE_ALL);
                use(s, B2, new ItemStack(Items.COAL_BLOCK));
            });
            context.waitTicks(3);
            server.runOnServer(s -> {
                check(summary(s, 6).equals(new HeatSummary(2, 5, HeatLevel.KINDLED)) && !summary(s, 6).overloaded(),
                    "two burners: Heat 5 / 8: " + summary(s, 6));
                check(basinHeat(s, 4) == HeatLevel.KINDLED, "heated again");
                check(BoilerHeater.findHeat(s.overworld(), pipe(5), s.overworld().getBlockState(pipe(5))) == 1,
                    "the boiler on the pipe is heated");
                check(burner(s, COLD).network() != null && burner(s, COLD).heatLevel() == HeatLevel.SMOULDERING,
                    "the unfed burner is on it but gives nothing");
                check(burner(s, SIDE).network() == null, "the burner beside the pipes is on no network");
            });

            // the network is as hot as its coldest lit burner
            server.runOnServer(s -> use(s, B1, new ItemStack(StickyItems.MAGMA_BRULEE)));
            context.waitTicks(3);
            server.runOnServer(s -> check(pipeHeat(s, 2) == HeatLevel.KINDLED && heat(s, B1) == HeatLevel.KINDLED,
                "one superheated burner of two: still only kindled"));
            server.runOnServer(s -> use(s, B2, new ItemStack(StickyItems.MAGMA_BRULEE)));
            context.waitTicks(3);
            server.runOnServer(s -> {
                check(pipeHeat(s, 2) == HeatLevel.SEETHING && basinHeat(s, 3) == HeatLevel.SEETHING,
                    "both superheated: the basins are superheated");
                check(BoilerHeater.findHeat(s.overworld(), pipe(5), s.overworld().getBlockState(pipe(5))) == 2,
                    "and the boiler gets superheat");
            });

            // a dispersing burner doesn't count: one burner for 5 targets again
            server.runOnServer(s -> burner(s, B2).setMode(MagmaBurnerMode.DISPERSE));
            context.waitTicks(3);
            server.runOnServer(s -> check(summary(s, 1).overloaded() && pipeHeat(s, 1) == HeatLevel.NONE,
                "a dispersing burner leaves the network overloaded: " + summary(s, 1)));
            server.runOnServer(s -> burner(s, B2).setMode(MagmaBurnerMode.HEAT));
            context.waitTicks(3);
            server.runOnServer(s -> check(pipeHeat(s, 1) == HeatLevel.SEETHING, "heating again it carries it again"));

            // a broken pipe splits it: the first burner and one basin, the second burner and the rest
            server.runOnServer(s -> s.overworld().removeBlock(pipe(2), false));
            context.waitTicks(3);
            server.runOnServer(s -> {
                // joined to the burner and its basin, it turns up as an elbow: closed towards the gap
                check(s.overworld().getBlockState(pipe(1)).getValue(HeatPipeBlock.EAST) == HeatPipeSide.NONE,
                    "the pipe beside the gap ends there");
                check(summary(s, 1).equals(new HeatSummary(1, 1, HeatLevel.SEETHING)), "west: Heat 1 / 4: "
                    + summary(s, 1));
                check(summary(s, 4).equals(new HeatSummary(1, 3, HeatLevel.SEETHING)), "east: Heat 3 / 4: "
                    + summary(s, 4));
                check(burner(s, B1).network() != null && burner(s, B1).network().load() == 1,
                    "the first burner knows its new network");
                check(s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,
                    Identifier.parse("create_sticky:crafting/heat_pipe"))).isPresent(),
                    "the Heat Pipe's recipe is there");
            });

            // mended, for the picture
            server.runCommand("gamemode creative @a");
            server.runOnServer(s -> {
                placePipe(s.overworld(), pipe(2));
                look(player(s), new Vec3(-1.5, Y1 + 2.2, 4.6), new Vec3(3, Y1 + 0.6, 0.5));
            });
            context.waitTicks(30);
            context.takeScreenshot("heat_network");
            context.runOnClient(mc -> {
                if (mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
        }
        if (!failures.isEmpty())
            throw new AssertionError("Heat test failed: " + failures);
        LOGGER.info("Heat test done");
    }

    /** A pipe placed as a player would: joined to what is around it. */
    static void placePipe(ServerLevel level, BlockPos pos) {
        level.setBlock(pos, Block.updateFromNeighbourShapes(StickyBlocks.HEAT_PIPE.defaultBlockState(), level, pos),
            Block.UPDATE_ALL);
    }

    private static HeatSummary summary(MinecraftServer s, int x) {
        return s.overworld().getBlockEntity(pipe(x)) instanceof HeatPipeBlockEntity pipe ? pipe.summary() : null;
    }

    private static HeatLevel pipeHeat(MinecraftServer s, int x) {
        return s.overworld().getBlockState(pipe(x)).getValue(BlazeBurnerBlock.HEAT_LEVEL);
    }

    /** The heat the basin on pipe {@code x} reads. */
    private static HeatLevel basinHeat(MinecraftServer s, int x) {
        return BasinBlockEntity.getHeatLevelOf(s.overworld().getBlockState(pipe(x)));
    }

    private static MagmaBurnerBlockEntity burner(MinecraftServer s, BlockPos pos) {
        return (MagmaBurnerBlockEntity) s.overworld().getBlockEntity(pos);
    }

    private static HeatLevel heat(MinecraftServer s, BlockPos pos) {
        return s.overworld().getBlockState(pos).getValue(BlazeBurnerBlock.HEAT_LEVEL);
    }

    private static InteractionResult use(MinecraftServer s, BlockPos pos, ItemStack stack) {
        ServerPlayer player = player(s);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0, 0.45), Direction.SOUTH, pos, false);
        return player.gameMode.useItemOn(player, s.overworld(), stack, InteractionHand.MAIN_HAND, hit);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static void look(ServerPlayer player, Vec3 feet, Vec3 target) {
        Vec3 eye = feet.add(0, player.getEyeHeight(), 0);
        Vec3 d = target.subtract(eye);
        float yaw = (float) (Math.atan2(-d.x, d.z) * 180 / Math.PI);
        float pitch = (float) (-Math.atan2(d.y, d.horizontalDistance()) * 180 / Math.PI);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(player.level(), feet.x, feet.y, feet.z, Set.of(), yaw, pitch, true);
    }

    private void check(boolean ok, String what) {
        if (ok)
            LOGGER.info("ok: {}", what);
        else {
            LOGGER.error("FAILED: {}", what);
            failures.add(what);
        }
    }
}
