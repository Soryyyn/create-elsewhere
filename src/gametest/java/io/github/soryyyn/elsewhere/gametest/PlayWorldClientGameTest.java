package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlockEntity;
import io.github.soryyyn.elsewhere.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.pressure.Held;
import io.github.soryyyn.elsewhere.pressure.machine.CondenserBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereCreativeTab;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import org.slf4j.Logger;

/**
 * Not a test: makes a creative world to play-test vacuum in, at the edge of the End's main island, the dragon
 * dead. Runs only with {@code -PplayWorld=<name>}; the world is saved under that name with the other test worlds.
 * <p>
 * On a platform out over the void: canisters and tanks from empty to full, a pump filling a tank from another, an
 * engine on a full tank and one on a canister with vacuum of strength 3 (weaker, and at a standstill after a minute and
 * a half), condensers on a kindled and a seething burner, a Void Tap hanging from a line over the edge with a pump and a
 * tank, and chests with everything the mod has and Create's tools.
 */
public class PlayWorldClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String NAME = System.getProperty("create_elsewhere.playWorld", "");
    private static final int Y = 60, PLATFORM = 24;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (NAME.isEmpty() || TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(settings -> {
            settings.setName(NAME);
            settings.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
            settings.setAllowCommands(true);
        }).create()) {
            TestServerContext server = singleplayer.getServer();
            server.runOnServer(s -> {
                ServerPlayer player = player(s.getPlayerList().getPlayers());
                player.setGameMode(GameType.CREATIVE);
                player.teleportTo(s.getLevel(Level.END), 0.5, 120, 0.5, Set.of(), 0, 90, true);
            });
            context.runOnClient(mc -> mc.player.getAbilities().flying = true);
            context.waitTicks(100);
            server.runOnServer(s -> s.getLevel(Level.END).getDragons().forEach(dragon -> dragon.kill(s.getLevel(Level.END))));
            context.waitTicks(300);

            BlockPos origin = server.computeOnServer(s -> edge(s.getLevel(Level.END)));
            server.runOnServer(s -> build(s.getLevel(Level.END), player(s.getPlayerList().getPlayers()), origin));
            context.waitTicks(10);
            server.runOnServer(s -> stock(s.getLevel(Level.END), origin));
            context.waitTicks(200);
            tour(context, server, origin);
            LOGGER.info("PLAY WORLD {} built at {}", NAME, origin);
        }
    }

    /** Screenshots of each station, as a player walking the platform sees it. */
    private static void tour(ClientGameTestContext context, TestServerContext server, BlockPos o) {
        record View(String name, double x, double y, double z, float yaw, float pitch) {
        }
        for (View view : List.of(new View("overview", 2.5, 6, 0.5, -90, 30), new View("canisters", 9, 2.6, -5, 180, 15),
            new View("lines", 7, 2.6, 6.5, 180, 15), new View("machines", 5.5, 2.6, 3, 0, 15), new View("engines", 9.5, 2.8, -1.5, 0, 25),
            new View("tap", 18, 3, 0.5, -90, 10))) {
            server.runOnServer(s -> player(s.getPlayerList().getPlayers()).teleportTo(s.getLevel(Level.END), o.getX() + view.x(),
                o.getY() + view.y(), o.getZ() + view.z(), Set.of(), view.yaw(), view.pitch(), true));
            context.waitTicks(30);
            context.takeScreenshot(TestScreenshotOptions.of("play_" + view.name()).withSize(1280, 720).disableCounterPrefix());
        }
        server.runOnServer(s -> player(s.getPlayerList().getPlayers()).teleportTo(s.getLevel(Level.END), o.getX() + 3.5, o.getY() + 1,
            o.getZ() + 0.5, Set.of(), -90, 10, true));
    }

    private static ServerPlayer player(List<ServerPlayer> players) {
        return players.getFirst();
    }

    /** Where the platform starts: a few blocks in from the main island's east edge, at its middle. */
    private static BlockPos edge(ServerLevel end) {
        int last = 0;
        for (int x = 0; x < 250; x++)
            if (end.getHeight(Heightmap.Types.WORLD_SURFACE, x, 0) > 0)
                last = x;
        return new BlockPos(last - 4, Y, 0);
    }

    private static void build(ServerLevel end, ServerPlayer player, BlockPos o) {
        for (int x = 0; x <= PLATFORM; x++)
            for (int z = -14; z <= 14; z++) {
                end.setBlock(o.offset(x, 0, z), block("create:industrial_iron_block").defaultBlockState(), Block.UPDATE_CLIENTS);
                for (int y = 1; y <= 8; y++)
                    end.setBlock(o.offset(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (x % 6 == 0 && z % 6 == 0)
                    end.setBlock(o.offset(x, 6, z), Blocks.LIGHT.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        BlockPos top = o.above();
        canisters(end, top);
        tanks(end, top);
        pumped(end, top.offset(4, 0, -3));
        engine(end, top.offset(4, 0, 2));
        weakEngine(end, top.offset(10, 0, 2));
        condensers(end, top);
        tap(end, top.offset(PLATFORM + 1, 0, 0));
        chests(end, top.offset(1, 0, -6));
        player.teleportTo(end, top.getX() + 2.5, top.getY(), top.getZ() + 0.5, Set.of(), -90, 10, true);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("create:goggles"))));
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
    }

    private static void canisters(ServerLevel end, BlockPos top) {
        for (int i = 0; i <= 4; i++)
            canister(end, top.offset(4 + i * 2, 0, -12), Held.STRONGEST, i * 10);
    }

    private static void tanks(ServerLevel end, BlockPos top) {
        for (int i = 0; i <= 4; i++)
            tank(end, top.offset(4 + i * 2, 0, -8), i * 20);
    }

    /** A pump filling a tank from another. */
    private static void pumped(ServerLevel end, BlockPos at) {
        tank(end, at, 48);
        pipes(end, at.east(), at.east(2));
        pump(end, at.east(3), -64);
        pipes(end, at.east(4), at.east(5));
        tank(end, at.east(6), 0);
    }

    /** An engine on a full tank, turning a shaft and a cog. */
    private static void engine(ServerLevel end, BlockPos at) {
        tank(end, at, 80);
        drive(end, at.east());
    }

    /** An engine on a canister with a little vacuum of strength 3. */
    private static void weakEngine(ServerLevel end, BlockPos at) {
        canister(end, at, 3, 3);
        drive(end, at.east());
    }

    /** An engine facing east, its shaft and a cog in front of it. */
    private static void drive(ServerLevel end, BlockPos at) {
        end.setBlockAndUpdate(at, PressureBlocks.ATMOSPHERIC_ENGINE.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        end.setBlockAndUpdate(at.east(), block("create:shaft").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        end.setBlockAndUpdate(at.east(2), block("create:cogwheel").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
    }

    /** Condensers on a kindled and on a seething burner, a hopper over the first; stock() puts the potions in. */
    private static void condensers(ServerLevel end, BlockPos top) {
        burner(end, top.offset(4, 0, 7), HeatLevel.KINDLED);
        burner(end, top.offset(7, 0, 7), HeatLevel.SEETHING);
        end.setBlockAndUpdate(top.offset(4, 1, 7), PressureMachines.CONDENSER.defaultBlockState());
        end.setBlockAndUpdate(top.offset(7, 1, 7), PressureMachines.CONDENSER.defaultBlockState());
        end.setBlockAndUpdate(top.offset(4, 2, 7), Blocks.HOPPER.defaultBlockState());
    }

    /** Hangs 20 blocks down; a pump draws from it into a tank. */
    private static void tap(ServerLevel end, BlockPos line) {
        VoidTapClientGameTest.string(end, line, 20);
        end.setBlockAndUpdate(line.below(20), PressureBlocks.VOID_TAP.defaultBlockState());
        VoidTapClientGameTest.pump(end, line).generatedSpeed.setValue(64);
    }

    /** Everything the mod has, then Create's tools and what the machines need. */
    private static void chests(ServerLevel end, BlockPos first) {
        List<ItemStack> all = new ArrayList<>();
        ElsewhereCreativeTab.shown().forEach(stack -> all.add(stack.copyWithCount(stack.getMaxStackSize())));
        for (String id : List.of("create:goggles", "create:wrench", "create:creative_motor", "create:shaft", "create:cogwheel",
            "create:large_cogwheel", "create:blaze_burner", "create:super_glue", "create:hand_crank",
            "create:mechanical_pump", "create:fluid_pipe", "create:fluid_tank"))
            all.add(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)), 16));
        all.add(potions(16));
        all.add(PotionContents.createItemStack(Items.POTION, Potions.WIND_CHARGED).copyWithCount(16));
        all.add(new ItemStack(Items.WATER_BUCKET));
        all.add(new ItemStack(Items.HOPPER, 16));
        for (int c = 0; c * 27 < all.size(); c++) {
            BlockPos chest = first.offset(0, 0, c * 2);
            end.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
            Container box = (Container) end.getBlockEntity(chest);
            for (int slot = 0; slot < 27 && c * 27 + slot < all.size(); slot++)
                box.setItem(slot, all.get(c * 27 + slot));
        }
    }

    /** What the machines need, once they stand. */
    private static void stock(ServerLevel end, BlockPos o) {
        BlockPos top = o.above();
        ((Container) end.getBlockEntity(top.offset(4, 2, 7))).setItem(0, potions(8));
        ((CondenserBlockEntity) end.getBlockEntity(top.offset(7, 1, 7))).pour(potions(1));
    }

    private static ItemStack potions(int count) {
        ItemStack potion = PotionContents.createItemStack(Items.POTION, Potions.SLOW_FALLING);
        potion.setCount(count);
        return potion;
    }

    private static void canister(ServerLevel end, BlockPos at, int strength, float amount) {
        end.setBlockAndUpdate(at, PressureBlocks.VACUUM_CANISTER.defaultBlockState());
        Vacuums.put(end, at, strength, amount);
    }

    private static void tank(ServerLevel end, BlockPos at, float amount) {
        end.setBlockAndUpdate(at, PressureBlocks.VACUUM_TANK.defaultBlockState());
        Vacuums.put(end, at, Held.STRONGEST, amount);
    }

    private static void pipes(ServerLevel end, BlockPos... at) {
        for (BlockPos pipe : at)
            end.setBlockAndUpdate(pipe, PressureBlocks.VACUUM_LINE.defaultBlockState());
    }

    /** A pump facing east, turned by a creative motor through a cog on its north side. */
    private static void pump(ServerLevel end, BlockPos at, int rpm) {
        end.setBlockAndUpdate(at, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, Direction.EAST));
        BlockPos cog = at.north(), motor = cog.west();
        end.setBlockAndUpdate(cog, block("create:cogwheel").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        end.setBlockAndUpdate(motor, block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        ((CreativeMotorBlockEntity) end.getBlockEntity(motor)).generatedSpeed.setValue(rpm);
    }

    private static void burner(ServerLevel end, BlockPos at, HeatLevel heat) {
        end.setBlockAndUpdate(at, block("create:blaze_burner").defaultBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL, heat));
        ((BlazeBurnerBlockEntity) end.getBlockEntity(at)).isCreative = true;
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
    }
}
