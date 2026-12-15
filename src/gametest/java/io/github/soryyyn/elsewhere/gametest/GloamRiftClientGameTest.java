package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.Create;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.content.redstone.link.LinkHandler;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.gel.GelContents;
import io.github.soryyyn.elsewhere.gel.GelCubes;
import io.github.soryyyn.elsewhere.gloam.GloamTank;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.rift.GloamRiftBlock;
import io.github.soryyyn.elsewhere.rift.GloamRiftBlockEntity;
import io.github.soryyyn.elsewhere.rift.GloamRiftBlockEntity.Status;
import io.github.soryyyn.elsewhere.rift.GloamRiftEdgeBlock;
import io.github.soryyyn.elsewhere.rift.GloamRiftEdgeBlockEntity;
import io.github.soryyyn.elsewhere.rift.RiftDirection;
import io.github.soryyyn.elsewhere.rift.RiftDirectory;
import io.github.soryyyn.elsewhere.rift.RiftInventory;
import io.github.soryyyn.elsewhere.rift.RiftPart;
import io.github.soryyyn.elsewhere.rift.RiftSplit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Gloam Rifts: placing and breaking the 3x3, what opens and closes one, its upkeep, how it shares out, and items to the
 * Nether and back with nobody there.
 */
public class GloamRiftClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200, Y1 = Y + 1;
    /** The fronts, all facing south. */
    private static final BlockPos SENDER = new BlockPos(0, Y1, 0), NEAR = new BlockPos(6, Y1, 0),
        FAR = new BlockPos(12, Y1, 0), NETHER = new BlockPos(1000, 101, 1000);
    private static final BlockPos SPARE = new BlockPos(0, Y1, 10);

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
                "gamemode creative @a",
                "fill -8 " + Y + " -8 18 " + Y + " 16 minecraft:grass_block",
                "fill -8 " + Y1 + " -8 18 " + (Y + 8) + " 16 minecraft:air",
                "setblock -3 " + Y1 + " -2 minecraft:oak_log", "setblock 3 " + Y1 + " -3 minecraft:bricks",
                "setblock -2 " + Y1 + " -4 minecraft:moss_block",
                "tp @a 0 " + Y1 + " 5",
                "execute in minecraft:the_nether run forceload add 996 996 1004 1004"))
                server.runCommand(command);
            waitUntil(context, server, s -> s.getLevel(Level.NETHER).isLoaded(NETHER), 200, "the Nether spot loads");
            for (String command : List.of(
                "execute in minecraft:the_nether run fill 996 100 996 1004 100 1004 minecraft:netherrack",
                "execute in minecraft:the_nether run fill 996 101 996 1004 104 1004 minecraft:air"))
                server.runCommand(command);

            testPlacing(context, server);

            server.runOnServer(s -> {
                for (BlockPos pos : List.of(SENDER, NEAR, FAR))
                    place(s.overworld(), pos);
                place(s.getLevel(Level.NETHER), NETHER);
            });
            context.waitTicks(10);
            testOpening(context, server);
            testSlots(context, server);
            testSharing(context, server);
            testOtherDimension(context, server);
            testUpkeep(context, server);
            testReloadedFront(server);

            server.runOnServer(s -> {
                rift(s, SENDER).gloam().fill(ElsewhereConfig.RIFT_TANK_MB);
                wait(rift(s, SENDER), 0, RiftInventory.WAITING_SLOTS);
                look(player(s), new Vec3(2.6, Y1 + 1.9, 2.9), new Vec3(0.5, Y1 + 0.6, -0.5));
            });
            context.waitTicks(75);
            context.takeScreenshot("gloam_rift");
        }
        if (!failures.isEmpty())
            throw new AssertionError("Gloam Rift test failed: " + failures);
        LOGGER.info("Gloam Rift test passed");
    }

    private void testPlacing(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            check(s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,
                Identifier.parse("create_elsewhere:mechanical_crafting/gloam_rift"))).isPresent(), "the recipe loads");
            place(s.overworld(), SPARE);
        });
        context.waitTicks(4);
        server.runOnServer(s -> {
            check(blocks(s) == 9, "one block places all nine: " + blocks(s));
            s.overworld().destroyBlock(SPARE.north(2).east(), true, player(s));
        });
        context.waitTicks(3);
        server.runOnServer(s -> {
            check(blocks(s) == 0, "breaking a corner breaks them all: " + blocks(s) + " left");
            check(dropped(s, ElsewhereItems.GLOAM_RIFT) == 1, "and drops one Rift: "
                + dropped(s, ElsewhereItems.GLOAM_RIFT));
            place(s.overworld(), SPARE);
        });
        context.waitTicks(4);
        server.runOnServer(s -> {
            rift(s, SPARE).inventory.setItem(RiftInventory.ARRIVED, new ItemStack(Items.EMERALD, 7));
            player(s).gameMode.destroyBlock(SPARE.north());
        });
        context.waitTicks(3);
        server.runOnServer(s -> {
            check(blocks(s) == 0, "in creative too: " + blocks(s) + " left");
            check(dropped(s, ElsewhereItems.GLOAM_RIFT) == 1, "without dropping a Rift");
            check(dropped(s, Items.EMERALD) == 7, "but with what was in it: " + dropped(s, Items.EMERALD));
            s.overworld().setBlockAndUpdate(SPARE.north(2), Blocks.STONE.defaultBlockState());
            place(s.overworld(), SPARE);
        });
        context.waitTicks(3);
        server.runOnServer(s -> {
            check(blocks(s) == 0, "without room it doesn't stay: " + blocks(s) + " left");
            check(s.overworld().getBlockState(SPARE.north(2)).is(Blocks.STONE), "and replaces nothing");
            s.overworld().setBlockAndUpdate(SPARE.north(2), Blocks.AIR.defaultBlockState());
            place(s.overworld(), SPARE);
        });
        testCopying(context, server);
    }

    private void testCopying(ClientGameTestContext context, TestServerContext server) {
        BlockPos corner = SPARE.offset(-1, 0, -2), cloned = new BlockPos(5, Y1, 8);
        context.waitTicks(3);
        server.runOnServer(s -> s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(SPARE).inflate(20))
            .forEach(ItemEntity::discard));
        server.runCommand("clone " + at(corner) + " " + at(corner.offset(2, 0, 2)) + " " + at(cloned));
        for (Rotation rotation : Rotation.values())
            server.runOnServer(s -> {
                StructureTemplate template = new StructureTemplate();
                template.fillFromWorld(s.overworld(), corner, new Vec3i(3, 1, 3), false, List.of());
                BlockPos origin = turnedCenter(rotation).subtract(StructureTemplate.transform(new BlockPos(1, 0, 1),
                    Mirror.NONE, rotation, BlockPos.ZERO));
                template.placeInWorld(s.overworld(), origin, origin, new StructurePlaceSettings().setRotation(rotation),
                    s.overworld().getRandom(), Block.UPDATE_CLIENTS);
            });
        context.waitTicks(4);
        server.runOnServer(s -> {
            check(isWhole(s, cloned.offset(1, 0, 1)), "a cloned Rift is whole");
            for (Rotation rotation : Rotation.values())
                check(isWhole(s, turnedCenter(rotation)), "a structure turned " + rotation + " is whole");
            check(dropped(s, ElsewhereItems.GLOAM_RIFT) == 0, "and none of them dropped a Rift: "
                + dropped(s, ElsewhereItems.GLOAM_RIFT));
            s.overworld().destroyBlock(SPARE, false);
            s.overworld().destroyBlock(cloned.offset(1, 0, 2), false);
        });
        for (Rotation rotation : Rotation.values()) {
            BlockPos center = turnedCenter(rotation);
            server.runCommand("fill " + at(center.offset(-1, 0, -1)) + " " + at(center.offset(1, 0, 1)) + " minecraft:air");
        }
    }

    private static BlockPos turnedCenter(Rotation rotation) {
        return new BlockPos(-4 + 5 * rotation.ordinal(), Y1 + 4, 9);
    }

    private static String at(BlockPos pos) {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }

    /** Whether one front and its eight edges, each in its place, stand round {@code center}. */
    private static boolean isWhole(MinecraftServer s, BlockPos center) {
        BlockPos front = null;
        for (RiftPart part : RiftPart.values())
            if (s.overworld().getBlockEntity(part.from(center)) instanceof GloamRiftBlockEntity rift
                && rift.center().equals(center))
                front = part.from(center);
        for (RiftPart part : RiftPart.values()) {
            BlockPos pos = part.from(center);
            if (front == null || !pos.equals(front)
                && !front.equals(GloamRiftEdgeBlock.front(s.overworld(), pos, s.overworld().getBlockState(pos))))
                return false;
        }
        return true;
    }

    /** A chute keeps the inventory of the edge it stands at, also when the front comes back as a new block entity. */
    private void testReloadedFront(TestServerContext server) {
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            GloamRiftEdgeBlockEntity edge = (GloamRiftEdgeBlockEntity) level.getBlockEntity(FAR.north(2));
            GloamRiftBlockEntity old = rift(s, FAR);
            check(edge.inventory.getItem(0) == old.inventory.getItem(0), "an edge shows the front's slots");
            level.removeBlockEntity(FAR);
            level.setBlockEntity(new GloamRiftBlockEntity(FAR, level.getBlockState(FAR)));
            ItemStack sent = box(new ItemStack(Items.STICK));
            edge.inventory.setItem(3, sent);
            check(ItemStack.matches(rift(s, FAR).inventory.getItem(3), sent) && old.inventory.getItem(3).isEmpty(),
                "after the front is loaded anew, the edge fills the new one");
            rift(s, FAR).inventory.clearContent();
            FluidStack gloam = new FluidStack(ElsewhereFluids.GLOAM, 500 * GloamTank.MB);
            check(edge.gloam.insert(gloam) == 500 * GloamTank.MB && rift(s, FAR).gloam().millibuckets() == 500,
                "and a pipe at the edge fills its tank: " + rift(s, FAR).gloam().millibuckets() + " mB");
        });
    }

    private void testOpening(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            for (BlockPos pos : List.of(SENDER, NEAR, FAR))
                rift(s, pos).gloam().fill(1000);
        });
        context.waitTicks(10);
        server.runOnServer(s -> {
            check(rift(s, SENDER).status() == Status.NO_CHANNEL, "closed without a frequency: " + rift(s, SENDER).status());
            check(RiftDirectory.get(s).receivers(rift(s, SENDER).channel(), rift(s, SENDER).globalPos()).isEmpty(),
                "empty slots connect nothing");
            tune(rift(s, SENDER), RiftDirection.SEND);
            tune(rift(s, NEAR), RiftDirection.RECEIVE);
            tune(rift(s, FAR), RiftDirection.RECEIVE);
        });
        context.waitTicks(10);
        server.runOnServer(s -> {
            GloamRiftBlockEntity rift = rift(s, SENDER);
            check(rift.status() == Status.IDLE, "open with Gloam and a frequency: " + rift.status());
            for (RiftPart part : RiftPart.values())
                check(s.overworld().getBlockState(part.from(rift.center())).getValue(GloamRiftBlock.OPEN),
                    part + " shows it open");
            check(rift.receivers() == 2, "it counts the Rifts that receive: " + rift.receivers());
            check(!Create.REDSTONE_LINK_NETWORK_HANDLER.networksIn(s.overworld())
                .containsKey(rift.frequency().getNetworkKey()), "it isn't on the redstone network");
            s.overworld().setBlockAndUpdate(SENDER.north(3), Blocks.REDSTONE_BLOCK.defaultBlockState());
        });
        context.waitTicks(10);
        server.runOnServer(s -> {
            check(rift(s, SENDER).status() == Status.POWERED, "a signal at its back closes it: " + rift(s, SENDER).status());
            check(!s.overworld().getBlockState(SENDER.north()).getValue(GloamRiftEdgeBlock.OPEN), "and shows it closed");
            s.overworld().setBlockAndUpdate(SENDER.north(3), Blocks.AIR.defaultBlockState());
        });
        context.waitTicks(10);
        server.runOnServer(s -> check(rift(s, SENDER).status() == Status.IDLE, "it opens again without the signal"));
    }

    /** The client finds the frequency slots where the plates are. */
    private void testSlots(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CLOCK)));
        context.waitTicks(5);
        boolean hit = context.computeOnClient(mc -> LinkHandler.onBlockActivated(mc.level, mc.player,
            InteractionHand.MAIN_HAND, new BlockHitResult(new Vec3(SENDER.getX() + 3.25 / 16, Y1 + 6 / 16.0,
                SENDER.getZ() + 1), Direction.SOUTH, SENDER, false)) != null);
        context.waitTicks(10);
        server.runOnServer(s -> {
            check(hit && rift(s, SENDER).channel().first().getStack().is(Items.CLOCK),
                "a click on the left slot sets the first item: " + rift(s, SENDER).channel().first().getStack());
            check(rift(s, SENDER).receivers() == 0, "and leaves the others");
            tune(rift(s, SENDER), RiftDirection.SEND);
            player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
    }

    private void testSharing(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            DirectBeltInputBehaviour belt = BlockEntityBehaviour.get(s.overworld(), SENDER.north(2),
                DirectBeltInputBehaviour.TYPE);
            check(belt.handleInsertion(new ItemStack(Items.IRON_INGOT, 64), Direction.SOUTH, false).getCount() == 64,
                "loose items don't go in");
            check(belt.handleInsertion(box(new ItemStack(Items.IRON_INGOT, 64)), Direction.SOUTH, false).isEmpty()
                && rift(s, SENDER).inventory.count(true) == 1, "a belt puts a package in at the back");
            wait(rift(s, SENDER), 1, 4);
        });
        waitUntil(context, server, s -> rift(s, SENDER).inventory.count(true) == 0, 200, "four packages leave");
        server.runOnServer(s -> {
            check(arrived(s, NEAR) == 2 && arrived(s, FAR) == 2,
                "round robin: " + arrived(s, NEAR) + " and " + arrived(s, FAR));
            check(ItemStorage.SIDED.find(s.overworld(), NEAR.north(), Direction.DOWN) != null,
                "a funnel can take them out of the middle");
            fill(rift(s, NEAR));
            wait(rift(s, SENDER), 0, 2);
        });
        waitUntil(context, server, s -> arrived(s, FAR) == 4, 120, "it skips the full one");
        server.runOnServer(s -> {
            fill(rift(s, FAR));
            wait(rift(s, SENDER), 0, 1);
        });
        context.waitTicks(ElsewhereConfig.RIFT_SEND_TICKS + 10);
        server.runOnServer(s -> {
            check(rift(s, SENDER).status() == Status.FULL && rift(s, SENDER).inventory.count(true) == 1,
                "all full: the package waits (" + rift(s, SENDER).status() + ")");
            rift(s, NEAR).inventory.clearContent();
            rift(s, FAR).inventory.clearContent();
            rift(s, SENDER).mode().set(RiftDirection.SEND, RiftSplit.NEAREST);
            wait(rift(s, SENDER), 0, 3);
        });
        waitUntil(context, server, s -> arrived(s, NEAR) == 3, 160, "nearest first");
        server.runOnServer(s -> {
            rift(s, NEAR).mode().set(RiftDirection.SEND, RiftSplit.ROUND_ROBIN);
            rift(s, FAR).mode().set(RiftDirection.SEND, RiftSplit.ROUND_ROBIN);
            wait(rift(s, SENDER), 0, 1);
        });
        context.waitTicks(ElsewhereConfig.RIFT_SEND_TICKS + 10);
        server.runOnServer(s -> check(rift(s, SENDER).status() == Status.NO_RECEIVER
            && rift(s, SENDER).inventory.count(true) == 1, "nobody receives: it waits (" + rift(s, SENDER).status() + ")"));
    }

    private void testOtherDimension(ClientGameTestContext context, TestServerContext server) {
        ItemStack cube = box(GelCubes.filled(GelContents.of(new FluidStack(Fluids.LAVA, GelContents.BUCKET),
            GelContents.MAX_BUCKETS)));
        server.runOnServer(s -> {
            rift(s, SENDER).inventory.clearContent();
            GloamRiftBlockEntity there = rift(s, Level.NETHER, NETHER);
            there.gloam().fill(1000);
            tune(there, RiftDirection.BOTH);
        });
        context.waitTicks(10);
        server.runCommand("execute in minecraft:the_nether run forceload remove all");
        waitUntil(context, server, s -> !s.getLevel(Level.NETHER).isLoaded(NETHER), 600, "the Nether Rift unloads");
        context.waitTicks(200);
        server.runOnServer(s -> check(!s.getLevel(Level.NETHER).isLoaded(NETHER), "and stays unloaded"));
        server.runOnServer(s -> rift(s, SENDER).inventory.setItem(0, cube.copy()));
        waitUntil(context, server, s -> rift(s, SENDER).inventory.count(true) == 0, 200, "a package with a Gel Cube leaves for it");
        server.runOnServer(s -> {
            GloamRiftBlockEntity there = rift(s, Level.NETHER, NETHER);
            ItemStack got = there.inventory.getItem(RiftInventory.ARRIVED);
            check(ItemStack.matches(got, cube), "it arrives with its lava: " + got);
            check(there.inventory.count(true) == 0, "and isn't sent back");
            there.inventory.setItem(RiftInventory.ARRIVED, ItemStack.EMPTY);
            rift(s, SENDER).mode().set(RiftDirection.BOTH, RiftSplit.ROUND_ROBIN);
            there.inventory.setItem(0, cube.copy());
        });
        waitUntil(context, server, s -> ItemStack.matches(rift(s, SENDER).inventory.getItem(RiftInventory.ARRIVED), cube),
            100, "and it comes back from the Nether");
        server.runOnServer(s -> {
            rift(s, SENDER).inventory.clearContent();
            fill(rift(s, Level.NETHER, NETHER));
            wait(rift(s, SENDER), 0, 1);
        });
        waitUntil(context, server, s -> !s.getLevel(Level.NETHER).isLoaded(NETHER), 300, "a full receiver unloads");
        waitUntil(context, server, s -> s.getLevel(Level.NETHER).isLoaded(NETHER),
            ElsewhereConfig.RIFT_RETRY_FULL_TICKS + 40, "and is woken again later, to get rid of what it holds");
        context.waitTicks(10);
        server.runOnServer(s -> rift(s, Level.NETHER, NETHER).inventory.clearContent());
        waitUntil(context, server, s -> rift(s, SENDER).inventory.count(true) == 0, 120, "then the package goes through");
        server.runOnServer(s -> {
            rift(s, Level.NETHER, NETHER).inventory.clearContent();
            rift(s, Level.NETHER, NETHER).gloam().setFluid(FluidStack.EMPTY);
        });
        context.waitTicks(10);
        server.runOnServer(s -> {
            check(rift(s, Level.NETHER, NETHER).status() == Status.NO_GLOAM, "without Gloam it closes");
            wait(rift(s, SENDER), 0, 1);
        });
        context.waitTicks(ElsewhereConfig.RIFT_SEND_TICKS + 10);
        server.runOnServer(s -> {
            check(rift(s, SENDER).inventory.count(true) == 1, "and takes nothing: the package waits");
            rift(s, SENDER).inventory.clearContent();
        });
    }

    private void testUpkeep(ClientGameTestContext context, TestServerContext server) {
        int[] before = new int[1];
        long[] since = new long[1];
        server.runOnServer(s -> {
            tune(rift(s, NEAR), RiftDirection.RECEIVE);
            before[0] = rift(s, NEAR).gloam().millibuckets();
            since[0] = s.overworld().getGameTime();
        });
        context.waitTicks(400);
        server.runOnServer(s -> {
            int burnt = before[0] - rift(s, NEAR).gloam().millibuckets();
            long seconds = (s.overworld().getGameTime() - since[0]) / 20;
            check(Math.abs(burnt - seconds) <= 1, "a receiver burns 1 mB a second: " + burnt + " in " + seconds + " s");
        });
    }

    private static void place(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, ElsewhereBlocks.GLOAM_RIFT.defaultBlockState()
            .setValue(GloamRiftBlock.FACING, Direction.SOUTH));
    }

    private static void tune(GloamRiftBlockEntity rift, RiftDirection direction) {
        rift.frequency().setFrequency(true, new ItemStack(Items.ENDER_PEARL));
        rift.frequency().setFrequency(false, new ItemStack(Items.AMETHYST_SHARD));
        rift.mode().set(direction, RiftSplit.ROUND_ROBIN);
    }

    private static void fill(GloamRiftBlockEntity rift) {
        for (int slot = RiftInventory.ARRIVED; slot < RiftInventory.SIZE; slot++)
            rift.inventory.setItem(slot, box(new ItemStack(Items.DIRT)));
    }

    private static ItemStack box(ItemStack stack) {
        return PackageItem.containing(List.of(stack));
    }

    /** Packages of gold into the waiting slots {@code from} up to {@code to}. */
    private static void wait(GloamRiftBlockEntity rift, int from, int to) {
        for (int slot = from; slot < to; slot++)
            rift.inventory.setItem(slot, box(new ItemStack(Items.GOLD_INGOT, 64)));
    }

    private static int arrived(MinecraftServer s, BlockPos pos) {
        return rift(s, pos).inventory.count(false);
    }

    /** How many of the spare Rift's nine blocks are there. */
    private static int blocks(MinecraftServer s) {
        int count = 0;
        for (RiftPart part : RiftPart.values())
            if (s.overworld().getBlockEntity(part.from(SPARE.north())) != null)
                count++;
        return count;
    }

    private static int dropped(MinecraftServer s, Item item) {
        return s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(SPARE).inflate(6)).stream()
            .filter(entity -> entity.getItem().is(item)).mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    private static GloamRiftBlockEntity rift(MinecraftServer s, BlockPos pos) {
        return rift(s, Level.OVERWORLD, pos);
    }

    private static GloamRiftBlockEntity rift(MinecraftServer s, ResourceKey<Level> dimension, BlockPos pos) {
        return s.getLevel(dimension).getBlockEntity(pos) instanceof GloamRiftBlockEntity rift ? rift : null;
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static void look(ServerPlayer player, Vec3 feet, Vec3 target) {
        Vec3 d = target.subtract(feet.add(0, player.getEyeHeight(), 0));
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(player.level(), feet.x, feet.y, feet.z, Set.of(),
            (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG),
            (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG), true);
    }

    private void check(boolean ok, String what) {
        if (ok)
            LOGGER.info("ok: {}", what);
        else {
            LOGGER.error("FAILED: {}", what);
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
}
