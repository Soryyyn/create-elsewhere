package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.Create;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.catnip.outliner.Outliner;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.kinetics.belt.item.BeltConnectorItem;
import com.zurrtum.create.content.kinetics.crafter.MechanicalCraftingRecipe;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.depot.DepotBlockEntity;
import com.zurrtum.create.content.logistics.depot.EjectorBlockEntity;
import com.zurrtum.create.content.logistics.funnel.FunnelBlock;
import com.zurrtum.create.foundation.utility.BlockHelper;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.client.gullet.GloamGulletTooltipBehaviour;
import io.github.soryyyn.elsewhere.client.gullet.GulletPreview;
import io.github.soryyyn.elsewhere.client.gullet.GulletScreen;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlock;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity.Status;
import io.github.soryyyn.elsewhere.gullet.GloamGulletEdgeBlock;
import io.github.soryyyn.elsewhere.gullet.GloamGulletEdgeBlockEntity;
import io.github.soryyyn.elsewhere.gullet.GulletDirection;
import io.github.soryyyn.elsewhere.gullet.GulletInventory;
import io.github.soryyyn.elsewhere.gullet.GulletPart;
import io.github.soryyyn.elsewhere.gullet.GulletSplit;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Gloam Gullets: placing and breaking the 3x3, what opens and closes one, how it shares out, sending by address, its
 * screen, and packages between dimensions, which wait while the other end isn't loaded, also over a restart.
 */
