package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllHandle;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.pulley.PulleyBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.infrastructure.packet.c2s.SuperGlueSelectionPacket;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.CrystalRopeItem;
import io.github.soryyyn.elsewhere.depths.Depth;
import io.github.soryyyn.elsewhere.depths.life.DepthsLife;
import io.github.soryyyn.elsewhere.depths.life.FalseLight;
import io.github.soryyyn.elsewhere.depths.pressure.VoidLungBlock;
import io.github.soryyyn.elsewhere.depths.pressure.machine.DecompressorBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CrystallizationChamberBlockEntity;
import io.github.soryyyn.elsewhere.lost.Domes;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.LostMachines;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The advancement tab leads down the void, and each advancement comes with doing what it is for, through the game's own
 * workings, and not before: the End, mining Littorite, a chamber growing a shard, going under y 0, into the Lightless, a
 * Void Dome's bubble below -64, a False Light's bite, the Event Horizon, a lung from the bottom at -10 atm set down above the void, a
 * Decompressor pulling a pearl apart, and a contraption in Abyssal Glue at the bottom.
 */
public class AdvancementsClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final List<String> NAMES = List.of("root", "over_the_edge", "seed_crystal", "under_the_world", "air_pocket", "lightless",
        "lights_out", "event_horizon", "rock_bottom", "unstable", "bring_everything");
    /** Out in the End between the main island and the outer ones, where nothing hangs and the dragon never comes. */
    private static final BlockPos BASE = new BlockPos(600, 60, 600);
    private static final BlockPos CLUSTER = BASE.east(), CHAMBER = BASE.offset(-3, 0, 3), DECOMPRESSOR = BASE.offset(3, 0, 3);
    private static final BlockPos WEAK_LUNG = BASE.offset(-3, 0, -3), DEEP_LUNG = BASE.offset(-1, 0, -3), LUNG_PULLEY = BASE.offset(3, 8, -3);
    private static final BlockPos PUMPED_LUNG = BASE.offset(-5, 0, -3), SUNK_LUNG = new BlockPos(600, -500, 597);
    /** In the Lightless. */
    private static final BlockPos DOME = new BlockPos(600, -200, 640);
    private static final BlockPos PLAIN = new BlockPos(640, -440, 600), ABYSSAL = PLAIN.south(12);

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "difficulty normal", "gamemode creative @a"))
                server.runCommand(command);
            server.runOnServer(this::texts);
            root(context, server);
            overTheEdge(context, server);
            seedCrystal(context, server);
            standIn(context, server, "under_the_world", BASE.getX(), -0.5, BASE.getZ());
            standIn(context, server, "lightless", BASE.getX(), -200, BASE.getZ());
            airPocket(context, server);
            lightsOut(context, server);
            standIn(context, server, "event_horizon", BASE.getX(), -420, BASE.getZ());
            rockBottom(context, server);
            unstable(context, server);
            bringEverything(context, server);
            screen(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Advancements test failed: " + failures);
        LOGGER.info("Advancements test passed");
    }

    /** All eleven are in the mod's own tab, with their texts. */
    private void texts(MinecraftServer server) {
        // Arrange
        List<AdvancementHolder> ours = server.getAdvancements().getAllAdvancements().stream()
            .filter(holder -> holder.id().getNamespace().equals(CreateElsewhere.ID)).sorted(Comparator.comparing(holder -> holder.id().getPath()))
            .toList();

        // Act & Assert
        check(ours.size() == NAMES.size() && ours.stream().allMatch(holder -> NAMES.contains(holder.id().getPath())), "the tab has "
            + ours.stream().map(holder -> holder.id().getPath()).toList());
        for (AdvancementHolder holder : ours) {
            DisplayInfo display = holder.value().display().orElseThrow();
            for (var text : List.of(display.title(), display.description()))
                if (!(text.getContents() instanceof TranslatableContents words) || !Language.getInstance().has(words.getKey()))
                    check(false, holder.id() + " has no text for " + text);
            check(server.getAdvancements().tree().get(holder.id()).root().holder().id().equals(id("root")), holder.id().getPath() + " is in the mod's tab");
        }
        check(holder(server, "lights_out").value().display().orElseThrow().hidden(), "Lights Out is hidden until it happens");
    }

    private void root(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            for (BlockPos pos : BlockPos.betweenClosed(BASE.offset(-6, -1, -6), BASE.offset(6, -1, 6)))
                end.setBlockAndUpdate(pos, Blocks.END_STONE.defaultBlockState());
        });
        boolean before = has(server, "root");

        // Act
        teleport(server, BASE.getX() + 0.5, BASE.getY(), BASE.getZ() + 0.5);
        int seconds = secondsUntil(context, server, "root");

        // Assert
        check(!before && has(server, "root"), "the tab opens in the End, after " + seconds + " seconds");
    }

    private void overTheEdge(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerPlayer player = player(s);
            s.getLevel(Level.END).setBlockAndUpdate(CLUSTER, DepthsBlocks.LITTORITE_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP));
            player.setGameMode(GameType.SURVIVAL);
            player.teleportTo(s.getLevel(Level.END), BASE.getX() + 0.5, BASE.getY(), BASE.getZ() + 0.5, Set.of(), -90, 30, true);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        });
        context.waitTicks(10);
        boolean before = has(server, "over_the_edge");

        // Act
        boolean mined = server.computeOnServer(s -> player(s).gameMode.destroyBlock(CLUSTER));
        server.runOnServer(s -> player(s).teleportTo(s.getLevel(Level.END), CLUSTER.getX() + 0.5, CLUSTER.getY(), CLUSTER.getZ() + 0.5, Set.of(), -90, 30, true));
        context.waitTicks(40);

        // Assert
        int dust = server.computeOnServer(s -> player(s).getInventory().countItem(DepthsItems.LITTORITE_DUST));
        check(mined && dust > 0, "the player mines a Littorite cluster and picks up its dust: " + dust);
        check(!before && has(server, "over_the_edge"), "Over the Edge comes with the dust");
        creative(server);
    }

    private void seedCrystal(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            end.setBlockAndUpdate(CHAMBER, Block.updateFromNeighbourShapes(PressureMachines.CRYSTALLIZATION_CHAMBER.defaultBlockState(), end, CHAMBER));
        });
        context.waitTicks(2);
        server.runOnServer(s -> {
            CrystallizationChamberBlockEntity chamber = chamber(s);
            chamber.water().fill(CrystallizationChamberBlockEntity.WATER);
            chamber.add(new ItemStack(DepthsItems.LITTORITE_DUST));
            chamber.fill(4, false);
        });
        context.waitTicks(20);
        boolean growing = server.computeOnServer(s -> chamber(s).growing() != null);
        boolean before = has(server, "seed_crystal");

        // Act
        finish(server, CHAMBER, CrystallizationChamberBlockEntity.CYCLE - 20);
        context.waitTicks(40);

        // Assert
        ItemStack shards = server.computeOnServer(s -> chamber(s).hold().getItem(CrystallizationChamberBlockEntity.SHARDS).copy());
        check(growing && shards.is(DepthsItems.LITTORITE_SHARD), "a chamber 4 blocks away grows a Littorite Shard: " + shards);
        check(!before && has(server, "seed_crystal"), "Seed Crystal comes when the shard is grown");
    }

    /** The game looks where a player is once a second. */
    private void standIn(ClientGameTestContext context, TestServerContext server, String name, double x, double y, double z) {
        // Arrange
        boolean before = has(server, name);

        // Act
        teleport(server, x + 0.5, y, z + 0.5);
        int seconds = secondsUntil(context, server, name);

        // Assert
        check(!before && has(server, name), name + " comes with being at y " + y + ", after " + seconds + " seconds");
    }

    /** A dome turned at 32 RPM blows up a bubble 4 blocks wide, on a floor in the Lightless. */
    private void airPocket(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            for (BlockPos pos : BlockPos.betweenClosed(DOME.offset(-10, -5, -10), DOME.offset(10, 6, 10)))
                end.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            for (BlockPos pos : BlockPos.betweenClosed(DOME.offset(-4, -1, -4), DOME.offset(4, -1, 4)))
                end.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
            end.setBlockAndUpdate(DOME.below(), block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
            ((CreativeMotorBlockEntity) end.getBlockEntity(DOME.below())).generatedSpeed.setValue(32);
            end.setBlockAndUpdate(DOME, LostMachines.VOID_DOME.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        });
        teleport(server, DOME.getX() + 2.5, DOME.getY(), DOME.getZ() + 0.5);
        for (int i = 0; i < 100 && server.computeOnServer(AdvancementsClientGameTest::bubble) < 4; i++)
            context.waitTicks(1);
        double bubble = server.computeOnServer(AdvancementsClientGameTest::bubble);
        context.waitTicks(25);
        boolean before = has(server, "air_pocket");

        // Act
        server.runOnServer(s -> player(s).setGameMode(GameType.SURVIVAL));
        context.waitTicks(25);

        // Assert
        float health = server.computeOnServer(s -> player(s).getHealth());
        check(bubble == 4 && health == 20, "in a bubble of " + bubble + " blocks below -64 the void spares a survival player: " + health);
        check(!before && has(server, "air_pocket"), "Air Pocket comes in the bubble, and not in creative mode");
    }

    /**
     * A False Light just outside the bubble, close enough to bite the player at its edge: there it bites the player, not the
     * bubble, and it can't get in.
     */
    private void lightsOut(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> player(s).teleportTo(s.getLevel(Level.END), DOME.getX() + 0.5 + 4.4, DOME.getY(), DOME.getZ() + 0.5, Set.of(), -90, 0, true));
        context.waitTicks(5);
        boolean sheltered = server.computeOnServer(s -> Domes.shelters(player(s)));
        check(sheltered, "the player stands at the edge of the bubble, still in it");
        if (!sheltered) {
            creative(server);
            return;
        }
        FalseLight light = server.computeOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            FalseLight spawned = DepthsLife.FALSE_LIGHT.create(end, EntitySpawnReason.COMMAND);
            spawned.snapTo(DOME.getX() + 0.5 + 6, DOME.getY() + 0.5 - spawned.getBbHeight() / 2, DOME.getZ() + 0.5, 90, 0);
            end.addFreshEntity(spawned);
            spawned.become(FalseLight.Mood.BITES);
            return spawned;
        });
        boolean before = has(server, "lights_out");

        // Act
        for (int i = 0; i < 60 && server.computeOnServer(s -> player(s).getHealth()) == 20; i++)
            context.waitTicks(1);

        // Assert
        float health = server.computeOnServer(s -> player(s).getHealth());
        check(health < 20, "the False Light bites the player: " + health + " health left");
        check(!before && has(server, "lights_out"), "Lights Out comes with the bite");
        server.runOnServer(s -> {
            light.discard();
            player(s).setHealth(20);
            player(s).getAdvancements().revoke(holder(s, "lights_out"), "lights_out");
        });

        // Arrange
        server.runOnServer(s -> player(s).teleportTo(s.getLevel(Level.END), DOME.getX() + 0.5, DOME.getY(), DOME.getZ() + 0.5, Set.of(), -90, 0, true));
        context.waitTicks(5);
        FalseLight outside = server.computeOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            FalseLight spawned = DepthsLife.FALSE_LIGHT.create(end, EntitySpawnReason.COMMAND);
            spawned.snapTo(DOME.getX() + 0.5 + 5, DOME.getY() + 0.5 - spawned.getBbHeight() / 2, DOME.getZ() + 0.5, 90, 0);
            end.addFreshEntity(spawned);
            spawned.become(FalseLight.Mood.BITES);
            return spawned;
        });
        boolean revoked = !has(server, "lights_out");

        // Act
        for (int i = 0; i < 60 && !has(server, "lights_out"); i++)
            context.waitTicks(1);

        // Assert
        check(revoked && has(server, "lights_out") && server.computeOnServer(s -> player(s).getHealth()) == 20,
            "in the middle of the bubble, Lights Out comes when the False Light bites the bubble, unhurt");
        server.runOnServer(s -> outside.discard());
        creative(server);
    }

    /** A lung mined at the bottom that a player places at -10 atm, and one that a rope pulley sets down. Not one at -9, nor one pumped to -10. */
    private void rockBottom(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        teleport(server, BASE.getX() + 0.5, BASE.getY(), BASE.getZ() + 0.5);
        context.waitTicks(5);
        boolean before = has(server, "rock_bottom");

        // Act
        server.runOnServer(s -> {
            place(player(s), WEAK_LUNG, carried(9, true));
            place(player(s), PUMPED_LUNG, carried(10, false));
        });
        context.waitTicks(5);

        // Assert
        boolean weak = has(server, "rock_bottom");
        check(server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(WEAK_LUNG).is(PressureBlocks.VOID_LUNG)), "the player places a lung at -9 atm");
        int pumped = server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(PUMPED_LUNG).getValue(VoidLungBlock.ATM));
        check(pumped == 10, "and one a pump filled to -10: " + pumped);
        check(!before && !weak, "a lung from the bottom at -9 atm is too weak, and one pumped to -10 was never down there");

        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            end.setBlockAndUpdate(SUNK_LUNG, PressureBlocks.VOID_LUNG.defaultBlockState());
            end.getBlockEntity(SUNK_LUNG).applyComponentsFromItemStack(carried(9.9F, false));
        });
        context.waitTicks(5);
        ItemStack mined = server.computeOnServer(s -> Block.getDrops(s.getLevel(Level.END).getBlockState(SUNK_LUNG), s.getLevel(Level.END), SUNK_LUNG,
            s.getLevel(Level.END).getBlockEntity(SUNK_LUNG)).getFirst());

        // Act
        server.runOnServer(s -> place(player(s), DEEP_LUNG, mined.copy()));
        context.waitTicks(5);

        // Assert
        int needle = server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(DEEP_LUNG).getValue(VoidLungBlock.ATM));
        check(needle == 10 && has(server, "rock_bottom"), "Rock Bottom comes with placing a lung mined at y -500 whose gauge shows -10 atm: " + needle);

        // Arrange
        server.runOnServer(s -> {
            player(s).getAdvancements().revoke(holder(s, "rock_bottom"), "rock_bottom");
            ServerLevel end = s.getLevel(Level.END);
            end.setBlockAndUpdate(LUNG_PULLEY, block("create:rope_pulley").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
            end.setBlockAndUpdate(LUNG_PULLEY.below(), PressureBlocks.VOID_LUNG.defaultBlockState());
            end.getBlockEntity(LUNG_PULLEY.below()).applyComponentsFromItemStack(carried(10, true));
            turn(end, LUNG_PULLEY, -64);
        });
        context.waitTicks(20);
        boolean hung = server.computeOnServer(s -> hangs(s.getLevel(Level.END), LUNG_PULLEY) != null);
        boolean revoked = !has(server, "rock_bottom");

        // Act
        server.runOnServer(s -> turn(s.getLevel(Level.END), LUNG_PULLEY, 64));
        for (int i = 0; i < 200 && server.computeOnServer(s -> hangs(s.getLevel(Level.END), LUNG_PULLEY)) != null; i++)
            context.waitTicks(1);
        context.waitTicks(2);

        // Assert
        needle = server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(LUNG_PULLEY.below()).is(PressureBlocks.VOID_LUNG)
            ? s.getLevel(Level.END).getBlockState(LUNG_PULLEY.below()).getValue(VoidLungBlock.ATM) : -1);
        check(hung && revoked, "a lung at -10 atm hangs on a rope pulley, and Rock Bottom is not there while it hangs");
        check(needle == 10 && has(server, "rock_bottom"), "Rock Bottom comes when the pulley sets the lung down: " + needle);
    }

    private void unstable(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            end.setBlockAndUpdate(DECOMPRESSOR.below(2), block("create:basin").defaultBlockState());
            ((BasinBlockEntity) end.getBlockEntity(DECOMPRESSOR.below(2))).itemCapability.setItem(0, new ItemStack(Items.ENDER_PEARL));
            end.setBlockAndUpdate(DECOMPRESSOR, PressureMachines.DECOMPRESSOR.defaultBlockState());
            decompressor(s).fill(10, false);
        });
        context.waitTicks(40);
        boolean working = server.computeOnServer(s -> decompressor(s).working());
        boolean before = has(server, "unstable");

        // Act
        for (int topped = 0; topped < 2; topped++) {
            server.runOnServer(s -> decompressor(s).fill(10, false));
            context.waitTicks(35);
        }

        // Assert
        check(working, "a Decompressor 4 blocks away pulls a pearl apart");
        check(!before && has(server, "unstable"), "Unstable comes when it is done");
    }

    /** Two gondolas on Umbrite Rope go down to the bottom one after the other: first one in Super Glue, then one in Abyssal Glue. */
    private void bringEverything(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            for (BlockPos pulley : List.of(PLAIN, ABYSSAL))
                build(end, pulley);
        });
        teleport(server, PLAIN.getX() + 8.5, PLAIN.getY(), PLAIN.getZ() + 6.5);
        context.waitTicks(20);
        server.runOnServer(s -> {
            glue(player(s), PLAIN, AllItems.SUPER_GLUE);
            glue(player(s), ABYSSAL, ElsewhereItems.ABYSSAL_GLUE);
            player(s).teleportTo(s.getLevel(Level.END), PLAIN.getX() + 8.5, -472, PLAIN.getZ() + 6.5, Set.of(), 90, 40, true);
            flying(player(s));
        });
        context.waitTicks(20);

        // Act
        double plain = lower(context, server, PLAIN);

        // Assert
        check(plain < Depth.BOTTOM + 32, "a gondola in Super Glue gets to the bottom: y " + plain);
        check(!has(server, "bring_everything"), "it is not enough for Bring Everything");

        // Act
        double abyssal = lower(context, server, ABYSSAL);
        int blocks = server.computeOnServer(s -> hangs(s.getLevel(Level.END), ABYSSAL) == null ? -1
            : (int) hangs(s.getLevel(Level.END), ABYSSAL).getContraption().getBlocks().values().stream().filter(block -> !block.state().isAir()).count());

        // Assert
        check(abyssal < Depth.BOTTOM + 32 && blocks == 18, "a gondola in Abyssal Glue gets to the bottom whole: y " + abyssal + ", " + blocks + " blocks");
        check(has(server, "bring_everything"), "Bring Everything comes with it");
        server.runOnServer(s -> {
            turn(s.getLevel(Level.END), PLAIN, 0);
            turn(s.getLevel(Level.END), ABYSSAL, 0);
        });
    }

    /** Lets it down until it is below where the bottom starts, then slowly on, so it stays a contraption. Where it got to. */
    private static double lower(ClientGameTestContext context, TestServerContext server, BlockPos pulley) {
        server.runOnServer(s -> turn(s.getLevel(Level.END), pulley, -256));
        for (int i = 0; i < 400 && depth(server, pulley) > Depth.BOTTOM + 28; i++)
            context.waitTicks(1);
        server.runOnServer(s -> turn(s.getLevel(Level.END), pulley, -8));
        context.waitTicks(40);
        return depth(server, pulley);
    }

    private static double depth(TestServerContext server, BlockPos pulley) {
        return server.computeOnServer(s -> hangs(s.getLevel(Level.END), pulley) == null ? Double.MAX_VALUE : hangs(s.getLevel(Level.END), pulley).getY());
    }

    /** The tab with all of them done. */
    private void screen(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        boolean all = server.computeOnServer(s -> NAMES.stream().allMatch(name -> player(s).getAdvancements().getOrStartProgress(holder(s, name)).isDone()));
        check(all, "all of them are done");

        // Act
        context.runOnClient(mc -> mc.gui.setScreen(new AdvancementsScreen(mc.player.connection.getAdvancements())));
        context.runOnClient(mc -> mc.player.connection.getAdvancements().setSelectedTab(mc.player.connection.getAdvancements().get(id("root")), true));
        context.waitTicks(5);
        context.runOnClient(mc -> mc.gui.toastManager().clear());
        context.waitTicks(2);

        // Assert
        context.takeScreenshot(TestScreenshotOptions.of("advancements_tab").disableCounterPrefix());
        for (int way : List.of(1, -1)) {
            context.runOnClient(mc -> mc.gui.screen().mouseScrolled(0, 0, way * 100, 0));
            context.waitTicks(2);
            context.takeScreenshot(TestScreenshotOptions.of(way > 0 ? "advancements_tab_start" : "advancements_tab_end").disableCounterPrefix());
        }
        context.runOnClient(mc -> mc.gui.setScreen(null));
    }

    /** Lets the cycle of the machine there be so far along, as if it had run that long. */
    private static void finish(TestServerContext server, BlockPos at, int progress) {
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            CompoundTag saved = end.getBlockEntity(at).saveWithFullMetadata(s.registryAccess());
            saved.putInt("Progress", progress);
            end.setBlockEntity(BlockEntity.loadStatic(at, end.getBlockState(at), saved, s.registryAccess()));
        });
    }

    /** A lung's item holding so much. */
    private static ItemStack carried(float pressure, boolean fromBottom) {
        ItemStack lung = new ItemStack(PressureBlocks.VOID_LUNG);
        lung.set(ElsewhereDataComponents.LUNG_PRESSURE, pressure);
        if (fromBottom)
            lung.set(ElsewhereDataComponents.LUNG_FROM_BOTTOM, true);
        return lung;
    }

    /** The player clicks the top of the block under the spot with that lung. */
    private static void place(ServerPlayer player, BlockPos at, ItemStack lung) {
        player.setItemInHand(InteractionHand.MAIN_HAND, lung);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(at.below()).add(0, 0.5, 0), Direction.UP, at.below(), false)));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    /** A rope pulley with Umbrite Rope, and under it 3x3x2 planks. */
    private static void build(ServerLevel end, BlockPos pulley) {
        for (BlockPos pos : BlockPos.betweenClosed(pulley.offset(-1, -2, -1), pulley.offset(1, -1, 1)))
            end.setBlockAndUpdate(pos, Blocks.SPRUCE_PLANKS.defaultBlockState());
        end.setBlockAndUpdate(pulley, block("create:rope_pulley").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
        ((CrystalRopeItem.Holder) end.getBlockEntity(pulley)).create_elsewhere$rope(new ItemStack(DepthsItems.UMBRITE_ROPE));
    }

    private static void glue(ServerPlayer player, BlockPos pulley, Item glue) {
        BlockPos from = pulley.offset(-1, -2, -1), to = pulley.offset(1, -1, 1);
        player.teleportTo(player.level(), to.getX() + 0.5, to.getY() + 1, to.getZ() + 0.5, Set.of(), 90, 10, true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(glue));
        AllHandle.onSuperGlueSelection(player.connection, new SuperGlueSelectionPacket(from, to));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    /** Turns the pulley there through a creative motor east of it. */
    private static void turn(ServerLevel end, BlockPos pulley, int rpm) {
        BlockPos motor = pulley.east();
        if (!end.getBlockState(motor).is(block("create:creative_motor")))
            end.setBlockAndUpdate(motor, block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        ((CreativeMotorBlockEntity) end.getBlockEntity(motor)).generatedSpeed.setValue(rpm);
    }

    private static AbstractContraptionEntity hangs(Level level, BlockPos pulley) {
        if (!(level.getBlockEntity(pulley) instanceof PulleyBlockEntity rope))
            return null;
        Entity entity = rope.getAttachedContraption();
        return entity instanceof AbstractContraptionEntity hanging && !hanging.isRemoved() ? hanging : null;
    }

    /** How wide the bubble of the dome is, 0 without one. */
    private static double bubble(MinecraftServer server) {
        return Domes.in(server.getLevel(Level.END)).stream().filter(dome -> dome.middle().distanceTo(Vec3.atCenterOf(DOME)) < 1)
            .mapToDouble(Domes.Dome::radius).max().orElse(0);
    }

    private static CrystallizationChamberBlockEntity chamber(MinecraftServer server) {
        return (CrystallizationChamberBlockEntity) server.getLevel(Level.END).getBlockEntity(CHAMBER);
    }

    private static DecompressorBlockEntity decompressor(MinecraftServer server) {
        return (DecompressorBlockEntity) server.getLevel(Level.END).getBlockEntity(DECOMPRESSOR);
    }

    /** Into the End there, in creative mode and flying, so the void neither kills nor drops the player. */
    private static void teleport(TestServerContext server, double x, double y, double z) {
        server.runOnServer(s -> {
            player(s).teleportTo(s.getLevel(Level.END), x, y, z, Set.of(), 0, 0, true);
            flying(player(s));
        });
    }

    private static void creative(TestServerContext server) {
        server.runOnServer(s -> {
            player(s).setGameMode(GameType.CREATIVE);
            flying(player(s));
        });
    }

    private static void flying(ServerPlayer player) {
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
    }

    private static int secondsUntil(ClientGameTestContext context, TestServerContext server, String name) {
        int seconds = 0;
        while (!has(server, name) && seconds < 15) {
            context.waitTicks(20);
            seconds++;
        }
        return seconds;
    }

    private static boolean has(TestServerContext server, String name) {
        return server.computeOnServer(s -> player(s).getAdvancements().getOrStartProgress(holder(s, name)).isDone());
    }

    private static AdvancementHolder holder(MinecraftServer server, String name) {
        return server.getAdvancements().get(id(name));
    }

    private static Identifier id(String path) {
        return CreateElsewhere.asResource(path);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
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
