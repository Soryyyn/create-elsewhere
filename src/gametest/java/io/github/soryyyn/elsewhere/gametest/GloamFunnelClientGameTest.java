package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.api.contraption.BlockMovementChecks;
import com.zurrtum.create.client.catnip.outliner.Outliner;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.ValueSettingsInputHandler;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.kinetics.belt.item.BeltConnectorItem;
import com.zurrtum.create.content.kinetics.belt.transport.BeltInventory;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.depot.DepotBlockEntity;
import com.zurrtum.create.content.logistics.funnel.BeltFunnelBlock.Shape;
import com.zurrtum.create.foundation.blockEntity.behaviour.filtering.ServerFilteringBehaviour;
import com.zurrtum.create.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;
import com.zurrtum.create.foundation.utility.BlockHelper;
import io.github.soryyyn.elsewhere.client.funnel.FunnelLinkLine;
import io.github.soryyyn.elsewhere.funnel.GloamFunnelBlock;
import io.github.soryyyn.elsewhere.funnel.GloamFunnelBlockEntity;
import io.github.soryyyn.elsewhere.funnel.GloamFunnelBlockEntity.Status;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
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
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Gloam Funnels: linking two by clicks, what they let in, how fast, from belts and depots to belts and depots, turning
 * them round, redstone, and what happens when one is gone.
 */