public class GloamGulletClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200, Y1 = Y + 1;
    /** The fronts, all facing south. */
    private static final BlockPos SENDER = new BlockPos(0, Y1, 0), NEAR = new BlockPos(6, Y1, 0),
        FAR = new BlockPos(12, Y1, 0), NETHER = new BlockPos(1000, 101, 1000);
    private static final BlockPos BELT = new BlockPos(0, Y1, -7), EJECTOR = new BlockPos(-6, Y1, -1),
        FUNNEL = new BlockPos(14, Y1, -1), CHUTE = new BlockPos(6, Y, -1), BARREL = new BlockPos(12, Y - 2, -1);
    private static final BlockPos SPARE = new BlockPos(0, Y1, 10);

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        TestWorldSave save;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            save = singleplayer.getWorldSave();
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

            testPreview(context, server);
            testPlacing(context, server);
            testPrinting(context, server);

            server.runOnServer(s -> {
                for (BlockPos pos : List.of(SENDER, NEAR, FAR))
                    place(s.overworld(), pos);
                place(s.getLevel(Level.NETHER), NETHER);
            });
            context.waitTicks(10);
            testOpening(context, server);
            testSharing(context, server);
            testRandom(context, server);
            testTogether(context, server);
            testMachines(context, server);
            testOtherDimension(context, server);
            testEnd(context, server);
            testAddresses(context, server);
            testScreen(context, server);
            testReloadedFront(server);

            server.runOnServer(s -> {
                wait(gullet(s, SENDER), 0, GulletInventory.WAITING_SLOTS);
                look(player(s), new Vec3(2.6, Y1 + 1.9, 2.9), new Vec3(0.5, Y1 + 0.6, -0.5));
            });
            context.waitTicks(75);
            context.takeScreenshot("gloam_gullet");
        }
        try (TestSingleplayerContext singleplayer = save.open()) {
            testRestarted(context, singleplayer.getServer());
        }
        if (!failures.isEmpty())
            throw new AssertionError("Gloam Gullet test failed: " + failures);
        LOGGER.info("Gloam Gullet test passed");
    }

    /** Holding a Gullet shows one where it would go (see the screenshots), and what is in the way. */
    private void testPreview(ClientGameTestContext context, TestServerContext server) {
        BlockPos inTheWay = SPARE.north(2).east();
        server.runOnServer(s -> {
            player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ElsewhereItems.GLOAM_GULLET));
            lookAtSpare(s);
        });
        context.waitTicks(15);
        check(outlines(context).isEmpty(), "nothing is in the way of a Gullet: " + outlines(context));
        context.takeScreenshot("gloam_gullet_preview");
        server.runOnServer(s -> s.overworld().setBlockAndUpdate(inTheWay, Blocks.OAK_LOG.defaultBlockState()));
        context.waitTicks(15);
        check(outlines(context).equals(Set.of(GulletPreview.inTheWay(inTheWay))),
            "a log in the way is marked: " + outlines(context));
        context.takeScreenshot("gloam_gullet_preview_blocked");
        server.runOnServer(s -> {
            s.overworld().removeBlock(inTheWay, false);
            player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
        context.waitTicks(15);
        check(outlines(context).isEmpty(), "an empty hand shows nothing: " + outlines(context));
    }

    /** From the front of a Gullet at {@link #SPARE} to the floor under its middle. */
    private static void lookAtSpare(MinecraftServer s) {
        look(player(s), Vec3.atBottomCenterOf(SPARE).add(0, 0, 2.5), Vec3.atBottomCenterOf(SPARE.north()));
    }

    private static Set<Object> outlines(ClientGameTestContext context) {
        return context.computeOnClient(client -> Set.copyOf(Outliner.getInstance().getOutlines().keySet()));
    }

    private void testPlacing(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            check(s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,
                Identifier.parse("create_elsewhere:mechanical_crafting/gloam_gullet")))
                .map(recipe -> ((MechanicalCraftingRecipe) recipe.value()).raw().ingredients().stream()
                    .filter(slot -> Ingredient.testOptionalIngredient(slot, new ItemStack(ElsewhereItems.COAGULATED_GLOAM)))
                    .count()).orElse(0L) == 4, "the recipe takes 4 Coagulated Gloam");
            lookAtSpare(s);
            click(s, SPARE.north().below(), new ItemStack(ElsewhereItems.GLOAM_GULLET));
        });
        context.waitTicks(4);
        server.runOnServer(s -> {
            check(blocks(s) == 9, "one item places all nine: " + blocks(s));
            check(isWhole(s, SPARE.north()) && gullet(s, SPARE) != null,
                "round the targeted block, with the front towards the player");
            s.overworld().destroyBlock(SPARE.north(2).east(), true, player(s));
        });
        context.waitTicks(3);
        server.runOnServer(s -> {
            check(blocks(s) == 0, "breaking a corner breaks them all: " + blocks(s) + " left");
            check(dropped(s, ElsewhereItems.GLOAM_GULLET) == 1, "and drops one Gullet: "
                + dropped(s, ElsewhereItems.GLOAM_GULLET));
            s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(SPARE).inflate(6)).forEach(Entity::discard);
            place(s.overworld(), SPARE);
        });
        context.waitTicks(4);
        server.runOnServer(s -> {
            gullet(s, SPARE).inventory.setItem(GulletInventory.ARRIVED, new ItemStack(Items.EMERALD, 7));
            player(s).gameMode.destroyBlock(SPARE.north());
        });
        context.waitTicks(3);
        server.runOnServer(s -> {
            check(blocks(s) == 0, "in creative too: " + blocks(s) + " left");
            check(dropped(s, ElsewhereItems.GLOAM_GULLET) == 0, "without dropping a Gullet: "
                + dropped(s, ElsewhereItems.GLOAM_GULLET));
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
            check(isWhole(s, cloned.offset(1, 0, 1)), "a cloned Gullet is whole");
            for (Rotation rotation : Rotation.values())
                check(isWhole(s, turnedCenter(rotation)), "a structure turned " + rotation + " is whole");
            check(dropped(s, ElsewhereItems.GLOAM_GULLET) == 0, "and none of them dropped a Gullet: "
                + dropped(s, ElsewhereItems.GLOAM_GULLET));
            s.overworld().destroyBlock(SPARE, false);
            s.overworld().destroyBlock(cloned.offset(1, 0, 2), false);
        });
        for (Rotation rotation : Rotation.values()) {
            BlockPos center = turnedCenter(rotation);
            server.runCommand("fill " + at(center.offset(-1, 0, -1)) + " " + at(center.offset(1, 0, 1)) + " minecraft:air");
        }
    }

    /** A Gullet printed from a schematic of an open one has no Gloam, and looks like it. */
    private void testPrinting(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos center = SPARE.north(), whole = turnedCenter(Rotation.NONE), front = turnedCenter(Rotation.CLOCKWISE_180);
        server.runOnServer(s -> place(s.overworld(), SPARE));
        context.waitTicks(4);
        server.runOnServer(s -> gullet(s, SPARE).activate());
        context.waitTicks(4);
        server.runOnServer(s -> check(open(s, center) == 9, "the Gullet to print is open: " + open(s, center) + " of 9"));
        // Act
        server.runOnServer(s -> {
            for (GulletPart part : GulletPart.values())
                print(s.overworld(), part.from(center), part.from(whole));
            // a Schematicannon skips the edges, as they have no item
            print(s.overworld(), SPARE, front.south());
        });
        context.waitTicks(10);
        // Assert
        server.runOnServer(s -> {
            for (BlockPos printed : List.of(whole, front)) {
                String how = printed.equals(whole) ? "printed whole" : "printed by its front";
                check(isWhole(s, printed), "a Gullet " + how + " is whole");
                check(open(s, printed) == 0, "and looks closed: " + open(s, printed) + " of 9 open");
                check(!gullet(s, printed.south()).isActive(), "and has no Gloam");
                gullet(s, printed.south()).activate();
            }
        });
        context.waitTicks(4);
        server.runOnServer(s -> {
            for (BlockPos printed : List.of(whole, front)) {
                check(open(s, printed) == 9, "Gloam opens it: " + open(s, printed) + " of 9");
                s.overworld().destroyBlock(printed.south(), false);
            }
            s.overworld().destroyBlock(SPARE, false);
        });
        context.waitTicks(3);
    }

    private static void print(ServerLevel level, BlockPos from, BlockPos to) {
        BlockState state = level.getBlockState(from);
        BlockHelper.placeSchematicBlock(level, state, to, null,
            BlockHelper.prepareBlockEntityData(level, state, level.getBlockEntity(from)));
    }

    /** How many of the nine blocks round {@code center} look open. */
    private static long open(MinecraftServer s, BlockPos center) {
        return Stream.of(GulletPart.values()).map(part -> s.overworld().getBlockState(part.from(center)))
            .filter(state -> state.getValueOrElse(GloamGulletBlock.OPEN, false)).count();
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
        for (GulletPart part : GulletPart.values())
            if (s.overworld().getBlockEntity(part.from(center)) instanceof GloamGulletBlockEntity gullet
                && gullet.center().equals(center))
                front = part.from(center);
        for (GulletPart part : GulletPart.values()) {
            BlockPos pos = part.from(center);
            if (front == null || !pos.equals(front)
                && !front.equals(GloamGulletEdgeBlock.front(s.overworld(), pos, s.overworld().getBlockState(pos))))
                return false;
        }
        return true;
    }

    /** A chute keeps the inventory of the edge it stands at, also when the front comes back as a new block entity. */
    private void testReloadedFront(TestServerContext server) {
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            GloamGulletEdgeBlockEntity edge = (GloamGulletEdgeBlockEntity) level.getBlockEntity(FAR.north(2));
            GloamGulletBlockEntity old = gullet(s, FAR);
            check(edge.inventory(Direction.UP).getItem(0) == old.inventory.getItem(0), "an edge shows the front's slots");
            level.removeBlockEntity(FAR);
            level.setBlockEntity(new GloamGulletBlockEntity(FAR, level.getBlockState(FAR)));
            ItemStack sent = box(new ItemStack(Items.STICK));
            edge.inventory(Direction.UP).setItem(3, sent);
            check(ItemStack.matches(gullet(s, FAR).inventory.getItem(3), sent) && old.inventory.getItem(3).isEmpty(),
                "after the front is loaded anew, the edge fills the new one");
            gullet(s, FAR).inventory.clearContent();
        });
    }

    private void testOpening(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            check(gullet(s, SENDER).status() == Status.NO_GLOAM, "closed without Gloam: " + gullet(s, SENDER).status());
            for (BlockPos pos : List.of(SENDER, NEAR.north(2), FAR.north().east()))
                click(s, pos, new ItemStack(ElsewhereFluids.BUCKET_OF_GLOAM));
        });
        context.waitTicks(10);
        server.runOnServer(s -> {
            for (BlockPos pos : List.of(SENDER, NEAR, FAR))
                check(gullet(s, pos).status() == Status.IDLE && !gullet(s, pos).receives(),
                    "a Bucket of Gloam opens it, on any of its blocks, but nobody can find it: " + gullet(s, pos).status());
            gullet(s, NEAR).setMode(GulletDirection.RECEIVE, GulletSplit.ROUND_ROBIN);
        });
        context.waitTicks(5);
        server.runOnServer(s -> {
            check(gullet(s, NEAR).status() == Status.UNSET, "only receiving, it needs items or an address: "
                + gullet(s, NEAR).status());
            tune(gullet(s, SENDER), GulletDirection.SEND);
            tune(gullet(s, NEAR), GulletDirection.RECEIVE);
            tune(gullet(s, FAR), GulletDirection.RECEIVE);
        });
        context.waitTicks(10);
        server.runOnServer(s -> {
            GloamGulletBlockEntity gullet = gullet(s, SENDER);
            check(gullet.status() == Status.IDLE, "open with two items: " + gullet.status());
            ItemStack named = new ItemStack(Items.ENDER_PEARL);
            named.set(DataComponents.CUSTOM_NAME, Component.literal("Named"));
            link(gullet, new ItemStack(Items.CLOCK), ItemStack.EMPTY);
            link(gullet, named, new ItemStack(Items.AMETHYST_SHARD));
            check(gullet.channel().first().getStack().getComponentsPatch().isEmpty()
                && gullet.channel().equals(gullet(s, NEAR).channel()), "a link keeps only which item it is");
            for (GulletPart part : GulletPart.values())
                check(s.overworld().getBlockState(part.from(gullet.center())).getValue(GloamGulletBlock.OPEN),
                    part + " shows it open");
            check(gullet.receivers() == 2, "it counts the Gullets that receive: " + gullet.receivers());
            check(!Create.REDSTONE_LINK_NETWORK_HANDLER.networksIn(s.overworld())
                .containsKey(gullet.frequency().getNetworkKey()), "it isn't on the redstone network");
            s.overworld().setBlockAndUpdate(SENDER.north(3), Blocks.REDSTONE_BLOCK.defaultBlockState());
        });
        context.waitTicks(10);
        server.runOnServer(s -> {
            check(gullet(s, SENDER).status() == Status.POWERED, "a signal at its back closes it: " + gullet(s, SENDER).status());
            check(!s.overworld().getBlockState(SENDER.north()).getValue(GloamGulletEdgeBlock.OPEN), "and shows it closed");
            s.overworld().setBlockAndUpdate(SENDER.north(3), Blocks.AIR.defaultBlockState());
        });
        context.waitTicks(10);
        server.runOnServer(s -> check(gullet(s, SENDER).status() == Status.IDLE, "it opens again without the signal"));
        check(context.computeOnClient(mc -> {
            var sound = mc.getSoundManager().getSoundEvent(ElsewhereSounds.GLOAM_GULLET_OPEN.location());
            return sound != null && sound.getWeight() == 3 && sound.getSubtitle() != null;
        }), "a Gloam Gullet opens with one of three sounds, with a subtitle");
        check(context.computeOnClient(mc -> {
            var sound = mc.getSoundManager().getSoundEvent(ElsewhereSounds.GLOAM_GULLET_CLOSE.location());
            return sound != null && sound.getWeight() == 3 && sound.getSubtitle() != null;
        }), "a Gloam Gullet closes at one of three pitches, with a subtitle");
        check(context.computeOnClient(mc -> Stream.of(ElsewhereSounds.GLOAM_GULLET_LAND,
                ElsewhereSounds.GLOAM_GULLET_SEND, ElsewhereSounds.GLOAM_GULLET_RECEIVE)
            .map(event -> mc.getSoundManager().getSoundEvent(event.location()))
            .allMatch(sound -> sound != null && sound.getWeight() == 3 && sound.getSubtitle() != null)),
            "landing, sending and receiving a package each have a sound at three pitches, with a subtitle");
    }

    private void testSharing(ClientGameTestContext context, TestServerContext server) {
        context.waitTicks(ElsewhereConfig.GULLET_SEND_TICKS);
        server.runOnServer(s -> {
            DirectBeltInputBehaviour belt = BlockEntityBehaviour.get(s.overworld(), SENDER.north(2),
                DirectBeltInputBehaviour.TYPE);
            check(belt.handleInsertion(new ItemStack(Items.IRON_INGOT, 64), Direction.SOUTH, false).getCount() == 64,
                "loose items don't go in");
            check(belt.handleInsertion(box(new ItemStack(Items.IRON_INGOT, 64)), Direction.SOUTH, false).isEmpty()
                && arrived(s, NEAR) + arrived(s, FAR) == 1, "a belt puts a package in at the back, and it goes at once");
            wait(gullet(s, SENDER), 1, 4);
        });
        waitUntil(context, server, s -> gullet(s, SENDER).inventory.count(true) == 0, 200, "four packages leave");
        server.runOnServer(s -> {
            check(arrived(s, NEAR) == 2 && arrived(s, FAR) == 2,
                "round robin: " + arrived(s, NEAR) + " and " + arrived(s, FAR));
            check(!ItemStorage.SIDED.find(s.overworld(), NEAR.north(), Direction.DOWN).supportsExtraction()
                || !gullet(s, NEAR).inventory(Direction.DOWN).canTakeItemThroughFace(GulletInventory.ARRIVED,
                    gullet(s, NEAR).inventory.getItem(GulletInventory.ARRIVED), Direction.DOWN), "nothing pulls them out");
            ItemStack one = box(new ItemStack(Items.COAL));
            check(gullet(s, SENDER).inventory(Direction.UP).countSpace(one, 1, Direction.UP) == 1
                && gullet(s, SENDER).inventory(Direction.DOWN).countSpace(one, 1, Direction.DOWN) == 0,
                "they go in at the top and not at the bottom");
            check(gullet(s, NEAR).drops() == 0 && !gullet(s, NEAR).hasOutlet(), "and none falls out onto the ground");
            fill(gullet(s, NEAR));
            wait(gullet(s, SENDER), 0, 2);
        });
        waitUntil(context, server, s -> arrived(s, FAR) == 4, 120, "it skips the full one");
        server.runOnServer(s -> {
            fill(gullet(s, FAR));
            wait(gullet(s, SENDER), 0, 1);
        });
        context.waitTicks(ElsewhereConfig.GULLET_SEND_TICKS + 10);
        server.runOnServer(s -> {
            check(gullet(s, SENDER).status() == Status.FULL && gullet(s, SENDER).inventory.count(true) == 1,
                "all full: the package waits (" + gullet(s, SENDER).status() + ")");
            gullet(s, NEAR).inventory.clearContent();
            gullet(s, FAR).inventory.clearContent();
            gullet(s, SENDER).setMode(GulletDirection.SEND, GulletSplit.NEAREST);
            wait(gullet(s, SENDER), 0, 3);
        });
        waitUntil(context, server, s -> arrived(s, NEAR) == 3, 160, "nearest first");
        server.runOnServer(s -> {
            gullet(s, NEAR).setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
            gullet(s, FAR).setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
            wait(gullet(s, SENDER), 0, 1);
        });
        context.waitTicks(ElsewhereConfig.GULLET_SEND_TICKS + 10);
        server.runOnServer(s -> check(gullet(s, SENDER).status() == Status.NO_RECEIVER
            && gullet(s, SENDER).inventory.count(true) == 1, "nobody receives: it waits (" + gullet(s, SENDER).status() + ")"));
    }

    private void testRandom(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            GlobalPos here = gullet(s, SENDER).globalPos(), near = gullet(s, NEAR).globalPos(),
                far = gullet(s, FAR).globalPos();
            Random random = new Random(4);
            long nearFirst = IntStream.range(0, 1000)
                .filter(i -> GulletSplit.RANDOM.order(List.of(near, far), here, near, random).getFirst().equals(near))
                .count();
            check(nearFirst > 400 && nearFirst < 600, "random: the near one is first " + nearFirst + " times in 1000");
            for (BlockPos pos : List.of(SENDER, NEAR, FAR))
                gullet(s, pos).inventory.clearContent();
            tune(gullet(s, NEAR), GulletDirection.RECEIVE);
            tune(gullet(s, FAR), GulletDirection.RECEIVE);
            gullet(s, SENDER).setMode(GulletDirection.SEND, GulletSplit.RANDOM);
            wait(gullet(s, SENDER), 0, 3);
        });
        waitUntil(context, server, s -> arrived(s, NEAR) + arrived(s, FAR) == 3, 160, "three packages sent at random arrive");
    }

    /** Two Gullets send to one at the same moment, then three packages are thrown into one together. */
    private void testTogether(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            for (BlockPos pos : List.of(SENDER, NEAR, FAR))
                gullet(s, pos).inventory.clearContent();
            tune(gullet(s, SENDER), GulletDirection.RECEIVE);
            tune(gullet(s, NEAR), GulletDirection.SEND);
            tune(gullet(s, FAR), GulletDirection.SEND);
            wait(gullet(s, NEAR), 0, 1);
            wait(gullet(s, FAR), 0, 1);
        });
        waitUntil(context, server, s -> arrived(s, SENDER) == 2, 60, "two Gullets send to one together");
        context.waitTicks(ElsewhereConfig.GULLET_SEND_TICKS);
        server.runOnServer(s -> {
            gullet(s, SENDER).inventory.clearContent();
            gullet(s, NEAR).setMode(GulletDirection.RECEIVE, GulletSplit.ROUND_ROBIN);
            gullet(s, FAR).setMode(GulletDirection.RECEIVE, GulletSplit.ROUND_ROBIN);
            tune(gullet(s, SENDER), GulletDirection.SEND);
            for (int i = -1; i <= 1; i++)
                s.overworld().addFreshEntity(PackageEntity.fromItemStack(s.overworld(),
                    new Vec3(0.5 + i, Y1 + 2, -0.5), box(new ItemStack(Items.GOLD_INGOT, 2 + i))));
        });
        waitUntil(context, server, s -> inPool(s) == 0, 12, "three thrown in together all go in at once");
        waitUntil(context, server, s -> arrived(s, NEAR) + arrived(s, FAR) == 3, 70, "and are sent quickly");
    }

    /** From a running belt and a Weighted Ejector out of the bottom into a chute, a hopper and a barrel further down. */
    private void testMachines(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (BlockPos pos : List.of(SENDER, NEAR, FAR))
                gullet(s, pos).inventory.clearContent();
            tune(gullet(s, SENDER), GulletDirection.SEND);
            for (int z : new int[] {-7, -3})
                level.setBlockAndUpdate(new BlockPos(0, Y1, z),
                    AllBlocks.SHAFT.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
            BeltConnectorItem.createBelts(level, BELT, new BlockPos(0, Y1, -3));
            motor(level, BELT.east(), Direction.WEST);
            level.setBlockAndUpdate(EJECTOR, AllBlocks.WEIGHTED_EJECTOR.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
            motor(level, EJECTOR.north(), Direction.SOUTH);
            ((EjectorBlockEntity) level.getBlockEntity(EJECTOR)).setTarget(6, 0);
            level.setBlockAndUpdate(FUNNEL, AllBlocks.ANDESITE_FUNNEL.defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST).setValue(FunnelBlock.EXTRACTING, true));
            level.setBlockAndUpdate(CHUTE.below(), Blocks.BARREL.defaultBlockState());
            level.setBlockAndUpdate(CHUTE, AllBlocks.CHUTE.defaultBlockState());
            level.setBlockAndUpdate(BARREL.above(2), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(BARREL, Blocks.BARREL.defaultBlockState());
        });
        context.waitTicks(80);
        ItemStack onBelt = box(new ItemStack(Items.COPPER_INGOT, 5)), thrown = box(new ItemStack(Items.IRON_INGOT, 6));
        server.runOnServer(s -> {
            check(input(s, BELT).handleInsertion(onBelt.copy(), Direction.SOUTH, false).isEmpty(), "the belt takes a package");
            check(gullet(s, SENDER).inventory.count(true) == 0, "and carries it for a while");
        });
        waitUntil(context, server, s -> arrived(s, NEAR) + arrived(s, FAR) + taken(s) == 1, 200,
            "the belt brings it into the Gullet, which sends it");
        waitUntil(context, server, s -> input(s, EJECTOR).handleInsertion(thrown.copy(), Direction.SOUTH, false).isEmpty(),
            200, "the Weighted Ejector takes a package");
        waitUntil(context, server, s -> arrived(s, NEAR) + arrived(s, FAR) + taken(s) == 2, 200,
            "it throws it into the middle of the Gullet, which sends it");
        waitUntil(context, server, s -> taken(s) == 2, 200, "one falls into a chute and one into a barrel two blocks further down");
        server.runOnServer(s -> {
            List<ItemStack> out = new ArrayList<>(in(s, BARREL));
            out.addAll(in(s, CHUTE.below()));
            check(in(s, BARREL).size() == 1 && out.size() == 2, "one each: " + out);
            check(atFunnel(s).isEmpty(), "and a funnel at the side gets none: " + atFunnel(s));
            check(out.stream().anyMatch(stack -> ItemStack.matches(stack, onBelt))
                && out.stream().anyMatch(stack -> ItemStack.matches(stack, thrown)), "with what was packed: " + out);
            check(s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(SENDER).inflate(8)).stream()
                .noneMatch(entity -> entity.getX() < 4), "and nothing lies beside the sender");
            s.overworld().setBlockAndUpdate(CHUTE.below(), Blocks.AIR.defaultBlockState());
            s.overworld().setBlockAndUpdate(CHUTE, Blocks.HOPPER.defaultBlockState());
            gullet(s, FAR).setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
        });
        context.waitTicks(20);
        boolean[] landed = {false};
        for (int i = 0; i < 4; i++)
            waitUntil(context, server, s -> input(s, EJECTOR).handleInsertion(thrown.copy(), Direction.SOUTH, false)
                .isEmpty(), 200, "the ejector takes the next");
        waitUntil(context, server, s -> {
            landed[0] |= inPool(s) > 0;
            return held((Container) s.overworld().getBlockEntity(CHUTE)).size() == 4;
        }, 500, "all four it throws go in, and fall out into a hopper");
        check(!landed[0], "the pool takes them out of the air before they land");
        testPool(context, server, thrown);
        testQueue(context, server);
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (int z = -7; z <= -3; z++)
                level.setBlockAndUpdate(new BlockPos(0, Y1, z), Blocks.AIR.defaultBlockState());
            for (BlockPos pos : List.of(BELT.east(), EJECTOR, EJECTOR.north(), FUNNEL))
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            ((Container) level.getBlockEntity(CHUTE)).clearContent();
            level.setBlockAndUpdate(CHUTE, Blocks.GRASS_BLOCK.defaultBlockState());
            level.setBlockAndUpdate(BARREL, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(BARREL.above(2), Blocks.GRASS_BLOCK.defaultBlockState());
            gullet(s, NEAR).inventory.clearContent();
            tune(gullet(s, NEAR), GulletDirection.SEND);
        });
    }

    /** A Gullet that can't send fills up, then packages stay on the belt and in a hopper. */
    private void testQueue(ClientGameTestContext context, TestServerContext server) {
        BlockPos hopper = SENDER.north().east().above();
        server.runOnServer(s -> {
            gullet(s, NEAR).setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
            gullet(s, FAR).setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
            gullet(s, SENDER).inventory.clearContent();
            wait(gullet(s, SENDER), 0, GulletInventory.WAITING_SLOTS - 1);
        });
        for (int i = 0; i < 3; i++) {
            server.runOnServer(s -> check(input(s, BELT).handleInsertion(box(new ItemStack(Items.COAL)), Direction.SOUTH,
                false).isEmpty(), "the belt takes another"));
            context.waitTicks(12);
        }
        context.waitTicks(100);
        server.runOnServer(s -> {
            s.overworld().setBlockAndUpdate(hopper, Blocks.HOPPER.defaultBlockState());
            ((Container) s.overworld().getBlockEntity(hopper)).setItem(0, box(new ItemStack(Items.COAL)));
        });
        context.waitTicks(20);
        int landings = server.computeOnServer(s -> {
            check(gullet(s, SENDER).inventory.count(true) == GulletInventory.WAITING_SLOTS && onBelt(s) == 2,
                "a full Gullet leaves two on the belt: " + onBelt(s));
            check(held((Container) s.overworld().getBlockEntity(hopper)).size() == 1, "and one in the hopper");
            gullet(s, FAR).setMode(GulletDirection.RECEIVE, GulletSplit.ROUND_ROBIN);
            return gullet(s, SENDER).landings();
        });
        waitUntil(context, server, s -> onBelt(s) == 0 && gullet(s, SENDER).inventory.count(true) == 0
            && held((Container) s.overworld().getBlockEntity(hopper)).isEmpty(), 300, "once one receives, they all leave");
        server.runOnServer(s -> check(gullet(s, SENDER).landings() == landings + 3,
            "those from the belt and the hopper are seen falling in"));
        waitUntil(context, server, s -> arrived(s, FAR) == 0, 300, "and fall out at the other end");
        ItemStack first = box(new ItemStack(Items.COAL, 1)), last = box(new ItemStack(Items.COAL, 3));
        server.runOnServer(s -> {
            check(in(s, BARREL).size() == 13 && gullet(s, FAR).drops() == 13, "none is lost or doubled: "
                + in(s, BARREL).size() + " in the barrel, " + gullet(s, FAR).drops() + " fell");
            s.overworld().setBlockAndUpdate(BARREL, AllBlocks.DEPOT.defaultBlockState());
            gullet(s, FAR).inventory.setItem(GulletInventory.ARRIVED, first.copy());
            gullet(s, FAR).inventory.setItem(GulletInventory.ARRIVED + 1, box(new ItemStack(Items.COAL, 2)));
        });
        context.waitTicks(60);
        server.runOnServer(s -> {
            DepotBlockEntity depot = (DepotBlockEntity) s.overworld().getBlockEntity(BARREL);
            check(depot.getHeldItem() != null && ItemStack.matches(depot.getHeldItem().stack, first)
                && arrived(s, FAR) == 1, "a depot takes the first, the second waits inside");
            s.overworld().setBlockAndUpdate(BARREL, Blocks.BARREL.defaultBlockState());
            gullet(s, FAR).inventory.setItem(GulletInventory.ARRIVED, last.copy());
        });
        waitUntil(context, server, s -> gullet(s, FAR).drops() == 15, 20, "another one falls");
        server.runOnServer(s -> s.overworld().setBlockAndUpdate(BARREL, Blocks.AIR.defaultBlockState()));
        context.waitTicks(20);
        server.runOnServer(s -> {
            List<PackageEntity> fell = s.overworld().getEntitiesOfClass(PackageEntity.class,
                new AABB(BARREL).inflate(1, 300, 1), entity -> ItemStack.matches(entity.box, last));
            check(fell.size() == 1 && arrived(s, FAR) == 0, "with the barrel gone meanwhile it falls on: " + fell.size());
            fell.forEach(Entity::discard);
            s.overworld().setBlockAndUpdate(BARREL, Blocks.BARREL.defaultBlockState());
        });
        server.runOnServer(s -> {
            s.overworld().setBlockAndUpdate(hopper, Blocks.AIR.defaultBlockState());
            gullet(s, FAR).setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
            gullet(s, NEAR).inventory.clearContent();
        });
    }

    private static int onBelt(MinecraftServer s) {
        return ((BeltBlockEntity) s.overworld().getBlockEntity(BELT)).getControllerBE().getInventory()
            .getTransportedItems().size();
    }

    /** A package that lies in the pool sinks in, unless the Gullet only receives. */
    private void testPool(ClientGameTestContext context, TestServerContext server, ItemStack box) {
        Vec3 corner = new Vec3(1.2, Y1 + 1.2, 0.2);
        server.runOnServer(s -> {
            tune(gullet(s, SENDER), GulletDirection.RECEIVE);
            s.overworld().addFreshEntity(PackageEntity.fromItemStack(s.overworld(), corner, box.copy()));
        });
        context.waitTicks(60);
        server.runOnServer(s -> {
            check(inPool(s) == 1 && gullet(s, SENDER).inventory.count(true) == 0, "a Gullet that only receives leaves it");
            tune(gullet(s, SENDER), GulletDirection.SEND);
            gullet(s, NEAR).setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
        });
        waitUntil(context, server, s -> inPool(s) == 0 && gullet(s, SENDER).inventory.count(true) == 1, 60,
            "one that sends takes it in from the corner");
        server.runOnServer(s -> {
            check(ItemStack.matches(gullet(s, SENDER).inventory.getItem(0), box), "as it was packed");
            gullet(s, SENDER).inventory.clearContent();
        });
    }

    private static int inPool(MinecraftServer s) {
        return s.overworld().getEntitiesOfClass(PackageEntity.class, new AABB(SENDER.north()).inflate(2)).size();
    }

    private static void motor(ServerLevel level, BlockPos pos, Direction facing) {
        level.setBlockAndUpdate(pos, AllBlocks.CREATIVE_MOTOR.defaultBlockState()
            .setValue(BlockStateProperties.FACING, facing));
        ((CreativeMotorBlockEntity) level.getBlockEntity(pos)).generatedSpeed.setValue(-128);
    }

    private static DirectBeltInputBehaviour input(MinecraftServer s, BlockPos pos) {
        return BlockEntityBehaviour.get(s.overworld(), pos, DirectBeltInputBehaviour.TYPE);
    }

    private static List<ItemStack> atFunnel(MinecraftServer s) {
        return s.overworld().getEntities((Entity) null, new AABB(FUNNEL).inflate(1.5), entity -> true).stream()
            .map(entity -> entity instanceof PackageEntity box ? box.box
                : entity instanceof ItemEntity item ? item.getItem() : ItemStack.EMPTY)
            .filter(stack -> !stack.isEmpty()).toList();
    }

    private static List<ItemStack> in(MinecraftServer s, BlockPos pos) {
        return s.overworld().getBlockEntity(pos) instanceof Container container ? held(container) : List.of();
    }

    private static List<ItemStack> held(Container container) {
        return IntStream.range(0, container.getContainerSize()).mapToObj(container::getItem)
            .filter(stack -> !stack.isEmpty()).toList();
    }

    private static int taken(MinecraftServer s) {
        return in(s, BARREL).size() + in(s, CHUTE.below()).size();
    }

    /** One sender for the End and the Nether: it skips the one that isn't loaded, and waits while neither is. */
    private void testEnd(ClientGameTestContext context, TestServerContext server) {
        load(context, server, Level.END);
        load(context, server, Level.NETHER);
        server.runOnServer(s -> {
            place(s.getLevel(Level.END), NETHER);
            gullet(s, SENDER).setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
        });
        context.waitTicks(10);
        server.runOnServer(s -> {
            for (ResourceKey<Level> dimension : List.of(Level.END, Level.NETHER)) {
                gullet(s, dimension, NETHER).activate();
                tune(gullet(s, dimension, NETHER), GulletDirection.RECEIVE);
                gullet(s, dimension, NETHER).inventory.clearContent();
            }
        });
        context.waitTicks(10);
        server.runOnServer(s -> wait(gullet(s, SENDER), 0, 2));
        waitUntil(context, server, s -> gullet(s, Level.END, NETHER).inventory.count(false) == 1
            && gullet(s, Level.NETHER, NETHER).inventory.count(false) == 1, 120,
            "both loaded, one package arrives in the End, one in the Nether");

        unload(context, server, Level.END);
        server.runOnServer(s -> wait(gullet(s, SENDER), 0, 2));
        waitUntil(context, server, s -> gullet(s, Level.NETHER, NETHER).inventory.count(false) == 3, 120,
            "with the End unloaded, both go to the Nether");
        server.runOnServer(s -> {
            check(gullet(s, SENDER).inventory.count(true) == 0, "and none stays behind");
            check(!s.getLevel(Level.END).isLoaded(NETHER), "the End stays unloaded");
        });

        unload(context, server, Level.NETHER);
        server.runOnServer(s -> wait(gullet(s, SENDER), 0, 1));
        staysUnloaded(context, server, 1, Level.END, Level.NETHER);
        load(context, server, Level.END);
        waitUntil(context, server, s -> gullet(s, Level.END, NETHER).inventory.count(false) == 2, 120,
            "once the End is loaded, the package goes there, next to the one that was in it");
        server.runOnServer(s -> {
            check(gullet(s, SENDER).inventory.count(true) == 0, "and is gone from the sender");
            check(!s.getLevel(Level.NETHER).isLoaded(NETHER), "the Nether stays unloaded");
            gullet(s, Level.END, NETHER).inventory.clearContent();
        });
        unload(context, server, Level.END);
    }

    /** Waits while packages can't go anywhere: nothing may load the far ends, not even for a moment. */
    @SafeVarargs
    private void staysUnloaded(ClientGameTestContext context, TestServerContext server, int packages,
        ResourceKey<Level>... dimensions) {
        boolean loaded = false;
        for (int waited = 0; waited < 200; waited += 2) {
            context.waitTicks(2);
            loaded |= server.computeOnServer(s -> Stream.of(dimensions).anyMatch(d -> s.getLevel(d).isLoaded(NETHER)));
        }
        check(!loaded, "a waiting package doesn't load the far end");
        server.runOnServer(s -> check(gullet(s, SENDER).inventory.count(true) == packages
            && gullet(s, SENDER).status() == Status.NOT_LOADED, "it stays in the sender: "
            + gullet(s, SENDER).inventory.count(true) + " " + gullet(s, SENDER).status()));
        List<String> goggles = context.computeOnClient(mc -> {
            List<Component> lines = new ArrayList<>();
            new GloamGulletTooltipBehaviour((GloamGulletBlockEntity) mc.level.getBlockEntity(SENDER))
                .addToGoggleTooltip(lines, false);
            return lines.stream().map(line -> line.getString().trim()).toList();
        });
        check(goggles.contains("Waits: no receiving Gullet is loaded"), "goggles say why: " + goggles);
    }

    private void load(ClientGameTestContext context, TestServerContext server, ResourceKey<Level> dimension) {
        server.runCommand("execute in " + dimension.identifier() + " run forceload add 996 996 1004 1004");
        waitUntil(context, server, s -> s.getLevel(dimension).isLoaded(NETHER), 200, dimension.identifier() + " loads");
    }

    private void unload(ClientGameTestContext context, TestServerContext server, ResourceKey<Level> dimension) {
        server.runCommand("execute in " + dimension.identifier() + " run forceload remove all");
        waitUntil(context, server, s -> !s.getLevel(dimension).isLoaded(NETHER), 600, dimension.identifier() + " unloads");
    }

    private void testOtherDimension(ClientGameTestContext context, TestServerContext server) {
        ItemStack diamonds = box(new ItemStack(Items.DIAMOND, 3));
        server.runOnServer(s -> {
            gullet(s, SENDER).inventory.clearContent();
            GloamGulletBlockEntity there = gullet(s, Level.NETHER, NETHER);
            there.activate();
            tune(there, GulletDirection.BOTH);
        });
        context.waitTicks(10);
        unload(context, server, Level.NETHER);
        server.runOnServer(s -> gullet(s, SENDER).inventory.setItem(0, diamonds.copy()));
        staysUnloaded(context, server, 1, Level.NETHER);
        load(context, server, Level.NETHER);
        waitUntil(context, server, s -> gullet(s, SENDER).inventory.count(true) == 0, 120,
            "once it is loaded, the package leaves for it");
        server.runOnServer(s -> {
            GloamGulletBlockEntity there = gullet(s, Level.NETHER, NETHER);
            ItemStack got = there.inventory.getItem(GulletInventory.ARRIVED);
            check(ItemStack.matches(got, diamonds), "it arrives with its diamonds: " + got);
            check(there.inventory.count(false) == 1 && there.inventory.count(true) == 0, "once, and isn't sent back");
            there.inventory.setItem(GulletInventory.ARRIVED, ItemStack.EMPTY);
            gullet(s, SENDER).setMode(GulletDirection.BOTH, GulletSplit.ROUND_ROBIN);
            there.inventory.setItem(0, diamonds.copy());
        });
        waitUntil(context, server, s -> ItemStack.matches(gullet(s, SENDER).inventory.getItem(GulletInventory.ARRIVED), diamonds),
            100, "and it comes back from the Nether");
        server.runOnServer(s -> {
            gullet(s, SENDER).inventory.clearContent();
            fill(gullet(s, Level.NETHER, NETHER));
        });
        unload(context, server, Level.NETHER);
        server.runOnServer(s -> wait(gullet(s, SENDER), 0, 1));
        staysUnloaded(context, server, 1, Level.NETHER);
        load(context, server, Level.NETHER);
        waitUntil(context, server, s -> gullet(s, SENDER).status() == Status.FULL, 60, "loaded again, it is still full");
        server.runOnServer(s -> {
            GulletInventory there = gullet(s, Level.NETHER, NETHER).inventory;
            check(there.count(false) == GulletInventory.SIZE - GulletInventory.ARRIVED,
                "with all it held when it unloaded: " + there.count(false));
            there.clearContent();
        });
        waitUntil(context, server, s -> gullet(s, SENDER).inventory.count(true) == 0, 120, "then the package goes through");
        server.runOnServer(s -> {
            gullet(s, Level.NETHER, NETHER).inventory.clearContent();
            s.getLevel(Level.NETHER).setBlockAndUpdate(NETHER.south(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        });
        context.waitTicks(10);
        server.runOnServer(s -> {
            check(gullet(s, Level.NETHER, NETHER).status() == Status.POWERED, "a signal closes it there too");
            wait(gullet(s, SENDER), 0, 1);
        });
        context.waitTicks(ElsewhereConfig.GULLET_SEND_TICKS + 10);
        server.runOnServer(s -> {
            check(gullet(s, SENDER).inventory.count(true) == 1, "and takes nothing: the package waits");
            gullet(s, SENDER).inventory.clearContent();
            s.getLevel(Level.NETHER).setBlockAndUpdate(NETHER.south(), Blocks.AIR.defaultBlockState());
        });
    }

    /** The world was closed with a full sender and nothing loaded to send to. */
    private void testRestarted(ClientGameTestContext context, TestServerContext server) {
        waitUntil(context, server, s -> gullet(s, SENDER) != null, 200, "the sender is there after a restart");
        staysUnloaded(context, server, GulletInventory.WAITING_SLOTS, Level.END, Level.NETHER);
        load(context, server, Level.END);
        waitUntil(context, server, s -> gullet(s, SENDER).inventory.count(true) == 0, 300, "its packages leave for the End");
        server.runOnServer(s -> check(gullet(s, Level.END, NETHER).inventory.count(false) == GulletInventory.WAITING_SLOTS,
            "and each arrives once: " + gullet(s, Level.END, NETHER).inventory.count(false)));
    }

    /** Without items a package goes to the Gullet with its address; with items only among those that have the same. */
    private void testAddresses(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            for (BlockPos pos : List.of(SENDER, NEAR, FAR)) {
                gullet(s, pos).inventory.clearContent();
                link(gullet(s, pos), ItemStack.EMPTY, ItemStack.EMPTY);
                gullet(s, pos).setMode(GulletDirection.BOTH, GulletSplit.ROUND_ROBIN);
            }
            gullet(s, NEAR).setAddress(" Farm ");
            gullet(s, FAR).setAddress("Base*");
            check(gullet(s, NEAR).address().equals("Farm"), "an address is trimmed: " + gullet(s, NEAR).address());
            List<String> to = List.of("Nowhere", "Farm", "Base 2", "", "Farm");
            for (int slot = 0; slot < to.size(); slot++)
                gullet(s, SENDER).inventory.setItem(slot, box(new ItemStack(Items.GOLD_INGOT), to.get(slot)));
        });
        waitUntil(context, server, s -> arrived(s, NEAR) == 2 && arrived(s, FAR) == 1, 160,
            "packages go to the Gullet with their address, past one that nobody takes");
        context.waitTicks(ElsewhereConfig.GULLET_RETRY_TICKS * 2);
        server.runOnServer(s -> {
            GloamGulletBlockEntity sender = gullet(s, SENDER);
            check(sender.inventory.count(true) == 2 && sender.status() == Status.NO_RECEIVER
                && sender.unsent().equals("Nowhere"), "the others wait: " + sender.status() + " " + sender.unsent());
            check(PackageItem.getAddress(gullet(s, FAR).inventory.getItem(GulletInventory.ARRIVED)).equals("Base 2"),
                "* in an address stands for anything");
            for (BlockPos pos : List.of(SENDER, NEAR, FAR))
                gullet(s, pos).inventory.clearContent();
            link(sender, new ItemStack(Items.ECHO_SHARD), new ItemStack(Items.CLOCK));
            sender.setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
            sender.inventory.setItem(0, box(new ItemStack(Items.GOLD_INGOT), "Farm"));
        });
        context.waitTicks(ElsewhereConfig.GULLET_SEND_TICKS + 10);
        server.runOnServer(s -> {
            check(gullet(s, SENDER).inventory.count(true) == 1 && arrived(s, NEAR) == 0,
                "a linked one doesn't send to others, whatever their address");
            for (BlockPos pos : List.of(NEAR, FAR))
                link(gullet(s, pos), new ItemStack(Items.ECHO_SHARD), new ItemStack(Items.CLOCK));
            gullet(s, FAR).setAddress("");
            gullet(s, SENDER).inventory.setItem(1, box(new ItemStack(Items.GOLD_INGOT), "Base 2"));
            gullet(s, SENDER).inventory.setItem(2, box(new ItemStack(Items.GOLD_INGOT), "Base 2"));
        });
        waitUntil(context, server, s -> gullet(s, SENDER).inventory.count(true) == 0, 160, "linked ones get them");
        server.runOnServer(s -> {
            check(arrived(s, NEAR) <= 1 && arrived(s, NEAR) + arrived(s, FAR) == 3,
                "one with an address only its own: " + arrived(s, NEAR) + " and " + arrived(s, FAR));
            gullet(s, NEAR).inventory.clearContent();
            gullet(s, FAR).inventory.clearContent();
        });
    }

    /** A player sets everything in the screen and takes packages out of it. */
    private void testScreen(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            GloamGulletBlockEntity gullet = gullet(s, SENDER);
            link(gullet, ItemStack.EMPTY, ItemStack.EMPTY);
            gullet.setMode(GulletDirection.BOTH, GulletSplit.ROUND_ROBIN);
            player(s).getInventory().clearContent();
            player(s).getInventory().setItem(9, new ItemStack(Items.ENDER_PEARL, 16));
            player(s).getInventory().setItem(10, new ItemStack(Items.AMETHYST_SHARD, 16));
            player(s).getInventory().setItem(11, box(new ItemStack(Items.COAL), "Nowhere"));
            for (int i = 0; i < 3; i++)
                gullet.inventory.setItem(GulletInventory.ARRIVED + i, box(new ItemStack(Items.GOLD_INGOT, i + 1)));
            look(player(s), new Vec3(0.5, Y1, 3), Vec3.atCenterOf(SENDER));
        });
        context.waitTicks(5);
        server.runOnServer(s -> click(s, SENDER.north(), player(s).getMainHandItem()));
        context.waitTicks(10);
        check(context.computeOnClient(mc -> mc.gui.screen() instanceof GulletScreen), "a click opens the screen");
        context.runOnClient(mc -> mc.gui.toastManager().clear());
        context.takeScreenshot("gloam_gullet_screen_open");
        for (int i = 0; i < 2; i++) {
            click(context, 20 + i, ContainerInput.PICKUP);
            click(context, i, ContainerInput.PICKUP);
            click(context, 20 + i, ContainerInput.PICKUP);
        }
        click(context, 22, ContainerInput.QUICK_MOVE);
        context.runOnClient(mc -> press((GulletScreen) mc.gui.screen(), "Only receive"));
        context.waitTicks(10);
        context.runOnClient(mc -> press((GulletScreen) mc.gui.screen(), "Nearest first"));
        context.waitTicks(10);
        server.runOnServer(s -> {
            GloamGulletBlockEntity gullet = gullet(s, SENDER);
            check(gullet.channel().first().getStack().is(Items.ENDER_PEARL) && gullet.channel().last().getStack()
                .is(Items.AMETHYST_SHARD) && player(s).getInventory().countItem(Items.ENDER_PEARL) == 16,
                "two clicks link it, and the player keeps the items");
            check(gullet.direction() == GulletDirection.RECEIVE && gullet.split() == GulletSplit.ROUND_ROBIN,
                "the first button sets that it receives, the second does nothing then: " + gullet.split());
            check(gullet.inventory.count(true) == 1, "a shift click puts a package in");
        });
        context.runOnClient(mc -> {
            GulletScreen screen = (GulletScreen) mc.gui.screen();
            press(screen, "Send and receive");
            screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst()
                .orElseThrow().setValue("Farm");
        });
        context.waitTicks(10);
        context.runOnClient(mc -> mc.gui.toastManager().clear());
        context.takeScreenshot("gloam_gullet_screen");
        context.runOnClient(mc -> press((GulletScreen) mc.gui.screen(), "Nearest first"));
        click(context, 2 + GulletInventory.ARRIVED, ContainerInput.QUICK_MOVE);
        click(context, 0, ContainerInput.QUICK_MOVE);
        context.runOnClient(mc -> mc.gui.screen().onClose());
        context.waitTicks(10);
        server.runOnServer(s -> {
            GloamGulletBlockEntity gullet = gullet(s, SENDER);
            check(gullet.address().equals("Farm") && gullet.split() == GulletSplit.NEAREST,
                "the address and who gets them stay: " + gullet.address() + ", " + gullet.split());
            check(gullet.channel().first().getStack().isEmpty() && !gullet.channel().isEmpty(), "a shift click clears an item");
            check(gullet.inventory.count(false) == 2 && player(s).getInventory().contains(stack ->
                PackageItem.isPackage(stack)), "a package taken out is in the inventory, two are left");
            check(!gullet.inventory.getItem(GulletInventory.ARRIVED).isEmpty(), "and move up, so the next one can fall out");
            check(player(s).containerMenu == player(s).inventoryMenu, "the screen is closed");
            gullet.inventory.clearContent();
            tune(gullet, GulletDirection.SEND);
            tune(gullet(s, NEAR), GulletDirection.SEND);
            gullet(s, FAR).setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
            player(s).getInventory().clearContent();
        });
    }

    private static void click(ClientGameTestContext context, int slot, ContainerInput input) {
        context.runOnClient(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, slot, 0, input,
            mc.player));
        context.waitTicks(2);
    }

    private static void press(GulletScreen screen, String name) {
        screen.children().stream().filter(AbstractButton.class::isInstance).map(AbstractButton.class::cast)
            .filter(button -> button.getMessage().getString().equals(name)).findFirst().orElseThrow().onPress(null);
    }

    /** The player clicks a block with {@code held}. */
    private static void click(MinecraftServer s, BlockPos pos, ItemStack held) {
        player(s).setItemInHand(InteractionHand.MAIN_HAND, held);
        player(s).gameMode.useItemOn(player(s), s.overworld(), held, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static ItemStack box(ItemStack stack, String address) {
        ItemStack box = box(stack);
        PackageItem.addAddress(box, address);
        return box;
    }

    private static void place(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, ElsewhereBlocks.GLOAM_GULLET.defaultBlockState()
            .setValue(GloamGulletBlock.FACING, Direction.SOUTH));
    }

    private static void tune(GloamGulletBlockEntity gullet, GulletDirection direction) {
        link(gullet, new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.AMETHYST_SHARD));
        gullet.setMode(direction, GulletSplit.ROUND_ROBIN);
    }

    private static void link(GloamGulletBlockEntity gullet, ItemStack first, ItemStack last) {
        gullet.frequency().setFrequency(true, first);
        gullet.frequency().setFrequency(false, last);
    }

    private static void fill(GloamGulletBlockEntity gullet) {
        for (int slot = GulletInventory.ARRIVED; slot < GulletInventory.SIZE; slot++)
            gullet.inventory.setItem(slot, box(new ItemStack(Items.DIRT)));
    }

    private static ItemStack box(ItemStack stack) {
        return PackageItem.containing(List.of(stack));
    }

    /** Packages of gold into the waiting slots {@code from} up to {@code to}. */
    private static void wait(GloamGulletBlockEntity gullet, int from, int to) {
        for (int slot = from; slot < to; slot++)
            gullet.inventory.setItem(slot, box(new ItemStack(Items.GOLD_INGOT, 64)));
    }

    private static int arrived(MinecraftServer s, BlockPos pos) {
        return gullet(s, pos).inventory.count(false);
    }

    /** How many of the spare Gullet's nine blocks are there. */
    private static int blocks(MinecraftServer s) {
        int count = 0;
        for (GulletPart part : GulletPart.values())
            if (s.overworld().getBlockEntity(part.from(SPARE.north())) != null)
                count++;
        return count;
    }

    private static int dropped(MinecraftServer s, Item item) {
        return s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(SPARE).inflate(6)).stream()
            .filter(entity -> entity.getItem().is(item)).mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    private static GloamGulletBlockEntity gullet(MinecraftServer s, BlockPos pos) {
        return gullet(s, Level.OVERWORLD, pos);
    }

    private static GloamGulletBlockEntity gullet(MinecraftServer s, ResourceKey<Level> dimension, BlockPos pos) {
        return s.getLevel(dimension).getBlockEntity(pos) instanceof GloamGulletBlockEntity gullet ? gullet : null;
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
