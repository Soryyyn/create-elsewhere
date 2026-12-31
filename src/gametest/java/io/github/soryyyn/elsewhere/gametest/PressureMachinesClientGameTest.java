package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.client.infrastructure.model.WrapperBlockStateModel;
import com.zurrtum.create.content.fluids.FluidPropagator;
import com.zurrtum.create.content.fluids.tank.FluidTankBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlockEntity;
import com.zurrtum.create.infrastructure.fluids.BucketFluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.client.pressure.machine.CondenserGoggles;
import io.github.soryyyn.elsewhere.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.pressure.VacuumLineBlock;
import io.github.soryyyn.elsewhere.pressure.machine.CondenserBlock;
import io.github.soryyyn.elsewhere.pressure.machine.CondenserBlockEntity;
import io.github.soryyyn.elsewhere.pressure.machine.Liquid;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * A Condenser turns water and potions into vacuum over heat, each of its own strength, twice as fast seething and not at all cold. Mined,
 * it keeps its vacuum, and explosions can destroy our blocks.
 */
public class PressureMachinesClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos BASE = new BlockPos(40, 160, 40);
    private static final BlockPos KINDLED = BASE.above(), SEETHING = BASE.offset(2, 1, 0), COLD = BASE.offset(4, 1, 0);
    private static final BlockPos WATER = BASE.offset(0, 1, 12), WIND = BASE.offset(2, 1, 12), SLOW = BASE.offset(4, 1, 12), PIPED = BASE.offset(9, 1, 12);

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "gamemode spectator @a", "time set noon"))
                server.runCommand(command);
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), BASE.getX() + 6.5, BASE.getY() + 2.5,
                BASE.getZ() - 5.5, Set.of(), 0, 15, true));
            context.waitTicks(60);
            condenser(context, server);
            liquids(context, server);
            ports(context, server);
            looks(context, server);
            mined(server);
            blownUp(server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Pressure machines test failed: " + failures);
    }

    private void condenser(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            burner(level, KINDLED.below(), HeatLevel.KINDLED);
            burner(level, SEETHING.below(), HeatLevel.SEETHING);
            level.setBlockAndUpdate(COLD.below(), Blocks.STONE.defaultBlockState());
            for (BlockPos at : List.of(KINDLED, SEETHING, COLD))
                level.setBlockAndUpdate(at, PressureMachines.CONDENSER.defaultBlockState());
            level.setBlockAndUpdate(KINDLED.above(), Blocks.HOPPER.defaultBlockState());
            ((HopperBlockEntity) level.getBlockEntity(KINDLED.above())).setItem(0, thinAir());
            condenser(s, SEETHING).pour(thinAir());
            condenser(s, COLD).pour(thinAir());
        });

        // Act
        context.waitTicks(300);

        // Assert
        float kindled = server.computeOnServer(s -> condenser(s, KINDLED).amount());
        float seething = server.computeOnServer(s -> condenser(s, SEETHING).amount());
        float cold = server.computeOnServer(s -> condenser(s, COLD).amount());
        check(kindled > 2.2F && kindled < 2.6F, "a potion a hopper put in a kindled condenser is a quarter cooked in 15 seconds: " + kindled);
        check(seething > 4.7F && seething < 5.1F, "seething, it makes twice as much: " + seething);
        check(cold == 0, "with no heat it makes nothing: " + cold);

        // Act
        context.waitTicks(320);

        // Assert
        seething = server.computeOnServer(s -> condenser(s, SEETHING).amount());
        check(Math.abs(seething - 10) < 0.1F, "seething, a potion is cooked in 30 seconds and makes 10, half of what the pot holds: " + seething);
        check(server.computeOnServer(s -> condenser(s, SEETHING).tank().isEmpty()), "and the potion is used up");
        check(server.computeOnServer(s -> condenser(s, KINDLED).pot().getItem(CondenserBlockEntity.BOTTLES).is(Items.GLASS_BOTTLE)),
            "the bottle from the hopper waits empty in the pot");
        kindled = server.computeOnServer(s -> condenser(s, KINDLED).amount());
        check(kindled > 4.9F && kindled < 5.4F, "kindled, it is half done after 30 seconds: " + kindled);
        float filled = server.computeOnServer(s -> condenser(s, SEETHING).fill(1, 1, false));
        float drained = server.computeOnServer(s -> condenser(s, SEETHING).drain(Liquid.SLOW_FALLING.strength, 50, false));
        check(filled == 0, "vacuum cannot be put into a condenser: " + filled);
        check(Math.abs(drained - 10) < 0.1F, "and what it holds can be taken out, at strength 4: " + drained);

        // Act
        server.runOnServer(s -> {
            condenser(s, SEETHING).pot().setItem(CondenserBlockEntity.BOTTLES, new ItemStack(Items.GLASS_BOTTLE, 64));
            condenser(s, SEETHING).pot().setItem(CondenserBlockEntity.POTION, thinAir());
        });
        context.waitTicks(40);

        // Assert
        String blocked = goggles(context, SEETHING);
        seething = server.computeOnServer(s -> condenser(s, SEETHING).amount());
        check(seething == 0 && blocked.contains("Full of empty bottles") && !blocked.contains("mB"),
            "with no room for its empty bottle a potion waits, and goggles say so: " + seething + " " + blocked);

        // Act
        server.runOnServer(s -> condenser(s, SEETHING).takeBottles());
        context.waitTicks(40);

        // Assert
        String cooks = goggles(context, SEETHING);
        seething = server.computeOnServer(s -> condenser(s, SEETHING).amount());
        check(seething > 0.4F && cooks.contains("Potion of Slow Falling: ") && cooks.contains("Vacuum: 4"), "once they are taken out it cooks on: " + seething + " " + cooks);
    }

    private static void view(TestServerContext server, double x, double z, float yaw, float pitch) {
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), x, BASE.getY() + 2.5, z, Set.of(), yaw, pitch, true));
    }

    /** Each by hand, water through a pipe too; another one waits until the first is used up, and its vacuum too. */
    private void liquids(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        ItemStack wind = PotionContents.createItemStack(Items.POTION, Potions.WIND_CHARGED);
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (BlockPos at : List.of(WATER, WIND, SLOW, PIPED)) {
                burner(level, at.below(), HeatLevel.SEETHING);
                level.setBlockAndUpdate(at, PressureMachines.CONDENSER.defaultBlockState());
            }
            BlockPos tank = PIPED.west(4), pump = PIPED.west(2), cog = pump.north();
            level.setBlockAndUpdate(tank, block("create:fluid_tank").defaultBlockState());
            ((FluidTankBlockEntity) level.getBlockEntity(tank)).getTankInventory().insert(new FluidStack(Fluids.WATER, 4 * BucketFluidInventory.CAPACITY));
            level.setBlockAndUpdate(pump, block("create:mechanical_pump").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
            for (BlockPos pipe : List.of(pump.west(), pump.east()))
                level.setBlockAndUpdate(pipe, Block.updateFromNeighbourShapes(block("create:fluid_pipe").defaultBlockState(), level, pipe));
            level.setBlockAndUpdate(cog, block("create:cogwheel").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
            level.setBlockAndUpdate(cog.west(), block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
            ((CreativeMotorBlockEntity) level.getBlockEntity(cog.west())).generatedSpeed.setValue(-128);
            level.setBlockAndUpdate(PIPED.east(), PressureBlocks.VACUUM_LINE.defaultBlockState().setValue(BlockStateProperties.EAST, true)
                .setValue(BlockStateProperties.WEST, true));
        });

        // Act
        List<ItemStack> hands = server.computeOnServer(s -> List.of(click(s, WATER, new ItemStack(Items.WATER_BUCKET)), click(s, WATER, thinAir()),
            click(s, WATER, new ItemStack(Items.LAVA_BUCKET)), click(s, WIND, wind.copy()), click(s, SLOW, thinAir())));
        FluidStack poured = server.computeOnServer(s -> condenser(s, WATER).tank().getFluid().copy());
        FluidStack loaded = server.computeOnServer(s -> {
            CondenserBlockEntity condenser = condenser(s, WATER);
            CompoundTag saved = condenser.saveWithFullMetadata(s.registryAccess());
            return ((CondenserBlockEntity) BlockEntity.loadStatic(WATER, condenser.getBlockState(), saved, s.registryAccess())).tank().getFluid();
        });
        boolean hopper = server.computeOnServer(s -> condenser(s, WATER).pot().canPlaceItem(CondenserBlockEntity.POTION, wind));
        view(server, BASE.getX() + 5, BASE.getZ() + 19, 180, 22);
        context.waitTicks(60);
        context.takeScreenshot(TestScreenshotOptions.of("pressure_condenser_liquids").withSize(1280, 720).disableCounterPrefix());
        view(server, BASE.getX() + 6.5, BASE.getZ() - 5.5, 0, 15);
        List<Liquid> glow = server.computeOnServer(s -> Stream.of(WATER, SLOW, WIND).map(at -> s.overworld().getBlockState(at).getValue(CondenserBlock.LIQUID)).toList());
        context.waitTicks(560);

        // Assert
        check(hands.get(0).is(Items.BUCKET) && poured.getFluid().isSame(Fluids.WATER) && poured.getAmount() == BucketFluidInventory.CAPACITY,
            "a bucket of water goes in and comes back empty: " + hands.get(0) + ", " + poured);
        check(hands.get(1).is(Items.POTION) && hands.get(2).is(Items.LAVA_BUCKET) && !hopper, "with water in it a potion or lava stays in the hand, and a hopper keeps a potion: "
            + hands.get(1) + ", " + hands.get(2) + ", " + hopper);
        check(hands.get(3).is(Items.GLASS_BOTTLE), "a bottle comes back empty: " + hands.get(3));
        check(glow.equals(List.of(Liquid.WATER, Liquid.SLOW_FALLING, Liquid.WIND_CHARGING)), "each coil glows for its own liquid: " + glow);
        check(FluidStack.areFluidsAndComponentsEqual(poured, loaded) && poured.getAmount() == loaded.getAmount(), "saved and loaded, the water is still there: " + loaded);
        server.runOnServer(s -> {
            CondenserBlockEntity water = condenser(s, WATER), air = condenser(s, WIND), piped = condenser(s, PIPED);
            check(water.strength() == 1 && water.amount() > 9.9F && water.amount() < 10.7F, "in 30 seconds, seething, water makes 10 of strength 1: "
                + water.amount() + " of " + water.strength());
            check(air.strength() == 6 && Math.abs(air.amount() - 10) < 0.1F && air.tank().isEmpty(), "and a Potion of Wind Charging 10 of strength 6: "
                + air.amount() + " of " + air.strength());
            check(piped.strength() == 1 && piped.amount() > 5 && !piped.tank().isEmpty(), "a pipe keeps one in water: " + piped.amount() + ", " + piped.tank().getFluid());
        });

        // Act
        server.runOnServer(s -> {
            condenser(s, WATER).tank().setFluid(FluidStack.EMPTY);
            click(s, WATER, thinAir());
        });
        float before = server.computeOnServer(s -> condenser(s, WATER).amount());
        context.waitTicks(40);

        // Assert
        String waits = goggles(context, WATER);
        float after = server.computeOnServer(s -> condenser(s, WATER).amount());
        check(after == before && waits.contains("Vacuum: 1") && waits.contains("Potion of Slow Falling: 333 mB") && waits.contains("Makes vacuum 4 once it is empty"),
            "another liquid waits until the vacuum is used up, and goggles say so: " + before + ", " + after + " " + waits);

        // Act
        server.runOnServer(s -> condenser(s, WATER).drain(1, before - 0.2F, false));
        context.waitTicks(40);

        // Assert
        check(server.computeOnServer(s -> condenser(s, WATER).strength() == 4 && condenser(s, WATER).amount() > 0.4F),
            "with next to nothing of it left the potion cooks: " + goggles(context, WATER));
    }

    /** Pipes and lines join any of the four sides, and only where one does a port shows. */
    private void ports(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        view(server, PIPED.getX() + 0.2, PIPED.getZ() + 3, 180, 38);
        context.waitTicks(40);
        context.takeScreenshot(TestScreenshotOptions.of("pressure_condenser_ports").withSize(1280, 720).disableCounterPrefix());
        int bare = context.computeOnClient(client -> parts(client, WIND)), both = context.computeOnClient(client -> parts(client, PIPED));

        // Act
        server.runOnServer(s -> {
            s.overworld().removeBlock(PIPED.west(), false);
            s.overworld().removeBlock(PIPED.east(), false);
            s.overworld().setBlockAndUpdate(PIPED.south(), PressureBlocks.ATMOSPHERIC_ENGINE.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH));
            s.overworld().setBlockAndUpdate(PIPED.north(), PressureBlocks.ATMOSPHERIC_ENGINE.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        });
        context.waitTicks(20);
        context.takeScreenshot(TestScreenshotOptions.of("pressure_condenser_port_engine").withSize(1280, 720).disableCounterPrefix());

        // Assert
        String joins = server.computeOnServer(s -> joins(s, PIPED));
        int engine = context.computeOnClient(client -> parts(client, PIPED));
        check(joins.equals("liquid [north, south, west, east], vacuum [north, south, west, east]"), "pipes and lines join all four sides, not the lid or below: " + joins);
        check(bare == 0 && both == 2, "with nothing beside it no port shows, with a pipe and a line two: " + bare + ", " + both);
        check(engine == 1, "with both gone, one for the engine that has it at its back, none for the one that looks away: " + engine);
    }

    /** At which sides pipes and lines find something to join. */
    private static String joins(MinecraftServer server, BlockPos at) {
        ServerLevel level = server.overworld();
        List<Direction> pipes = Stream.of(Direction.values()).filter(side -> FluidPropagator.hasFluidCapability(level, at, side)
            && FluidStorage.SIDED.find(level, at, side) != null).toList();
        List<Direction> lines = Stream.of(Direction.values()).filter(side -> VacuumLineBlock.canConnectTo(level, at, level.getBlockState(at), side.getOpposite())).toList();
        return "liquid " + pipes + ", vacuum " + lines;
    }

    /** How many more parts the block there shows in the world than its blockstate alone. */
    private static int parts(Minecraft client, BlockPos at) {
        BlockState state = client.level.getBlockState(at);
        BlockStateModel model = client.getModelManager().getBlockStateModelSet().get(state);
        List<BlockStateModelPart> alone = new ArrayList<>(), shown = new ArrayList<>();
        model.collectParts(RandomSource.create(0), alone);
        WrapperBlockStateModel.addPartsWithInfo(model, client.level, at, state, RandomSource.create(0), shown);
        return shown.size() - alone.size();
    }

    /** As a player in survival uses an item on it; what is in the hand then. */
    private static ItemStack click(MinecraftServer server, BlockPos at, ItemStack with) {
        ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, with);
        player.gameMode.useItemOn(player, server.overworld(), with, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(at).add(0, 0.5, 0), Direction.UP, at, false));
        ItemStack left = player.getMainHandItem().copy();
        player.getInventory().clearContent();
        player.setGameMode(GameType.SPECTATOR);
        return left;
    }

    private static String goggles(ClientGameTestContext context, BlockPos at) {
        return context.computeOnClient(client -> {
            List<Component> lines = new ArrayList<>();
            new CondenserGoggles((CondenserBlockEntity) client.level.getBlockEntity(at)).addToGoggleTooltip(lines, false);
            return lines.stream().map(Component::getString).toList().toString();
        });
    }

    private void looks(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (int x = -1; x <= 12; x += 3)
                level.setBlockAndUpdate(BASE.offset(x, 2, -2), Blocks.LIGHT.defaultBlockState());
        });
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), BASE.getX() + 5.5, BASE.getY() + 2.5,
            BASE.getZ() - 6.5, Set.of(), 0, 12, true));

        // Act & Assert
        context.waitTicks(30);
        context.takeScreenshot(TestScreenshotOptions.of("pressure_machines").withSize(1280, 720).disableCounterPrefix());
    }

    private void mined(TestServerContext server) {
        // Act
        float condenserHeld = server.computeOnServer(s -> condenser(s, KINDLED).amount());
        float condenserPlaced = server.computeOnServer(s -> minedAndPlaced(s.overworld(), KINDLED));

        // Assert
        check(condenserHeld > 5 && condenserPlaced == condenserHeld,
            "a condenser mined and placed again has its vacuum: " + condenserHeld + ", " + condenserPlaced);
    }

    private void blownUp(TestServerContext server) {
        // Arrange
        List<Block> blocks = Stream.of("atmospheric_engine", "cloning_chamber", "condenser", "destabilizer", "vacuum_line",
            "vacuum_pump", "vacuum_tank").map(name -> block("create_elsewhere:" + name)).toList();

        // Act
        List<String> kept = server.computeOnServer(s -> blocks.stream().filter(block -> !drops(s.overworld(), block, 1_000_000F).isEmpty()).map(Block::toString).toList());
        List<String> lost = server.computeOnServer(s -> blocks.stream().filter(block -> drops(s.overworld(), block, 1F).isEmpty()).map(Block::toString).toList());

        // Assert
        check(kept.isEmpty(), "a huge explosion leaves none of our blocks: " + kept);
        check(lost.isEmpty(), "one of radius 1 leaves them all: " + lost);
    }

    private static List<ItemStack> drops(ServerLevel level, Block block, float explosionRadius) {
        return block.defaultBlockState().getDrops(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(BASE))
            .withParameter(LootContextParams.TOOL, ItemStack.EMPTY).withParameter(LootContextParams.EXPLOSION_RADIUS, explosionRadius));
    }

    /** Mines the holder there, places its item again and says how much it holds then. */
    private static float minedAndPlaced(ServerLevel level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        ItemStack item = Block.getDrops(state, level, at, level.getBlockEntity(at)).getFirst();
        level.destroyBlock(at, false);
        level.setBlockAndUpdate(at, state);
        level.getBlockEntity(at).applyComponentsFromItemStack(item);
        return ((PressureHolder) level.getBlockEntity(at)).amount();
    }

    private static ItemStack thinAir() {
        return PotionContents.createItemStack(Items.POTION, Potions.SLOW_FALLING);
    }

    private static void burner(ServerLevel level, BlockPos at, HeatLevel heat) {
        level.setBlockAndUpdate(at, block("create:blaze_burner").defaultBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL, heat));
        ((BlazeBurnerBlockEntity) level.getBlockEntity(at)).isCreative = true;
    }

    private static CondenserBlockEntity condenser(MinecraftServer server, BlockPos at) {
        return (CondenserBlockEntity) server.overworld().getBlockEntity(at);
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
