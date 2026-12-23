package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlockEntity;
import io.github.soryyyn.elsewhere.client.depths.pressure.machine.CondenserGoggles;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CrystallizationChamberBlock;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CrystallizationChamberBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CondenserBlockEntity;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * A Condenser turns Slow Falling into pressure over heat, twice as fast seething and not at all cold; a
 * Crystallization Chamber pillar grows a shard a layer from dust, water and pressure, and not without pressure; a sixth
 * chamber starts a pillar of its own. Mined, both keep their pressure, and explosions can destroy our blocks.
 */
public class PressureMachinesClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos BASE = new BlockPos(40, 160, 40);
    private static final BlockPos KINDLED = BASE.above(), SEETHING = BASE.offset(2, 1, 0), COLD = BASE.offset(4, 1, 0);
    private static final BlockPos PILLAR = BASE.offset(7, 0, 0), BARE = BASE.offset(9, 0, 0), SIX = BASE.offset(11, 0, 0),
        GROWS = BASE.offset(14, 0, 0);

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
            chamber(context, server);
            noPressure(context, server);
            sixth(context, server);
            looks(context, server);
            mined(context, server);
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
            condenser(s, SEETHING).addPotion(thinAir());
            condenser(s, COLD).addPotion(thinAir());
        });

        // Act
        context.waitTicks(300);

        // Assert
        float kindled = server.computeOnServer(s -> condenser(s, KINDLED).pressure());
        float seething = server.computeOnServer(s -> condenser(s, SEETHING).pressure());
        float cold = server.computeOnServer(s -> condenser(s, COLD).pressure());
        check(kindled > 0.22F && kindled < 0.26F, "a potion a hopper put in a kindled condenser is a quarter cooked in 15 seconds: " + kindled);
        check(seething > 0.47F && seething < 0.51F, "seething, it makes twice as much: " + seething);
        check(cold == 0, "with no heat it makes nothing: " + cold);

        // Act
        context.waitTicks(320);

        // Assert
        seething = server.computeOnServer(s -> condenser(s, SEETHING).pressure());
        check(Math.abs(seething - 1) < 0.01F, "seething, a potion is cooked in 30 seconds, and pulls -0.5 atm in the pot: " + seething);
        check(server.computeOnServer(s -> condenser(s, SEETHING).pot().getItem(CondenserBlockEntity.BOTTLES).is(Items.GLASS_BOTTLE)),
            "and its bottle comes back");
        check(server.computeOnServer(s -> !condenser(s, SEETHING).hasPotion()), "and the potion is used up");
        kindled = server.computeOnServer(s -> condenser(s, KINDLED).pressure());
        check(kindled > 0.49F && kindled < 0.54F, "kindled, it is half done after 30 seconds: " + kindled);
        float filled = server.computeOnServer(s -> condenser(s, SEETHING).fill(Held.BOTTOM, 1, false));
        float drained = server.computeOnServer(s -> condenser(s, SEETHING).drain(5));
        check(filled == 0, "pressure cannot be put into a condenser: " + filled);
        check(Math.abs(drained - 1) < 0.01F, "and what it holds can be taken out: " + drained);

        // Act
        server.runOnServer(s -> {
            condenser(s, SEETHING).pot().setItem(CondenserBlockEntity.BOTTLES, new ItemStack(Items.GLASS_BOTTLE, 64));
            condenser(s, SEETHING).addPotion(thinAir());
        });
        context.waitTicks(40);

        // Assert
        String blocked = goggles(context, SEETHING);
        seething = server.computeOnServer(s -> condenser(s, SEETHING).pressure());
        check(seething == 0 && blocked.contains("Full of empty bottles") && !blocked.contains("Cooking"),
            "with no room for its bottle it waits, and goggles say so: " + seething + " " + blocked);

        // Act
        server.runOnServer(s -> condenser(s, SEETHING).takeBottles());
        context.waitTicks(40);

        // Assert
        String cooks = goggles(context, SEETHING);
        seething = server.computeOnServer(s -> condenser(s, SEETHING).pressure());
        check(seething > 0.04F && cooks.contains("Cooking"), "once they are taken out it cooks on: " + seething + " " + cooks);
    }

    private static String goggles(ClientGameTestContext context, BlockPos at) {
        return context.computeOnClient(client -> {
            List<Component> lines = new ArrayList<>();
            new CondenserGoggles((CondenserBlockEntity) client.level.getBlockEntity(at)).addToGoggleTooltip(lines, false);
            return lines.stream().map(Component::getString).toList().toString();
        });
    }

    private void chamber(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (int y = 0; y < 3; y++)
                place(level, PILLAR.above(y));
        });
        context.waitTicks(2);
        server.runOnServer(s -> {
            chamber(s, PILLAR.above(2)).water().fill(3 * CrystallizationChamberBlockEntity.WATER);
            chamber(s, PILLAR.above()).add(new ItemStack(DepthsItems.UMBRITE_DUST, 3));
            chamber(s, PILLAR).fill(Held.BOTTOM, 14, false);
        });

        // Act
        context.waitTicks(240);

        // Assert
        check(server.computeOnServer(s -> chamber(s, PILLAR.above(2)).height()) == 3, "three chambers on each other make one pillar of 3");
        check(server.computeOnServer(s -> chamber(s, PILLAR).growing() != null), "with water, dust and pressure a pillar grows");
        float progress = server.computeOnServer(s -> chamber(s, PILLAR).progress());
        check(progress > 0.08F && progress < 0.11F, "a tenth of a cycle in 12 seconds: " + progress);
        float pressure = server.computeOnServer(s -> chamber(s, PILLAR).pressure());
        check(pressure > 13.83F && pressure < 13.87F, "using half of a lung's -1 atm a layer each cycle: " + pressure);
        check(server.computeOnServer(s -> chamber(s, PILLAR).hold().getItem(CrystallizationChamberBlockEntity.DUST).isEmpty()),
            "it takes a dust a layer");

        // Act
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            CompoundTag saved = chamber(s, PILLAR).saveWithFullMetadata(s.registryAccess());
            saved.putInt("Progress", CrystallizationChamberBlockEntity.CYCLE - 40);
            level.setBlockEntity(BlockEntity.loadStatic(PILLAR, level.getBlockState(PILLAR), saved, s.registryAccess()));
        });
        context.waitTicks(60);

        // Assert
        ItemStack shards = server.computeOnServer(s -> chamber(s, PILLAR).hold().getItem(CrystallizationChamberBlockEntity.SHARDS).copy());
        check(shards.is(DepthsItems.UMBRITE_SHARD) && shards.getCount() == 3, "a cycle grows 3 Umbrite Shards in a pillar of 3: " + shards);
        check(server.computeOnServer(s -> chamber(s, PILLAR).growing() == null), "and then it stops, out of dust");

        // Act
        server.runOnServer(s -> s.overworld().setBlockAndUpdate(PILLAR.below(), Blocks.HOPPER.defaultBlockState()));
        context.waitTicks(40);

        // Assert
        int taken = server.computeOnServer(s -> ((HopperBlockEntity) s.overworld().getBlockEntity(PILLAR.below())).countItem(DepthsItems.UMBRITE_SHARD));
        check(taken > 0, "a hopper under it takes the shards out: " + taken);
    }

    private void noPressure(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            place(s.overworld(), BARE);
            chamber(s, BARE).water().fill(CrystallizationChamberBlockEntity.WATER);
            chamber(s, BARE).add(new ItemStack(DepthsItems.UMBRITE_DUST));
            chamber(s, BARE).fill(Held.BOTTOM, 6, false);
        });

        // Act
        context.waitTicks(100);

        // Assert
        check(server.computeOnServer(s -> chamber(s, BARE).growing() == null
            && chamber(s, BARE).hold().getItem(CrystallizationChamberBlockEntity.DUST).getCount() == 1), "at -3 atm a chamber grows no Umbrite, which needs -6");
    }

    private void sixth(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            for (int y = 0; y < 6; y++)
                place(s.overworld(), SIX.above(y));
        });

        // Act
        context.waitTicks(5);

        // Assert
        check(server.computeOnServer(s -> chamber(s, SIX).height()) == 5, "five chambers join into one pillar");
        check(server.computeOnServer(s -> s.overworld().getBlockState(SIX.above(4)).getValue(CrystallizationChamberBlock.TOP)), "the fifth is its top");
        check(server.computeOnServer(s -> chamber(s, SIX.above(5)).isController() && chamber(s, SIX.above(5)).height() == 1),
            "a sixth does not join, it is a pillar of its own");
    }

    private void looks(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            CompoundTag saved = chamber(s, PILLAR).saveWithFullMetadata(s.registryAccess());
            saved.putString("Growing", "umbrite");
            saved.putInt("Layers", 3);
            saved.putInt("Progress", CrystallizationChamberBlockEntity.CYCLE * 3 / 5);
            level.setBlockEntity(BlockEntity.loadStatic(PILLAR, level.getBlockState(PILLAR), saved, s.registryAccess()));
            for (int x = -1; x <= 12; x += 3)
                level.setBlockAndUpdate(BASE.offset(x, 2, -2), Blocks.LIGHT.defaultBlockState());
        });
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), BASE.getX() + 5.5, BASE.getY() + 2.5,
            BASE.getZ() - 6.5, Set.of(), 0, 12, true));

        // Act & Assert
        context.waitTicks(30);
        context.takeScreenshot(TestScreenshotOptions.of("pressure_machines").withSize(1280, 720).disableCounterPrefix());
    }

    private void mined(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            place(s.overworld(), GROWS);
            chamber(s, GROWS).water().fill(CrystallizationChamberBlockEntity.WATER);
            chamber(s, GROWS).add(new ItemStack(DepthsItems.LITTORITE_DUST, 3));
            chamber(s, GROWS).fill(Held.BOTTOM, 5, false);
        });
        context.waitTicks(10);
        boolean growing = server.computeOnServer(s -> chamber(s, GROWS).growing() != null);

        // Act
        float chamberHeld = server.computeOnServer(s -> chamber(s, GROWS).pressure());
        float chamberPlaced = server.computeOnServer(s -> minedAndPlaced(s.overworld(), GROWS));
        int dust = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(GROWS).inflate(1.5)).stream()
            .filter(item -> item.getItem().is(DepthsItems.LITTORITE_DUST)).mapToInt(item -> item.getItem().getCount()).sum());
        float condenserHeld = server.computeOnServer(s -> condenser(s, KINDLED).pressure());
        float condenserPlaced = server.computeOnServer(s -> minedAndPlaced(s.overworld(), KINDLED));

        // Assert
        check(growing, "a chamber with 3 Littorite Dust grows before it is mined");
        check(chamberHeld > 4 && chamberPlaced == chamberHeld, "mined and placed again it has its pressure: " + chamberHeld + ", " + chamberPlaced);
        check(dust == 3, "and all 3 dust drop, the one growing too: " + dust);
        check(condenserHeld > 0.5F && condenserPlaced == condenserHeld,
            "a condenser mined and placed again has its pressure: " + condenserHeld + ", " + condenserPlaced);
    }

    private void blownUp(TestServerContext server) {
        // Arrange
        List<Block> blocks = Stream.of("atmospheric_engine", "cloning_chamber", "condenser", "crystallization_chamber", "decompressor",
            "unstable_matter_block", "vacuum_line", "vacuum_pump", "vacuum_receiver", "void_lung").map(name -> block("create_elsewhere:" + name)).toList();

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

    /** Mines the holder there, places its item again and says what pressure it has then. */
    private static float minedAndPlaced(ServerLevel level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        ItemStack item = Block.getDrops(state, level, at, level.getBlockEntity(at)).getFirst();
        level.destroyBlock(at, false);
        level.setBlockAndUpdate(at, state);
        level.getBlockEntity(at).applyComponentsFromItemStack(item);
        return ((PressureHolder) level.getBlockEntity(at)).pressure();
    }

    private static ItemStack thinAir() {
        return PotionContents.createItemStack(Items.POTION, Potions.SLOW_FALLING);
    }

    private static void burner(ServerLevel level, BlockPos at, HeatLevel heat) {
        level.setBlockAndUpdate(at, block("create:blaze_burner").defaultBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL, heat));
        ((BlazeBurnerBlockEntity) level.getBlockEntity(at)).isCreative = true;
    }

    /** As a player places it: joined to the chambers under and over it. */
    private static void place(ServerLevel level, BlockPos at) {
        level.setBlockAndUpdate(at, Block.updateFromNeighbourShapes(PressureMachines.CRYSTALLIZATION_CHAMBER.defaultBlockState(), level, at));
    }

    private static CondenserBlockEntity condenser(MinecraftServer server, BlockPos at) {
        return (CondenserBlockEntity) server.overworld().getBlockEntity(at);
    }

    private static CrystallizationChamberBlockEntity chamber(MinecraftServer server, BlockPos at) {
        return (CrystallizationChamberBlockEntity) server.overworld().getBlockEntity(at);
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