public class GloamFunnelClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200, Y1 = Y + 1;
    /** Two belts side by side that run along z, with a funnel over the middle of each. */
    private static final BlockPos FROM = new BlockPos(0, Y1, 0), TO = new BlockPos(6, Y1, 0);
    private static final int BELT_LENGTH = 6;
    private static final BlockPos SWALLOWS = FROM.offset(0, 1, 3), SPITS = TO.offset(0, 1, 3);
    private static final BlockPos DEPOT = new BlockPos(0, Y1, 12), FAR_DEPOT = new BlockPos(6, Y1, 12),
        TOO_FAR = new BlockPos(0, Y1, 46);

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
                "fill -8 " + Y + " -8 18 " + Y + " 50 minecraft:grass_block",
                "fill -8 " + Y1 + " -8 18 " + (Y + 6) + " 50 minecraft:air",
                "tp @a 3 " + Y1 + " 8"))
                server.runCommand(command);
            context.waitTicks(20);
            server.runOnServer(s -> {
                belt(s.overworld(), FROM);
                belt(s.overworld(), TO);
                for (BlockPos pos : List.of(DEPOT, FAR_DEPOT, TOO_FAR))
                    s.overworld().setBlockAndUpdate(pos, AllBlocks.DEPOT.defaultBlockState());
            });
            context.waitTicks(20);

            testLinking(context, server);
            testBelts(context, server);
            testFilter(context, server);
            testFilterSlot(context, server);
            testPackages(context, server);
            testSpeed(context, server);
            testRedstone(context, server);
            testWrench(context, server);
            testAcross(context, server);
            testDepots(context, server);
            testCopies(context, server);
            testBreaking(context, server);
            testArm(context, server);
            testEjector(context, server);
            testLooks(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Gloam Funnel test failed: " + failures);
        LOGGER.info("Gloam Funnel test passed");
    }

    private void testLinking(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        ItemStack held = new ItemStack(ElsewhereItems.GLOAM_FUNNEL, 2);
        server.runOnServer(s -> {
            check(s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,
                Identifier.parse("create_elsewhere:gloam_funnel"))).isPresent(), "the recipe loads");
            s.overworld().setBlockAndUpdate(FROM.offset(-3, 0, 0), Blocks.STONE.defaultBlockState());
            player(s).setYRot(90);
            // Act
            click(s, FROM.offset(-3, 0, 0), Direction.UP, held);
            click(s, FROM.offset(0, 0, 3), Direction.UP, held);
        });
        context.waitTicks(3);
        // Assert
        server.runOnServer(s -> {
            check(funnel(s, FROM.offset(-3, 1, 0)) == null, "it doesn't stand on stone");
            check(funnel(s, SWALLOWS) != null && shape(s, SWALLOWS) == Shape.PULLING && !funnel(s, SWALLOWS).receives(),
                "on a belt the first one swallows: " + s.overworld().getBlockState(SWALLOWS));
            check(funnel(s, SWALLOWS).status() == Status.UNLINKED, "it isn't linked: " + funnel(s, SWALLOWS).status());
            // Act
            click(s, SWALLOWS, Direction.UP, held);
            check(held.has(ElsewhereDataComponents.FUNNEL_LINK) && funnel(s, SWALLOWS.above()) == null,
                "a click on it with another remembers it");
            click(s, TOO_FAR, Direction.UP, held);
            check(funnel(s, TOO_FAR.above()) == null && held.has(ElsewhereDataComponents.FUNNEL_LINK),
                "more than 32 blocks away it can't be placed");
            click(s, TO.offset(0, 0, 3), Direction.UP, held);
        });
        context.waitTicks(3);
        // Assert
        server.runOnServer(s -> {
            check(funnel(s, SPITS) != null && funnel(s, SPITS).receives() && shape(s, SPITS) == Shape.PUSHING,
                "the second one spits out: " + s.overworld().getBlockState(SPITS));
            check(SPITS.equals(funnel(s, SWALLOWS).partnerPos()) && SWALLOWS.equals(funnel(s, SPITS).partnerPos())
                && funnel(s, SWALLOWS).status() == Status.WORKING, "they are linked: " + funnel(s, SWALLOWS).status());
            check(!held.has(ElsewhereDataComponents.FUNNEL_LINK), "and the item forgets the first");
            click(s, SPITS, Direction.UP, held);
            check(!held.has(ElsewhereDataComponents.FUNNEL_LINK), "a linked one isn't remembered");
            check(!BlockMovementChecks.isMovementAllowed(s.overworld().getBlockState(SPITS), s.overworld(), SPITS),
                "contraptions don't take it");
        });
        check(context.computeOnClient(mc -> mc.level.getBlockEntity(SPITS) instanceof GloamFunnelBlockEntity funnel
            && funnel.receives() && SWALLOWS.equals(funnel.partnerPos())), "the client sees it too");
        check(context.computeOnClient(mc -> !((GloamFunnelBlockEntity) mc.level.getBlockEntity(SPITS)).hasFlap()),
            "no flaps are drawn in front of the Gloam");
    }

    private void testBelts(ClientGameTestContext context, TestServerContext server) {
        // Act
        server.runOnServer(s -> put(s, FROM, new ItemStack(Items.COBBLESTONE, 40)));
        // Assert
        waitUntil(context, server, s -> near(s, TO, Items.COBBLESTONE) == 40, 200, "40 cobblestone come out on the other belt");
        server.runOnServer(s -> {
            check(near(s, FROM, Items.COBBLESTONE) == 0 && funnel(s, SWALLOWS).held().isEmpty(), "and none stay behind");
            clear(s);
        });
    }

    private void testFilter(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            filter(s, SWALLOWS).setFilter(new ItemStack(Items.COBBLESTONE));
            // Act
            put(s, FROM, new ItemStack(Items.DIRT, 5));
        });
        context.waitTicks(80);
        // Assert
        server.runOnServer(s -> {
            check(near(s, FROM, Items.DIRT) == 5 && near(s, TO, Items.DIRT) == 0, "dirt rides past a filter for cobblestone");
            clear(s);
            // Arrange
            filter(s, SWALLOWS).count = 16;
            filter(s, SWALLOWS).upTo = false;
            // Act
            put(s, FROM, new ItemStack(Items.COBBLESTONE, 40));
        });
        context.waitTicks(100);
        // Assert
        server.runOnServer(s -> {
            int passed = near(s, TO, Items.COBBLESTONE), stayed = near(s, FROM, Items.COBBLESTONE);
            check(passed > 0 && passed % 16 == 0 && passed + stayed + funnel(s, SWALLOWS).held().getCount() == 40,
                "set to exactly 16 it takes sixteens of a stack that passes: " + passed + " and " + stayed);
            check(belt(s, TO).getTransportedItems().stream().allMatch(item -> item.stack.getCount() == 16),
                "and they come out as sixteens");
            clear(s);
            // Arrange
            filter(s, SWALLOWS).count = 10;
            filter(s, SWALLOWS).upTo = true;
            // Act
            put(s, FROM, new ItemStack(Items.COBBLESTONE, 40));
        });
        context.waitTicks(100);
        // Assert
        server.runOnServer(s -> {
            check(near(s, TO, Items.COBBLESTONE) >= 10 && belt(s, TO).getTransportedItems().stream()
                .allMatch(item -> item.stack.getCount() <= 10), "set to up to 10 it sends no more than 10 at once");
            clear(s);
            filter(s, SWALLOWS).setFilter(ItemStack.EMPTY);
            filter(s, SWALLOWS).count = 64;
        });
    }

    private void testFilterSlot(ClientGameTestContext context, TestServerContext server) {
        // Act
        clickSlot(context, server, SWALLOWS, new ItemStack(Items.IRON_INGOT));
        clickSlot(context, server, SWALLOWS, new ItemStack(ElsewhereItems.GLOAM_FUNNEL));
        clickSlot(context, server, SPITS, new ItemStack(Items.GOLD_INGOT));
        // Assert
        server.runOnServer(s -> {
            check(filter(s, SWALLOWS).getFilter().is(Items.IRON_INGOT),
                "a click on its slot sets the filter, not with a Gloam Funnel: " + filter(s, SWALLOWS).getFilter());
            check(filter(s, SPITS).getFilter().isEmpty(), "the one that spits out has no slot");
            filter(s, SWALLOWS).setFilter(ItemStack.EMPTY);
            player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
    }

    private void testPackages(ClientGameTestContext context, TestServerContext server) {
        // Act
        server.runOnServer(s -> put(s, FROM, PackageItem.containing(List.of(new ItemStack(Items.COBBLESTONE, 3)))));
        context.waitTicks(80);
        // Assert
        server.runOnServer(s -> {
            check(funnel(s, SWALLOWS).held().isEmpty()
                && belt(s, TO).getTransportedItems().isEmpty(), "a package rides past");
            clear(s);
        });
    }

    /** Single items are gathered, and leave together. */
    private void testSpeed(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(GloamFunnelClientGameTest::clear);
        int[] biggest = {0};
        // Act
        for (int tick = 0; tick < 200; tick++) {
            server.runOnServer(s -> {
                DirectBeltInputBehaviour start = input(s, FROM);
                if (!start.isOccupied(along(s, FROM)))
                    start.handleInsertion(new ItemStack(Items.COBBLESTONE), along(s, FROM), false);
                biggest[0] = Math.max(biggest[0], belt(s, TO).getTransportedItems().stream()
                    .mapToInt(item -> item.stack.getCount()).max().orElse(0));
            });
            context.waitTicks(1);
        }
        // Assert
        check(biggest[0] > 1, "single items on a full belt leave it in stacks: " + biggest[0] + " at most");
        server.runOnServer(s -> {
            check(lying(s, FROM.offset(0, 0, 3), Items.COBBLESTONE) == 0, "and none of them gets past it");
            clear(s);
        });
    }

    private void testRedstone(ClientGameTestContext context, TestServerContext server) {
        context.waitTicks(40);
        for (BlockPos end : List.of(SWALLOWS, SPITS)) {
            // Arrange
            server.runOnServer(s -> {
                clear(s);
                s.overworld().setBlockAndUpdate(end.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            });
            context.waitTicks(15);
            // Act
            server.runOnServer(s -> put(s, FROM, new ItemStack(Items.COBBLESTONE, 7)));
            context.waitTicks(80);
            // Assert
            server.runOnServer(s -> {
                check(near(s, TO, Items.COBBLESTONE) == 0 && near(s, FROM, Items.COBBLESTONE) == 7
                    && funnel(s, SWALLOWS).status() == Status.POWERED, "redstone at " + end + " stops both: "
                    + funnel(s, SWALLOWS).status());
                s.overworld().removeBlock(end.above(), false);
            });
        }
        context.waitTicks(15);
        server.runOnServer(s -> {
            check(funnel(s, SWALLOWS).status() == Status.WORKING, "without it they go on");
            clear(s);
        });
    }

    private void testWrench(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            filter(s, SWALLOWS).setFilter(new ItemStack(Items.COBBLESTONE));
            // Act
            click(s, SPITS, Direction.UP, new ItemStack(AllItems.WRENCH));
        });
        context.waitTicks(3);
        // Assert
        server.runOnServer(s -> {
            check(funnel(s, SWALLOWS).receives() && shape(s, SWALLOWS) == Shape.PUSHING
                && !funnel(s, SPITS).receives() && shape(s, SPITS) == Shape.PULLING, "a wrench on one turns both round");
            check(filter(s, SPITS).getFilter().is(Items.COBBLESTONE) && filter(s, SWALLOWS).getFilter().isEmpty(),
                "the filter goes along");
            put(s, TO, new ItemStack(Items.COBBLESTONE, 9));
        });
        waitUntil(context, server, s -> near(s, FROM, Items.COBBLESTONE) == 9, 200, "items now go the other way");
        // Act
        server.runOnServer(s -> {
            clear(s);
            click(s, SWALLOWS, Direction.UP, new ItemStack(AllItems.WRENCH));
            filter(s, SWALLOWS).setFilter(ItemStack.EMPTY);
        });
        context.waitTicks(3);
        // Assert
        server.runOnServer(s -> check(!funnel(s, SWALLOWS).receives() && funnel(s, SPITS).receives(), "and back again"));
    }

    /** Placed across a belt, they face against it and with it, also when it turns the other way. */
    private void testAcross(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            player(s).setYRot(0);
            pair(s, SWALLOWS, SPITS);
        });
        context.waitTicks(15);
        server.runOnServer(s -> {
            Direction along = along(s, FROM);
            check(shape(s, SWALLOWS) == Shape.RETRACTED && facing(s, SWALLOWS) == along.getOpposite()
                && facing(s, SPITS) == along, "across a belt that runs " + along + " one faces " + facing(s, SWALLOWS)
                + " and the other " + facing(s, SPITS));
            // Act
            put(s, FROM, new ItemStack(Items.COBBLESTONE, 12));
        });
        // Assert
        waitUntil(context, server, s -> near(s, TO, Items.COBBLESTONE) == 12, 200, "they pass items on");
        // Act
        Direction before = server.computeOnServer(s -> along(s, FROM));
        server.runOnServer(s -> {
            clear(s);
            turnBelts(s, 64);
        });
        waitUntil(context, server, s -> along(s, FROM) == before.getOpposite(), 40, "the belt turns the other way");
        context.waitTicks(2);
        server.runOnServer(s -> check(facing(s, SWALLOWS) == before, "it turns with the belt at once"));
        context.waitTicks(40);
        // Assert
        server.runOnServer(s -> {
            check(along(s, FROM) == before.getOpposite() && facing(s, SWALLOWS) == before && facing(s, SPITS)
                == before.getOpposite(), "with the belts the other way round they turn too");
            put(s, FROM.offset(0, 0, BELT_LENGTH), new ItemStack(Items.COBBLESTONE, 13));
        });
        waitUntil(context, server, s -> near(s, TO, Items.COBBLESTONE) == 13, 200, "and still pass items on");
        server.runOnServer(s -> {
            clear(s);
            turnBelts(s, -64);
        });
        context.waitTicks(40);
    }

    private void testDepots(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> pair(s, DEPOT.above(), FAR_DEPOT.above()));
        context.waitTicks(15);
        // Act
        server.runOnServer(s -> put(s, DEPOT, new ItemStack(Items.COBBLESTONE, 64)));
        // Assert
        waitUntil(context, server, s -> onDepot(s, FAR_DEPOT).getCount() == 64, 100, "from depot to depot");
        // Act
        for (int i = 0; i < 2; i++) {
            waitUntil(context, server, s -> onDepot(s, DEPOT).isEmpty(), 100, "the depot is empty again");
            server.runOnServer(s -> put(s, DEPOT, new ItemStack(Items.COBBLESTONE, 64)));
        }
        context.waitTicks(80);
        // Assert
        server.runOnServer(s -> {
            check(onDepot(s, FAR_DEPOT).getCount() == 64 && funnel(s, DEPOT.above()).held().getCount() == 64
                && onDepot(s, DEPOT).getCount() == 64, "a full depot holds it up: " + onDepot(s, FAR_DEPOT) + ", "
                + funnel(s, DEPOT.above()).held() + ", " + onDepot(s, DEPOT));
            check(funnel(s, DEPOT.above()).status() == Status.NO_ROOM && funnel(s, FAR_DEPOT.above()).status()
                == Status.NO_ROOM, "and goggles say so at both ends: " + funnel(s, FAR_DEPOT.above()).status());
            // Act
            depot(s, FAR_DEPOT).removeHeldItem();
        });
        waitUntil(context, server, s -> onDepot(s, FAR_DEPOT).getCount() == 64 && onDepot(s, DEPOT).isEmpty(), 100,
            "once there is room it goes on");
        // Act
        server.runOnServer(s -> {
            check(funnel(s, DEPOT.above()).held().getCount() == 64, "with the last stack in it");
            click(s, DEPOT.above(), Direction.UP, new ItemStack(AllItems.WRENCH));
        });
        // Assert
        waitUntil(context, server, s -> onDepot(s, DEPOT).getCount() == 64, 100,
            "turned round, it spits out again what was in it");
    }

    /** Copies made by commands and schematics have no partner, and don't take that of the first. */
    private void testCopies(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos cloned = new BlockPos(10, Y1, 12), printed = new BlockPos(12, Y1, 12);
        server.runOnServer(s -> {
            player(s).setYRot(90);
            pair(s, SWALLOWS, SPITS);
            for (BlockPos pos : List.of(cloned, printed))
                s.overworld().setBlockAndUpdate(pos, AllBlocks.DEPOT.defaultBlockState());
        });
        context.waitTicks(5);
        // Act
        server.runCommand("clone " + at(SPITS) + " " + at(SPITS) + " " + at(cloned.above()));
        server.runOnServer(s -> {
            BlockState state = s.overworld().getBlockState(SPITS);
            BlockHelper.placeSchematicBlock(s.overworld(), state, printed.above(), null,
                BlockHelper.prepareBlockEntityData(s.overworld(), state, funnel(s, SPITS)));
        });
        context.waitTicks(25);
        // Assert
        server.runOnServer(s -> {
            for (BlockPos pos : List.of(cloned, printed))
                check(funnel(s, pos.above()) != null && !funnel(s, pos.above()).isLinked() && funnel(s, pos.above())
                    .receives(), "the copy at " + pos + " spits out and has no partner");
            check(funnel(s, SWALLOWS).isLinked() && funnel(s, SPITS).isLinked(), "the first two keep theirs");
            for (BlockPos pos : List.of(cloned, printed)) {
                s.overworld().removeBlock(pos.above(), false);
                s.overworld().removeBlock(pos, false);
            }
        });
    }

    private void testBreaking(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            clear(s);
            depot(s, DEPOT).removeHeldItem();
            depot(s, FAR_DEPOT).setHeldItem(new TransportedItemStack(new ItemStack(Items.DIRT)));
            pair(s, DEPOT.above(), FAR_DEPOT.above());
            clear(s);
            put(s, DEPOT, new ItemStack(Items.COBBLESTONE, 20));
        });
        waitUntil(context, server, s -> funnel(s, DEPOT.above()).held().getCount() == 20, 60, "20 wait in it");
        // Act
        server.runOnServer(s -> s.overworld().removeBlock(FAR_DEPOT, false));
        context.waitTicks(15);
        // Assert
        server.runOnServer(s -> {
            check(funnel(s, FAR_DEPOT.above()) == null && lying(s, FAR_DEPOT, ElsewhereItems.GLOAM_FUNNEL) == 1,
                "without its depot it breaks and drops itself: " + lying(s, FAR_DEPOT, ElsewhereItems.GLOAM_FUNNEL));
            check(funnel(s, DEPOT.above()).status() == Status.UNLINKED && funnel(s, DEPOT.above()).held().getCount() == 20,
                "the other one is alone and keeps the 20");
            // Act
            s.overworld().setBlockAndUpdate(FAR_DEPOT, AllBlocks.DEPOT.defaultBlockState());
            ItemStack held = new ItemStack(ElsewhereItems.GLOAM_FUNNEL);
            click(s, DEPOT.above(), Direction.UP, held);
            click(s, FAR_DEPOT, Direction.UP, held);
        });
        // Assert
        waitUntil(context, server, s -> onDepot(s, FAR_DEPOT).getCount() == 20, 60, "linked to a new one, it passes them on");
        // Act
        server.runOnServer(s -> put(s, DEPOT, new ItemStack(Items.COBBLESTONE, 30)));
        waitUntil(context, server, s -> funnel(s, DEPOT.above()).held().getCount() == 30, 60, "30 more wait in it");
        server.runOnServer(s -> s.overworld().destroyBlock(DEPOT.above(), true));
        context.waitTicks(3);
        // Assert
        server.runOnServer(s -> {
            check(lying(s, DEPOT, Items.COBBLESTONE) == 30, "broken, it drops what is in it: "
                + lying(s, DEPOT, Items.COBBLESTONE));
            check(!funnel(s, FAR_DEPOT.above()).isLinked(), "and its partner knows at once");
            clear(s);
        });
    }

    /** A Mechanical Arm puts items into the one that swallows, and the filter goes to a partner that is linked later. */
    private void testArm(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            depot(s, DEPOT).removeHeldItem();
            depot(s, FAR_DEPOT).removeHeldItem();
            ItemStack held = new ItemStack(ElsewhereItems.GLOAM_FUNNEL, 2);
            for (BlockPos pos : List.of(DEPOT.above(), FAR_DEPOT.above()))
                s.overworld().removeBlock(pos, false);
            click(s, DEPOT, Direction.UP, held);
            filter(s, DEPOT.above()).setFilter(new ItemStack(Items.COBBLESTONE));
            click(s, DEPOT.above(), Direction.UP, new ItemStack(AllItems.WRENCH));
            // Act
            click(s, DEPOT.above(), Direction.UP, held);
            click(s, FAR_DEPOT, Direction.UP, held);
            // Assert
            check(filter(s, FAR_DEPOT.above()).getFilter().is(Items.COBBLESTONE) && !funnel(s, FAR_DEPOT.above()).receives(),
                "a filter set before linking goes to the one that swallows");
            // Act
            BlockPos target = FAR_DEPOT.above();
            ArmInteractionPoint point = ArmInteractionPoint.create(s.overworld(), target, s.overworld().getBlockState(target));
            ItemStack cobblestone = new ItemStack(Items.COBBLESTONE, 12);
            check(point.insert(null, cobblestone, true).isEmpty()
                && point.insert(null, new ItemStack(Items.DIRT), true).getCount() == 1,
                "an arm finds room for what passes the filter");
            check(point.insert(null, cobblestone, false).isEmpty(), "and puts all 12 in");
        });
        // Assert
        waitUntil(context, server, s -> onDepot(s, DEPOT).getCount() == 12, 60, "they come out at the other end");
        server.runOnServer(s -> depot(s, DEPOT).removeHeldItem());
    }

    /** A Weighted Ejector keeps all of a stack that is only taken in part, so the funnel takes all or nothing. */
    private void testEjector(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            s.overworld().removeBlock(DEPOT.above(), false);
            s.overworld().setBlockAndUpdate(DEPOT, AllBlocks.WEIGHTED_EJECTOR.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
            depot(s, FAR_DEPOT).setHeldItem(new TransportedItemStack(new ItemStack(Items.DIRT)));
        });
        context.waitTicks(3);
        server.runOnServer(s -> {
            pair(s, DEPOT.above(), FAR_DEPOT.above());
            // Act
            InvManipulationBehaviour throat =
                BlockEntityBehaviour.get(s.overworld(), DEPOT.above(), InvManipulationBehaviour.TYPE);
            ItemStack first = throat.insert(new ItemStack(Items.COBBLESTONE, 60)),
                second = throat.insert(new ItemStack(Items.COBBLESTONE, 5));
            // Assert
            check(first.isEmpty() && second.getCount() == 5 && funnel(s, DEPOT.above()).held().getCount() == 60,
                "on a Weighted Ejector it takes 60, and none of 5 more: " + second);
            s.overworld().removeBlock(DEPOT.above(), false);
            s.overworld().setBlockAndUpdate(DEPOT, AllBlocks.DEPOT.defaultBlockState());
            depot(s, FAR_DEPOT).removeHeldItem();
            clear(s);
        });
        context.waitTicks(3);
    }

    private void testLooks(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        ItemStack held = new ItemStack(ElsewhereItems.GLOAM_FUNNEL);
        server.runOnServer(s -> {
            player(s).setItemSlot(EquipmentSlot.HEAD, new ItemStack(AllItems.GOGGLES));
            filter(s, SWALLOWS).setFilter(new ItemStack(Items.COBBLESTONE));
            put(s, FROM, new ItemStack(Items.COBBLESTONE, 32));
            look(player(s), new Vec3(3, Y1, 5.5), Vec3.atCenterOf(SWALLOWS));
        });
        context.waitTicks(30);
        // Assert
        check(hasLine(context), "with goggles a line shows its partner");
        context.takeScreenshot("gloam_funnel_goggles");
        // Act
        server.runOnServer(s -> {
            click(s, FAR_DEPOT.above(), Direction.UP, held);
            player(s).setItemInHand(InteractionHand.MAIN_HAND, held);
            look(player(s), new Vec3(2.5, Y1, 10), Vec3.atCenterOf(DEPOT));
        });
        context.waitTicks(10);
        // Assert
        check(hasLine(context), "a line runs from the one the item remembers to where the next goes");
        context.takeScreenshot("gloam_funnel_linking");
        // Act
        server.runOnServer(s -> look(player(s), new Vec3(1.5, Y1, 44), Vec3.atCenterOf(TOO_FAR)));
        context.waitTicks(10);
        // Assert
        check(hasLine(context), "also where it is too far");
        context.takeScreenshot("gloam_funnel_too_far");
        server.runOnServer(s -> {
            player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player(s).setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            look(player(s), new Vec3(3.5, Y1 + 1, 8), Vec3.atCenterOf(SWALLOWS).add(3, 0, 0));
        });
        context.waitTicks(15);
        context.takeScreenshot("gloam_funnel_pair");
    }

    private static boolean hasLine(ClientGameTestContext context) {
        return context.computeOnClient(mc -> Outliner.getInstance().getOutlines().containsKey(FunnelLinkLine.SLOT));
    }

    /** Puts two in place of what is there, the first one swallowing, and links them. */
    private static void pair(MinecraftServer s, BlockPos first, BlockPos second) {
        ItemStack held = new ItemStack(ElsewhereItems.GLOAM_FUNNEL, 2);
        for (BlockPos pos : List.of(first, second))
            s.overworld().removeBlock(pos, false);
        click(s, first.below(), Direction.UP, held);
        click(s, first, Direction.UP, held);
        click(s, second.below(), Direction.UP, held);
    }

    /** A click of the player on the server. */
    private static void click(MinecraftServer s, BlockPos pos, Direction face, ItemStack held) {
        ServerPlayer player = player(s);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        player.gameMode.useItemOn(player, s.overworld(), held, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos).add(face.getUnitVec3().scale(0.5)), face, pos, false));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    /** What a click of the player on the filter's slot does on their side and on the server's. */
    private static void clickSlot(ClientGameTestContext context, TestServerContext server, BlockPos pos, ItemStack held) {
        server.runOnServer(s -> {
            player(s).setItemInHand(InteractionHand.MAIN_HAND, held.copy());
            Vec3 slot = Vec3.atBottomCenterOf(pos).add(0, 12 / 16.0, 0);
            look(player(s), slot.add(facing(s, pos).getUnitVec3().scale(2)).subtract(0, player(s).getEyeHeight(), 0), slot);
        });
        context.waitTicks(5);
        context.runOnClient(mc -> ValueSettingsInputHandler.onBlockActivated(mc.level, mc.player,
            InteractionHand.MAIN_HAND, (BlockHitResult) mc.hitResult));
        context.waitTicks(10);
    }

    private static void belt(ServerLevel level, BlockPos start) {
        BlockPos end = start.offset(0, 0, BELT_LENGTH);
        for (BlockPos pos : List.of(start, end))
            level.setBlockAndUpdate(pos,
                AllBlocks.SHAFT.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        BeltConnectorItem.createBelts(level, start, end);
        level.setBlockAndUpdate(start.east(), AllBlocks.CREATIVE_MOTOR.defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.WEST));
        ((CreativeMotorBlockEntity) level.getBlockEntity(start.east())).generatedSpeed.setValue(-64);
    }

    private static void turnBelts(MinecraftServer s, int rpm) {
        for (BlockPos belt : List.of(FROM, TO))
            ((CreativeMotorBlockEntity) s.overworld().getBlockEntity(belt.east())).generatedSpeed.setValue(rpm);
    }

    private static BeltInventory belt(MinecraftServer s, BlockPos pos) {
        return ((BeltBlockEntity) s.overworld().getBlockEntity(pos)).getControllerBE().getInventory();
    }

    private static Direction along(MinecraftServer s, BlockPos pos) {
        return ((BeltBlockEntity) s.overworld().getBlockEntity(pos)).getMovementFacing();
    }

    private static DirectBeltInputBehaviour input(MinecraftServer s, BlockPos pos) {
        return BlockEntityBehaviour.get(s.overworld(), pos, DirectBeltInputBehaviour.TYPE);
    }

    private void put(MinecraftServer s, BlockPos pos, ItemStack stack) {
        Direction side = s.overworld().getBlockEntity(pos) instanceof BeltBlockEntity belt ? belt.getMovementFacing()
            : Direction.UP;
        ItemStack rest = input(s, pos).handleInsertion(stack.copy(), side, false);
        check(rest.isEmpty(), "put " + stack + " on " + s.overworld().getBlockState(pos).getBlock());
    }

    /** How many are on that belt, or fell off its end. */
    private static int near(MinecraftServer s, BlockPos belt, Item item) {
        return belt(s, belt).getTransportedItems().stream().filter(moved -> moved.stack.is(item))
            .mapToInt(moved -> moved.stack.getCount()).sum() + lying(s, belt.offset(0, 0, 3), item);
    }

    private static int lying(MinecraftServer s, BlockPos pos, Item item) {
        return s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2.4, 3, 8)).stream()
            .filter(entity -> entity.getItem().is(item)).mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    private static void clear(MinecraftServer s) {
        for (BlockPos pos : List.of(FROM, TO)) {
            belt(s, pos).getTransportedItems().clear();
            ((BeltBlockEntity) s.overworld().getBlockEntity(pos)).getControllerBE().notifyUpdate();
        }
        s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(FROM).inflate(60)).forEach(Entity::discard);
    }

    private static DepotBlockEntity depot(MinecraftServer s, BlockPos pos) {
        return (DepotBlockEntity) s.overworld().getBlockEntity(pos);
    }

    private static ItemStack onDepot(MinecraftServer s, BlockPos pos) {
        TransportedItemStack held = depot(s, pos).getHeldItem();
        return held == null ? ItemStack.EMPTY : held.stack;
    }

    private static ServerFilteringBehaviour filter(MinecraftServer s, BlockPos pos) {
        return funnel(s, pos).getBehaviour(ServerFilteringBehaviour.TYPE);
    }

    private static GloamFunnelBlockEntity funnel(MinecraftServer s, BlockPos pos) {
        return s.overworld().getBlockState(pos).is(ElsewhereBlocks.GLOAM_FUNNEL)
            && s.overworld().getBlockEntity(pos) instanceof GloamFunnelBlockEntity funnel ? funnel : null;
    }

    private static Shape shape(MinecraftServer s, BlockPos pos) {
        return s.overworld().getBlockState(pos).getValue(GloamFunnelBlock.SHAPE);
    }

    private static Direction facing(MinecraftServer s, BlockPos pos) {
        return s.overworld().getBlockState(pos).getValue(GloamFunnelBlock.HORIZONTAL_FACING);
    }

    private static String at(BlockPos pos) {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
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
