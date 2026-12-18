package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.api.contraption.BlockMovementChecks;
import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.ValueSettingsInputHandler;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import com.zurrtum.create.content.fluids.pump.PumpBlock;
import com.zurrtum.create.content.fluids.tank.FluidTankBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.foundation.fluid.FluidHelper;
import com.zurrtum.create.foundation.fluid.FluidTank;
import com.zurrtum.create.foundation.utility.BlockHelper;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.client.siphon.SiphonScreen;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.gloam.GloamTank;
import io.github.soryyyn.elsewhere.gullet.GulletChannel;
import io.github.soryyyn.elsewhere.gullet.GulletSplit;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonBlock;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonBlockEntity;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonBlockEntity.Status;
import io.github.soryyyn.elsewhere.siphon.SiphonDirectory;
import io.github.soryyyn.elsewhere.siphon.SiphonMenu;
import io.github.soryyyn.elsewhere.siphon.SiphonSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Gloam Siphons: placing one at every side of a block, making a sender a receiver, copying one to another, what opens and closes
 * it, who gets the liquid, why it waits, pumps and tanks at its mouth, its screen, and liquid to the Nether, the End and
 * back.
 */
public class GloamSiphonClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200, Y1 = Y + 1;
    /** The sender's opening is up, the spouts of the next two are down, and the last one's mouth is up. */
    private static final BlockPos SENDER = new BlockPos(0, Y1, 0), NEAR = new BlockPos(6, Y1 + 3, 0),
        FAR = new BlockPos(12, Y1 + 3, 0), UPWARD = new BlockPos(6, Y1, 8), THERE = new BlockPos(1000, 101, 1000);
    private static final BlockPos TARGET = new BlockPos(0, Y1 + 4, 10);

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
                "fill -8 " + Y1 + " -8 18 " + (Y + 12) + " 16 minecraft:air",
                "tp @a 0 " + Y1 + " 5"))
                server.runCommand(command);
            context.waitTicks(20);

            testPlacing(context, server);
            testWrench(context, server);
            testCopies(context, server);
            testCopyingToItem(context, server);

            server.runOnServer(s -> {
                place(s.overworld(), SENDER, Direction.UP, false);
                for (BlockPos pos : List.of(NEAR, FAR))
                    place(s.overworld(), pos, Direction.DOWN, true);
            });
            context.waitTicks(5);
            testOpening(context, server);
            testClipboard(server);
            testSharing(context, server);
            testFilters(context, server);
            testFilterSlot(context, server);
            testPouring(context, server);
            testPumpWithoutReceiver(context, server);
            testTrickle(context, server);
            testPump(context, server);
            testTurningWhilePumped(context, server);
            testManySenders(context, server);
            testOtherDimensions(context, server);
            testScreen(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Gloam Siphon test failed: " + failures);
        LOGGER.info("Gloam Siphon test passed");
    }

    private void testPlacing(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            check(s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,
                Identifier.parse("create_elsewhere:mechanical_crafting/gloam_siphon"))).isPresent(), "the recipe loads");
            s.overworld().setBlockAndUpdate(TARGET, Blocks.STONE.defaultBlockState());
        });
        // Act & Assert
        for (Direction face : List.of(Direction.UP, Direction.DOWN, Direction.NORTH))
            for (boolean receives : List.of(false, true))
                for (boolean lookingUp : List.of(false, true))
                    for (boolean sneaking : List.of(false, true)) {
                        Direction mouth = lookingUp == sneaking ? Direction.UP : Direction.DOWN;
                        server.runOnServer(s -> {
                            player(s).setXRot(lookingUp ? -60 : 60);
                            clickFace(s, TARGET, face, item(receives), sneaking);
                        });
                        context.waitTicks(2);
                        server.runOnServer(s -> {
                            GloamSiphonBlockEntity siphon = siphon(s, TARGET.relative(face));
                            check(siphon != null && siphon.isReceiver() == receives && siphon.facing() == mouth,
                                "placed on the " + face + " side looking " + (lookingUp ? "up" : "down")
                                    + (sneaking ? " and sneaking" : "") + ", the mouth of a "
                                    + (receives ? "receiver" : "sender") + " points " + (siphon == null ? null : siphon.facing()));
                            s.overworld().destroyBlock(TARGET.relative(face), true, player(s));
                        });
                        context.waitTicks(2);
                        server.runOnServer(s -> {
                            check(dropped(s) == 1, "broken, it drops one: " + dropped(s));
                            s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(TARGET).inflate(20))
                                .forEach(Entity::discard);
                        });
                    }
    }

    /** A wrench makes a sender a receiver and back, and everything else stays. */
    private void testWrench(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos pos = TARGET.above();
        server.runOnServer(s -> {
            place(s.overworld(), pos, Direction.DOWN, false);
            siphon(s, pos).activate();
            tune(siphon(s, pos), false);
        });
        context.waitTicks(3);
        // Act
        server.runOnServer(s -> {
            siphon(s, pos).tank().setFluid(water(700));
            clickFace(s, pos, Direction.UP, new ItemStack(AllItems.WRENCH), false);
        });
        context.waitTicks(3);
        // Assert
        server.runOnServer(s -> {
            GloamSiphonBlockEntity turned = siphon(s, pos);
            check(turned.isReceiver() && turned.facing() == Direction.DOWN, "a wrench makes it a receiver, its mouth stays");
            check(turned.tank().millibuckets() == 700 && turned.channel().first().getStack().is(Items.ENDER_PEARL)
                && turned.filter().is(Items.WATER_BUCKET) && turned.receives(),
                "it keeps its liquid, its settings and its Gloam");
        });
        check(context.computeOnClient(mc -> mc.level.getBlockEntity(pos) instanceof GloamSiphonBlockEntity siphon
            && siphon.isReceiver() && siphon.tank().millibuckets() == 700), "the client sees it too");
        // Act
        server.runOnServer(s -> clickFace(s, pos, Direction.UP, new ItemStack(AllItems.WRENCH), false));
        context.waitTicks(3);
        // Assert
        server.runOnServer(s -> {
            check(siphon(s, pos).sends(), "and another time a sender again");
            s.overworld().destroyBlock(pos, false);
            s.overworld().removeBlock(TARGET, false);
        });
        context.waitTicks(3);
    }

    /** Copies made by commands, structures and schematics, and contraptions leave it alone. */
    private void testCopies(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos from = TARGET.above(), cloned = new BlockPos(5, Y1 + 5, 10), turned = new BlockPos(10, Y1 + 5, 10),
            printed = new BlockPos(15, Y1 + 5, 10);
        server.runOnServer(s -> {
            place(s.overworld(), from, Direction.DOWN, true);
            siphon(s, from).activate();
            tune(siphon(s, from), true);
            siphon(s, from).setSplit(GulletSplit.NEAREST);
            siphon(s, from).tank().setFluid(water(500));
        });
        context.waitTicks(3);
        // Act
        server.runCommand("clone " + at(from) + " " + at(from) + " " + at(cloned));
        server.runOnServer(s -> {
            StructureTemplate template = new StructureTemplate();
            template.fillFromWorld(s.overworld(), from, new Vec3i(1, 1, 1), false, List.of());
            template.placeInWorld(s.overworld(), turned, turned,
                new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90), s.overworld().getRandom(),
                Block.UPDATE_CLIENTS);
            BlockState state = s.overworld().getBlockState(from);
            BlockHelper.placeSchematicBlock(s.overworld(), state, printed, null,
                BlockHelper.prepareBlockEntityData(s.overworld(), state, siphon(s, from)));
        });
        context.waitTicks(10);
        // Assert
        server.runOnServer(s -> {
            check(siphon(s, cloned).receives() && siphon(s, cloned).facing() == Direction.DOWN, "a cloned Siphon works");
            check(siphon(s, turned).receives() && siphon(s, turned).facing() == Direction.DOWN,
                "it is the same in a structure turned by 90 degrees");
            check(!s.overworld().getBlockState(printed).getValue(GloamSiphonBlock.OPEN) && siphon(s, printed).isReceiver(),
                "a printed one is closed, and still a receiver");
            check(siphon(s, printed).channel().equals(siphon(s, from).channel())
                && siphon(s, printed).filter().is(Items.WATER_BUCKET) && siphon(s, printed).split() == GulletSplit.NEAREST,
                "it has the same link, filter and split: " + siphon(s, printed).filter());
            check(!siphon(s, printed).hasGloam() && held(s, printed) == 0, "but neither Gloam nor liquid");
            check(!BlockMovementChecks.isMovementAllowed(s.overworld().getBlockState(from), s.overworld(), from),
                "contraptions don't take it");
            check(receivers(s, from).contains(cloned), "the list of Siphons has the cloned one");
        });
        server.runCommand("setblock " + at(cloned) + " minecraft:air");
        server.runOnServer(s -> {
            SiphonDirectory.get(s).dropMissing(s);
            check(!receivers(s, from).contains(cloned) && receivers(s, from).contains(turned),
                "and forgets it after a command removed it");
            for (BlockPos pos : List.of(from, turned, printed))
                s.overworld().destroyBlock(pos, false);
        });
        context.waitTicks(3);
    }

    /** The receivers with the link of the one at {@code pos}, as the list of all Siphons has them. */
    private static List<BlockPos> receivers(MinecraftServer s, BlockPos pos) {
        return SiphonDirectory.get(s).receivers(siphon(s, pos).channel()).stream().map(GlobalPos::pos).toList();
    }

    /** A click with a Siphon copies the one that is clicked; the next one placed is its other end. */
    private void testCopyingToItem(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos from = TARGET.above(), to = TARGET.east(3);
        server.runOnServer(s -> {
            place(s.overworld(), from, Direction.UP, false);
            s.overworld().setBlockAndUpdate(to.below(), Blocks.STONE.defaultBlockState());
            ItemStack stack = new ItemStack(ElsewhereItems.GLOAM_SIPHON, 2);
            clickFace(s, from, Direction.NORTH, stack, false);
            check(!stack.has(ElsewhereDataComponents.SIPHON_SETTINGS), "nothing to copy while nothing is set");
            player(s).closeContainer();
            tune(siphon(s, from), false);
            siphon(s, from).setSplit(GulletSplit.NEAREST);
            // Act
            clickFace(s, from, Direction.NORTH, stack, false);
            check(stack.has(ElsewhereDataComponents.SIPHON_SETTINGS) && stack.hasFoil(), "a click copies it to the item");
            player(s).setXRot(-60);
            clickFace(s, to.below(), Direction.UP, stack, false);
            check(!stack.has(ElsewhereDataComponents.SIPHON_SETTINGS), "only for the next one");
        });
        context.waitTicks(3);
        // Assert
        server.runOnServer(s -> {
            GloamSiphonBlockEntity placed = siphon(s, to);
            check(placed != null && placed.isReceiver() && placed.facing() == Direction.DOWN
                && placed.channel().equals(siphon(s, from).channel()) && placed.filter().is(Items.WATER_BUCKET)
                && placed.split() == GulletSplit.NEAREST, "a copy of a sender is a receiver with its link and filter");
            check(placed != null && !placed.hasGloam(), "but without Gloam");
            check(placed != null && !placed.collectComponents().has(ElsewhereDataComponents.SIPHON_SETTINGS),
                "the block doesn't store what the item had");
            for (BlockPos pos : List.of(from, to, to.below()))
                s.overworld().removeBlock(pos, false);
        });
        context.waitTicks(3);
    }

    /** A clipboard copies the link, the filter and who gets the liquid, but a receiver stays one. */
    private void testClipboard(TestServerContext server) {
        server.runOnServer(s -> {
            // Arrange
            GloamSiphonBlockEntity from = siphon(s, SENDER), to = siphon(s, NEAR);
            tune(from, false);
            from.setSplit(GulletSplit.NEAREST);
            to.frequency().setFrequency(true, new ItemStack(Items.CLOCK));
            to.setFilter(new ItemStack(Items.LAVA_BUCKET));
            // Act
            TagValueOutput copied = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, s.registryAccess());
            from.writeToClipboard(copied, Direction.NORTH);
            to.readFromClipboard(TagValueInput.create(ProblemReporter.DISCARDING, s.registryAccess(), copied.buildResult()),
                player(s), Direction.NORTH, false);
            // Assert
            check(to.channel().equals(from.channel()) && to.split() == GulletSplit.NEAREST
                && to.filter().is(Items.WATER_BUCKET) && to.isReceiver(),
                "a clipboard copies its link and filter, and it stays a receiver: " + to.split());
            tune(from, false);
            tune(to, true);
        });
    }

    private static String at(BlockPos pos) {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }

    /** What goggles show on the Siphon there. */
    private static List<String> goggles(ClientGameTestContext context, BlockPos siphon) {
        return context.computeOnClient(mc -> {
            List<Component> lines = new ArrayList<>();
            if (BlockEntityBehaviour.get(mc.level, siphon, TooltipBehaviour.TYPE) instanceof IHaveGoggleInformation goggles)
                goggles.addToGoggleTooltip(lines, false);
            return lines.stream().map(line -> line.getString().strip()).toList();
        });
    }

    private void testOpening(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            check(siphon(s, SENDER).status() == Status.NO_GLOAM, "closed without Gloam: " + siphon(s, SENDER).status());
            tune(siphon(s, SENDER), false);
            check(pumpIn(s, 100) == 0, "and takes in nothing");
            siphon(s, SENDER).frequency().setFrequency(true, ItemStack.EMPTY);
            siphon(s, SENDER).frequency().setFrequency(false, ItemStack.EMPTY);
            clickFace(s, SENDER, Direction.NORTH, new ItemStack(ElsewhereFluids.BUCKET_OF_GLOAM), false);
            clickFace(s, NEAR, Direction.NORTH, new ItemStack(ElsewhereFluids.BUCKET_OF_GLOAM), false);
            clickFace(s, FAR, Direction.NORTH, new ItemStack(ElsewhereFluids.BUCKET_OF_GLOAM), false);
        });
        context.waitTicks(5);
        server.runOnServer(s -> {
            GloamSiphonBlockEntity sender = siphon(s, SENDER);
            check(sender.status() == Status.UNSET && s.overworld().getBlockState(SENDER).getValue(GloamSiphonBlock.OPEN),
                "a bucket of Gloam opens it, but it needs items: " + sender.status());
            check(pumpIn(s, 100) == 0, "without items it takes in nothing");
            tune(sender, false);
            sender.setFilter(ItemStack.EMPTY);
        });
        context.waitTicks(5);
        server.runOnServer(s -> {
            GloamSiphonBlockEntity sender = siphon(s, SENDER);
            check(sender.status() == Status.NO_FILTER && pumpIn(s, 100) == 0, "nor without a filter: " + sender.status());
            ItemStack list = new ItemStack(AllItems.FILTER);
            list.set(AllDataComponents.FILTER_ITEMS,
                ItemContainerContents.fromItems(List.of(new ItemStack(Items.WATER_BUCKET))));
            for (ItemStack stack : List.of(new ItemStack(Items.COBBLESTONE), new ItemStack(Items.BUCKET), list))
                sender.setFilter(stack);
            check(sender.filter().isEmpty(), "what holds no liquid can't be one, nor can a List Filter");
            tune(sender, false);
            tune(siphon(s, NEAR), true);
            tune(siphon(s, FAR), true);
            for (Direction side : Direction.values())
                check((tank(s, SENDER, side) != null) == (side == Direction.UP)
                    && (tank(s, NEAR, side) != null) == (side == Direction.DOWN), "pipes only join its mouth: " + side);
        });
        context.waitTicks(10);
        server.runOnServer(s -> {
            check(siphon(s, SENDER).receivers() == 2, "it counts those it reaches: " + siphon(s, SENDER).receivers());
            check(tank(s, NEAR, Direction.DOWN).insert(water(100), water(100).getAmount(), Direction.DOWN) == 0,
                "a receiver takes in nothing at its spout");
            s.overworld().setBlockAndUpdate(SENDER.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        });
        context.waitTicks(10);
        server.runOnServer(s -> {
            check(siphon(s, SENDER).status() == Status.POWERED && pumpIn(s, 100) == 0, "a signal closes it");
            s.overworld().removeBlock(SENDER.east(), false);
        });
        context.waitTicks(10);
        server.runOnServer(s -> check(siphon(s, SENDER).status() == Status.IDLE, "and it opens again after it"));
        check(context.computeOnClient(mc -> {
            var sound = mc.getSoundManager().getSoundEvent(ElsewhereSounds.GLOAM_SIPHON_OPEN.location());
            return sound != null && sound.getWeight() == 3 && sound.getSubtitle() != null;
        }), "a Gloam Siphon opens with one of three sounds, with a subtitle");
        check(context.computeOnClient(mc -> {
            var sound = mc.getSoundManager().getSoundEvent(ElsewhereSounds.GLOAM_SIPHON_CLOSE.location());
            return sound != null && sound.getWeight() == 3 && sound.getSubtitle() != null;
        }), "a Gloam Siphon closes at one of three pitches, with a subtitle");
    }

    private void testSharing(ClientGameTestContext context, TestServerContext server) {
        for (int i = 0; i < 4; i++) {
            server.runOnServer(s -> pumpIn(s, 200));
            context.waitTicks(2);
        }
        server.runOnServer(s -> check(held(s, NEAR) == 400 && held(s, FAR) == 400 && held(s, SENDER) == 0,
            "round robin: " + held(s, NEAR) + " and " + held(s, FAR)));
        server.runOnServer(s -> {
            siphon(s, SENDER).setSplit(GulletSplit.NEAREST);
            pumpIn(s, 4000);
        });
        waitUntil(context, server, s -> held(s, SENDER) == 0, 40, "nearest first, it passes a full tank on");
        server.runOnServer(s -> {
            check(held(s, NEAR) == ElsewhereConfig.SIPHON_MB && held(s, FAR) == 800, "the far one gets what doesn't fit: "
                + held(s, NEAR) + " and " + held(s, FAR));
            pumpIn(s, 4000);
        });
        context.waitTicks(40);
        server.runOnServer(s -> {
            check(held(s, FAR) == 4000 && held(s, SENDER) == 800 && siphon(s, SENDER).status() == Status.FULL,
                "with all full the rest waits: " + held(s, SENDER) + " " + siphon(s, SENDER).status());
            check(pumpIn(s, 4000) == 3200, "and it takes in no more than fits");
        });
        context.waitTicks(30);
        List<String> goggles = goggles(context, SENDER);
        check(goggles.size() == 4 && goggles.get(1).equals("Sends to 2 Siphons") && goggles.get(2).contains("Water")
            && goggles.get(2).contains("4"), "goggles show how many it sends to, the liquid and why it waits: " + goggles);
        List<String> receiver = goggles(context, NEAR);
        check(receiver.size() > 2 && receiver.get(1).equals("Receives"), "and that a receiver receives: " + receiver);
        server.runOnServer(s -> {
            siphon(s, NEAR).tank().clearContent();
            siphon(s, FAR).tank().clearContent();
            siphon(s, NEAR).tank().setFluid(liquid(Fluids.LAVA, 10));
            siphon(s, FAR).tank().setFluid(liquid(Fluids.LAVA, 10));
        });
        context.waitTicks(30);
        server.runOnServer(s -> {
            check(held(s, SENDER) == 4000 && siphon(s, SENDER).status() == Status.OTHER_LIQUID,
                "it doesn't mix with lava: " + siphon(s, SENDER).status());
            siphon(s, NEAR).setReceiver(false);
            siphon(s, FAR).frequency().setFrequency(true, new ItemStack(Items.CLOCK));
        });
        context.waitTicks(30);
        server.runOnServer(s -> {
            check(siphon(s, SENDER).status() == Status.NO_RECEIVER && siphon(s, SENDER).receivers() == 0
                && held(s, SENDER) == 4000, "another link or mode gets nothing: " + siphon(s, SENDER).status());
            for (BlockPos pos : List.of(SENDER, NEAR, FAR))
                siphon(s, pos).tank().clearContent();
            tune(siphon(s, NEAR), true);
        });
        context.waitTicks(5);
    }

    /** Several liquids on one link: each goes where the filter lets it in. */
    private void testFilters(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            tune(siphon(s, SENDER), false);
            tune(siphon(s, FAR), true);
            siphon(s, FAR).setFilter(new ItemStack(Items.LAVA_BUCKET));
            check(pumpIn(s, Fluids.LAVA, 500) == 0 && pumpIn(s, 500) == 500, "a sender only takes in what its filter lets in");
        });
        context.waitTicks(10);
        server.runOnServer(s -> {
            check(held(s, NEAR) == 500 && held(s, FAR) == 0 && siphon(s, SENDER).receivers() == 1,
                "water goes to the one for water, the only one it reaches: " + siphon(s, SENDER).receivers());
            siphon(s, SENDER).setFilter(new ItemStack(Items.LAVA_BUCKET));
            pumpIn(s, Fluids.LAVA, 500);
        });
        context.waitTicks(10);
        server.runOnServer(s -> {
            check(held(s, FAR) == 500 && held(s, NEAR) == 500 && siphon(s, FAR).tank().getFluid().isOf(Fluids.LAVA),
                "lava goes to the one for lava on the same link");
            siphon(s, SENDER).setFilter(new ItemStack(ElsewhereFluids.BUCKET_OF_GLOAM));
            pumpIn(s, ElsewhereFluids.GLOAM, 500);
        });
        context.waitTicks(30);
        server.runOnServer(s -> {
            check(held(s, SENDER) == 500 && siphon(s, SENDER).status() == Status.NOT_WANTED
                && siphon(s, SENDER).receivers() == 0, "Gloam waits, as nobody lets it in: " + siphon(s, SENDER).status());
            for (BlockPos pos : List.of(SENDER, NEAR, FAR))
                siphon(s, pos).tank().clearContent();
            tune(siphon(s, SENDER), false);
            siphon(s, FAR).setReceiver(false);
        });
        context.waitTicks(5);
    }

    /** The filter is on the plates at its sides too, and a click there sets it as on a Funnel. */
    private void testFilterSlot(ClientGameTestContext context, TestServerContext server) {
        BlockPos hanging = new BlockPos(-3, Y1, 0);
        server.runOnServer(s -> {
            place(s.overworld(), hanging, Direction.DOWN, false);
            siphon(s, SENDER).setFilter(ItemStack.EMPTY);
        });
        context.waitTicks(5);
        clickSlot(context, server, hanging, Direction.SOUTH, Items.LAVA_BUCKET);
        server.runOnServer(s -> {
            check(siphon(s, hanging).filter().isEmpty(), "before it is opened the slot isn't there");
            siphon(s, hanging).activate();
            tune(siphon(s, hanging), false);
        });
        context.waitTicks(10);
        clickSlot(context, server, hanging, Direction.SOUTH, Items.LAVA_BUCKET);
        clickSlot(context, server, SENDER, Direction.SOUTH, Items.WATER_BUCKET);
        server.runOnServer(s -> check(siphon(s, hanging).filter().is(Items.LAVA_BUCKET)
            && siphon(s, SENDER).filter().is(Items.WATER_BUCKET), "a click on a plate sets the filter, also upside down"));
        clickSlot(context, server, SENDER, Direction.EAST, Items.COBBLESTONE);
        clickSlot(context, server, SENDER, Direction.EAST, AllItems.WRENCH);
        server.runOnServer(s -> {
            check(siphon(s, SENDER).filter().is(Items.WATER_BUCKET), "cobblestone and a wrench don't change it");
            player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            look(player(s), new Vec3(-0.9, Y1, 3), new Vec3(-0.9, Y1 + 0.4, 0.5));
        });
        context.waitTicks(15);
        context.takeScreenshot("gloam_siphon_filter");
        server.runOnServer(s -> look(player(s), new Vec3(1, Y1, 2.2), Vec3.atCenterOf(SENDER).add(0, -0.3, 0.45)));
        context.waitTicks(15);
        context.takeScreenshot("gloam_siphon_filter_hovered");
        server.runOnServer(s -> s.overworld().destroyBlock(hanging, false));
        context.waitTicks(5);
    }

    /** What a click of the player on the plate at {@code side} does on their side and on the server's. */
    private static void clickSlot(ClientGameTestContext context, TestServerContext server, BlockPos siphon, Direction side,
        Item held) {
        server.runOnServer(s -> {
            player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(held));
            look(player(s), Vec3.atCenterOf(siphon).add(0.5, 1, 2), Vec3.atCenterOf(siphon));
        });
        context.waitTicks(5);
        context.runOnClient(mc -> {
            Direction foot = mc.level.getBlockState(siphon).getValue(GloamSiphonBlock.FACING).getOpposite();
            Vec3 at = Vec3.atCenterOf(siphon).add(foot.getUnitVec3().scale(5 / 16.0)).add(side.getUnitVec3().scale(0.5));
            ValueSettingsInputHandler.onBlockActivated(mc.level, mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(at, side, siphon, false));
        });
        context.waitTicks(5);
    }

    /** Two senders to one full receiver: both get their part of what it can still take. */
    private void testManySenders(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            tune(siphon(s, FAR), true);
            tune(siphon(s, UPWARD), false);
            for (BlockPos pos : List.of(SENDER, UPWARD, FAR))
                siphon(s, pos).tank().setFluid(water(4000));
            s.overworld().removeBlock(FAR.below(2), false);
        });
        context.waitTicks(20);
        for (int i = 0; i < 40; i++) {
            server.runOnServer(s -> siphon(s, FAR).tank().setFluid(water(held(s, FAR) - 128)));
            context.waitTicks(1);
        }
        context.waitTicks(5);
        server.runOnServer(s -> {
            int one = 4000 - held(s, SENDER), other = 4000 - held(s, UPWARD);
            check(one + other == 40 * 128 && held(s, FAR) == 4000, "they fill it again: " + (one + other) + " mB");
            check(Math.abs(one - other) <= 256, "and take turns: " + one + " and " + other);
            for (BlockPos pos : List.of(SENDER, UPWARD, FAR))
                siphon(s, pos).tank().clearContent();
            siphon(s, FAR).setReceiver(false);
        });
        context.waitTicks(5);
    }

    /** What arrives pours into the first thing below, up to 4 blocks away, and else stays inside. */
    private void testPouring(ClientGameTestContext context, TestServerContext server) {
        BlockPos below = NEAR.below(3);
        server.runOnServer(s -> pumpIn(s, 1000));
        context.waitTicks(40);
        server.runOnServer(s -> {
            check(held(s, NEAR) == 1000 && siphon(s, NEAR).status() == Status.NO_OUTLET
                && s.overworld().getBlockState(NEAR.below()).isAir(), "with nothing below it stays inside: "
                + siphon(s, NEAR).status());
            s.overworld().setBlockAndUpdate(below, AllBlocks.FLUID_TANK.defaultBlockState());
        });
        waitUntil(context, server, s -> held(s, NEAR) == 0, 30, "a tank below gets it");
        server.runOnServer(s -> {
            check(inTank(s, below) == 1000, "all of it: " + inTank(s, below));
            s.overworld().setBlockAndUpdate(NEAR.below(), Blocks.STONE.defaultBlockState());
            pumpIn(s, 500);
        });
        context.waitTicks(30);
        server.runOnServer(s -> {
            check(held(s, NEAR) == 500 && inTank(s, below) == 1000, "not through a block");
            s.overworld().removeBlock(NEAR.below(), false);
            place(s.overworld(), UPWARD, Direction.UP, false);
            s.overworld().setBlockAndUpdate(UPWARD.above(2), AllBlocks.FLUID_TANK.defaultBlockState());
        });
        waitUntil(context, server, s -> inTank(s, below) == 1500, 30, "once it is gone it pours on");
        server.runOnServer(s -> {
            siphon(s, UPWARD).activate();
            siphon(s, NEAR).setReceiver(false);
            tune(siphon(s, UPWARD), true);
            pumpIn(s, 300);
        });
        waitUntil(context, server, s -> inTank(s, UPWARD.above(2)) == 300, 40, "one with its spout up pours up");
        server.runOnServer(s -> {
            siphon(s, UPWARD).setReceiver(false);
            tune(siphon(s, NEAR), true);
        });
        context.waitTicks(5);
    }

    /**
     * A pump is the first to ask a sender what its filter lets in: after it is set, and after the chunk has loaded. With
     * Gloam, as Create reads a Bucket of Gloam in a transaction of its own, unlike a Water Bucket.
     */
    private void testPumpWithoutReceiver(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            siphon(s, NEAR).setReceiver(false);
            siphon(s, SENDER).setFilter(ItemStack.EMPTY);
            level.setBlockAndUpdate(SENDER.above(2), AllBlocks.CREATIVE_FLUID_TANK.defaultBlockState());
            ((FluidTankBlockEntity) level.getBlockEntity(SENDER.above(2))).getTankInventory().setFluid(liquid(ElsewhereFluids.GLOAM, 8000));
            pump(level, SENDER.above(), Direction.DOWN, 64);
        });
        context.waitTicks(20);

        // Act
        server.runOnServer(s -> siphon(s, SENDER).setFilter(new ItemStack(ElsewhereFluids.BUCKET_OF_GLOAM)));

        // Assert
        waitUntil(context, server, s -> held(s, SENDER) > 0, 100, "a pump fills a sender that has no receiver");

        // Act
        server.runOnServer(s -> {
            GloamSiphonBlockEntity sender = siphon(s, SENDER);
            sender.tank().clearContent();
            s.overworld().setBlockEntity(BlockEntity.loadStatic(SENDER, sender.getBlockState(),
                sender.saveWithFullMetadata(s.registryAccess()), s.registryAccess()));
        });

        // Assert
        waitUntil(context, server, s -> held(s, SENDER) > 0, 100, "and one that was just loaded");
        server.runOnServer(s -> {
            s.overworld().removeBlock(SENDER.above(), false);
            s.overworld().removeBlock(SENDER.above(2), false);
            siphon(s, SENDER).tank().clearContent();
            tune(siphon(s, SENDER), false);
            tune(siphon(s, NEAR), true);
        });
        context.waitTicks(5);
    }

    /** As little as an Abyssal Pulley gives, a quarter of a millibucket a tick, pumped in and out: all of it arrives. */
    private void testTrickle(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos source = SENDER.above(2), pulled = FAR.below(2);
        int before = 1000 * GloamTank.MB, each = 20, times = 60;
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            siphon(s, NEAR).setReceiver(false);
            for (BlockPos pos : List.of(SENDER, FAR)) {
                tune(siphon(s, pos), pos == FAR);
                siphon(s, pos).setFilter(new ItemStack(ElsewhereFluids.BUCKET_OF_GLOAM));
            }
            for (BlockPos pos : List.of(source, pulled))
                level.setBlockAndUpdate(pos, AllBlocks.FLUID_TANK.defaultBlockState());
            droplets(s, pulled).setFluid(new FluidStack(ElsewhereFluids.GLOAM, before));
            pump(level, SENDER.above(), Direction.DOWN, 256);
            pump(level, FAR.below(), Direction.DOWN, 256);
        });
        context.waitTicks(20);

        // Act
        for (int i = 0; i < times; i++) {
            server.runOnServer(s -> droplets(s, source).insert(new FluidStack(ElsewhereFluids.GLOAM, each)));
            context.waitTicks(1);
        }
        context.waitTicks(40);

        // Assert
        server.runOnServer(s -> {
            int came = droplets(s, pulled).getFluid().getAmount() - before;
            check(came == each * times, "every droplet of a trickle arrives: " + came + " of " + each * times + ", left: "
                + droplets(s, source).getFluid().getAmount() + " before, " + siphon(s, SENDER).tank().getFluid().getAmount()
                + " and " + siphon(s, FAR).tank().getFluid().getAmount() + " in the Siphons");
            for (BlockPos pos : List.of(SENDER.above(), source, FAR.below(), pulled))
                s.overworld().removeBlock(pos, false);
            siphon(s, FAR).setReceiver(false);
            for (BlockPos pos : List.of(SENDER, FAR))
                siphon(s, pos).tank().clearContent();
            tune(siphon(s, SENDER), false);
            tune(siphon(s, NEAR), true);
        });
        context.waitTicks(5);
    }

    private static FluidTank droplets(MinecraftServer s, BlockPos pos) {
        return ((FluidTankBlockEntity) s.overworld().getBlockEntity(pos)).getTankInventory();
    }

    /** One pair keeps up with a Mechanical Pump at 256 RPM, and another pump can empty the receiver. */
    private void testPump(ClientGameTestContext context, TestServerContext server) {
        BlockPos below = NEAR.below(3), pulled = FAR.below(2);
        server.runOnServer(s -> {
            ((FluidTankBlockEntity) s.overworld().getBlockEntity(below)).getTankInventory().clearContent();
            ServerLevel level = s.overworld();
            level.setBlockAndUpdate(SENDER.above(2), AllBlocks.CREATIVE_FLUID_TANK.defaultBlockState());
            ((FluidTankBlockEntity) level.getBlockEntity(SENDER.above(2))).getTankInventory().setFluid(water(8000));
            pump(level, SENDER.above(), Direction.DOWN, 256);
        });
        waitUntil(context, server, s -> inTank(s, below) > 0, 100, "pumped water arrives");
        int before = server.computeOnServer(s -> inTank(s, below));
        long start = server.computeOnServer(s -> s.overworld().getGameTime());
        server.runOnServer(s -> look(player(s), new Vec3(-1, Y1, 2.8), Vec3.atCenterOf(SENDER).add(0, 0.4, 0)));
        context.waitTicks(30);
        server.runOnServer(s -> {
            long ticks = s.overworld().getGameTime() - start;
            int came = inTank(s, below) - before;
            check(came >= 127 * ticks, "as fast as a pump at 256 RPM gives it: " + came + " mB in " + ticks + " ticks");
            check(held(s, SENDER) <= 256 && siphon(s, SENDER).status() == Status.FLOWING
                && siphon(s, NEAR).status() == Status.FLOWING, "nothing piles up: " + held(s, SENDER));
        });
        context.takeScreenshot("gloam_siphon_sends");
        server.runOnServer(s -> look(player(s), Vec3.atCenterOf(NEAR).add(1.8, -2.4, 2.6), Vec3.atCenterOf(NEAR)));
        context.waitTicks(15);
        context.takeScreenshot("gloam_siphon_receives");
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            siphon(s, NEAR).setReceiver(false);
            tune(siphon(s, FAR), true);
            siphon(s, FAR).tank().clearContent();
            level.setBlockAndUpdate(pulled, AllBlocks.FLUID_TANK.defaultBlockState());
            pump(level, FAR.below(), Direction.DOWN, 64);
        });
        waitUntil(context, server, s -> inTank(s, pulled) > 1000, 150, "a pump pulls it out of the spout");
        server.runOnServer(s -> {
            s.overworld().removeBlock(SENDER.above(), false);
            s.overworld().removeBlock(SENDER.above(2), false);
            s.overworld().removeBlock(FAR.below(), false);
            siphon(s, FAR).setReceiver(false);
            for (BlockPos pos : List.of(SENDER, NEAR, FAR))
                siphon(s, pos).tank().clearContent();
        });
        context.waitTicks(5);
    }

    /** Made a sender or closed while a pump pulls from it: the pump gets nothing more, and nothing is doubled. */
    private void testTurningWhilePumped(ClientGameTestContext context, TestServerContext server) {
        BlockPos pulled = FAR.below(2);
        server.runOnServer(s -> {
            ((FluidTankBlockEntity) s.overworld().getBlockEntity(pulled)).getTankInventory().clearContent();
            tune(siphon(s, FAR), true);
            siphon(s, FAR).tank().setFluid(water(4000));
            pump(s.overworld(), FAR.below(), Direction.DOWN, 32);
        });
        waitUntil(context, server, s -> inTank(s, pulled) > 200, 150, "a slow pump pulls from it");
        server.runOnServer(s -> clickFace(s, FAR, Direction.NORTH, new ItemStack(AllItems.WRENCH), false));
        int after = server.computeOnServer(s -> inTank(s, pulled));
        context.waitTicks(40);
        server.runOnServer(s -> check(inTank(s, pulled) == after && held(s, FAR) == 4000 - after,
            "a sender now, it keeps the rest: " + inTank(s, pulled) + " + " + held(s, FAR)));
        server.runOnServer(s -> clickFace(s, FAR, Direction.NORTH, new ItemStack(AllItems.WRENCH), false));
        waitUntil(context, server, s -> inTank(s, pulled) > after + 200, 150, "a receiver again, the pump goes on");
        server.runOnServer(s -> s.overworld().setBlockAndUpdate(FAR.west(), Blocks.REDSTONE_BLOCK.defaultBlockState()));
        context.waitTicks(10);
        int closed = server.computeOnServer(s -> inTank(s, pulled));
        context.waitTicks(20);
        server.runOnServer(s -> {
            FluidInventory end = tank(s, FAR, Direction.DOWN);
            check(inTank(s, pulled) == closed && held(s, FAR) == 4000 - closed, "closed, it gives nothing");
            check(end != null && end.stream(Direction.DOWN).findAny().isEmpty(), "and shows pipes no liquid, but they stay joined");
            clickFace(s, FAR, Direction.NORTH, new ItemStack(AllItems.WRENCH), false);
            check(siphon(s, FAR).status() == Status.POWERED && !siphon(s, FAR).isReceiver(), "a wrench doesn't open it");
            clickFace(s, FAR, Direction.NORTH, new ItemStack(AllItems.WRENCH), false);
            s.overworld().removeBlock(FAR.west(), false);
        });
        waitUntil(context, server, s -> inTank(s, pulled) == 4000 && held(s, FAR) == 0, 300, "open again, the pump gets all the rest");
        server.runOnServer(s -> {
            s.overworld().removeBlock(FAR.below(), false);
            siphon(s, FAR).setReceiver(false);
        });
        context.waitTicks(5);
    }

    /** To a dimension and back: only while its spot is loaded, which the Siphon never does itself. */
    private void testOtherDimensions(ClientGameTestContext context, TestServerContext server) {
        for (ResourceKey<Level> dimension : List.of(Level.NETHER, Level.END)) {
            String name = dimension.identifier().getPath(), in = "execute in " + dimension.identifier() + " run ";
            Fluid fluid = dimension == Level.END ? ElsewhereFluids.GLOAM : Fluids.WATER;
            server.runCommand(in + "forceload add 996 996 1004 1004");
            waitUntil(context, server, s -> isLoaded(s, dimension), 200, name + ": the spot loads");
            server.runCommand(in + "fill 998 101 998 1002 104 1002 minecraft:air");
            server.runOnServer(s -> place(s.getLevel(dimension), THERE, Direction.DOWN, true));
            context.waitTicks(5);
            server.runOnServer(s -> {
                there(s, dimension).activate();
                tune(there(s, dimension), true);
                there(s, dimension).setFilter(new ItemStack(fluid.getBucket()));
                siphon(s, SENDER).setFilter(new ItemStack(fluid.getBucket()));
            });
            context.waitTicks(5);
            server.runCommand(in + "forceload remove all");
            waitUntil(context, server, s -> !isLoaded(s, dimension), 600, name + ": the spot unloads");
            server.runOnServer(s -> pumpIn(s, fluid, 3000));
            context.waitTicks(100);
            server.runOnServer(s -> check(held(s, SENDER) == 3000 && siphon(s, SENDER).status() == Status.NOT_LOADED
                && siphon(s, SENDER).receivers() == 0 && !isLoaded(s, dimension),
                name + ": the liquid waits and the spot stays unloaded: " + siphon(s, SENDER).status()));
            server.runCommand(in + "forceload add 996 996 1004 1004");
            waitUntil(context, server, s -> isLoaded(s, dimension) && held(s, SENDER) == 0, 200,
                name + ": once it is loaded, the liquid goes there");
            server.runOnServer(s -> {
                FluidStack there = there(s, dimension).tank().getFluid();
                check(there.isOf(fluid) && there.getAmount() == 3000 * GloamTank.MB, name + ": all of it: " + there);
                siphon(s, SENDER).setReceiver(true);
                there(s, dimension).setReceiver(false);
            });
            waitUntil(context, server, s -> held(s, SENDER) == 3000 && there(s, dimension).tank().isEmpty(), 60,
                name + ": and it comes back");
            server.runOnServer(s -> {
                siphon(s, SENDER).tank().clearContent();
                tune(siphon(s, SENDER), false);
                s.getLevel(dimension).destroyBlock(THERE, false);
            });
            server.runCommand(in + "forceload remove all");
            context.waitTicks(12);
            server.runOnServer(s -> check(siphon(s, SENDER).receivers() == 0, name + ": a broken one is forgotten"));
        }
    }

    private void testScreen(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            siphon(s, SENDER).frequency().setFrequency(true, ItemStack.EMPTY);
            siphon(s, SENDER).frequency().setFrequency(false, ItemStack.EMPTY);
            siphon(s, SENDER).setFilter(ItemStack.EMPTY);
            player(s).getInventory().clearContent();
            player(s).getInventory().setItem(9, new ItemStack(Items.ENDER_PEARL, 16));
            player(s).getInventory().setItem(10, new ItemStack(Items.AMETHYST_SHARD, 16));
            player(s).getInventory().setItem(11, new ItemStack(Items.COBBLESTONE));
            player(s).getInventory().setItem(12, new ItemStack(Items.WATER_BUCKET));
            look(player(s), new Vec3(0.5, Y1, 3), Vec3.atCenterOf(SENDER));
        });
        context.waitTicks(5);
        server.runOnServer(s -> clickFace(s, SENDER, Direction.SOUTH, ItemStack.EMPTY, false));
        context.waitTicks(10);
        check(context.computeOnClient(mc -> mc.gui.screen() instanceof SiphonScreen), "a click opens the screen");
        for (int i = 0; i < 2; i++) {
            click(context, 3 + i, ContainerInput.PICKUP);
            click(context, i, ContainerInput.PICKUP);
            click(context, 3 + i, ContainerInput.PICKUP);
        }
        for (int i = 0; i < 2; i++) {
            click(context, 5 + i, ContainerInput.PICKUP);
            click(context, SiphonMenu.FILTER, ContainerInput.PICKUP);
            click(context, 5 + i, ContainerInput.PICKUP);
            context.waitTicks(5);
            String shown = context.computeOnClient(mc -> mc.player.containerMenu.getSlot(SiphonMenu.FILTER).getItem()
                .getItem().toString());
            check(shown.equals(i == 0 ? "minecraft:air" : "minecraft:water_bucket"), "the filter slot shows " + shown);
        }
        press(context, "Nearest first");
        context.runOnClient(mc -> mc.gui.toastManager().clear());
        context.takeScreenshot("gloam_siphon_screen");
        server.runOnServer(s -> {
            GloamSiphonBlockEntity siphon = siphon(s, SENDER);
            check(siphon.channel().first().getStack().is(Items.ENDER_PEARL) && siphon.channel().last().getStack()
                .is(Items.AMETHYST_SHARD) && player(s).getInventory().countItem(Items.ENDER_PEARL) == 16,
                "two clicks link it, and the player keeps the items");
            check(siphon.filter().is(Items.WATER_BUCKET) && player(s).getInventory().countItem(Items.WATER_BUCKET) == 1,
                "another sets its filter, and the player keeps the bucket");
            check(siphon.split() == GulletSplit.NEAREST, "a button sets who gets the liquid: " + siphon.split());
        });
        context.runOnClient(mc -> mc.gui.screen().onClose());
    }

    private static void click(ClientGameTestContext context, int slot, ContainerInput input) {
        context.runOnClient(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, slot, 0, input,
            mc.player));
        context.waitTicks(2);
    }

    private static void press(ClientGameTestContext context, String name) {
        context.runOnClient(mc -> mc.gui.screen().children().stream().filter(AbstractButton.class::isInstance)
            .map(AbstractButton.class::cast).filter(button -> button.getMessage().getString().equals(name)).findFirst()
            .orElseThrow().onPress(null));
        context.waitTicks(10);
    }

    private static void clickFace(MinecraftServer s, BlockPos pos, Direction face, ItemStack held, boolean sneaking) {
        player(s).setItemInHand(InteractionHand.MAIN_HAND, held);
        player(s).setShiftKeyDown(sneaking);
        player(s).gameMode.useItemOn(player(s), s.overworld(), held, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos).add(face.getUnitVec3().scale(0.5)), face, pos, false));
        player(s).setShiftKeyDown(false);
        player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static void place(ServerLevel level, BlockPos pos, Direction facing, boolean receives) {
        level.setBlockAndUpdate(pos, ElsewhereBlocks.GLOAM_SIPHON.defaultBlockState()
            .setValue(GloamSiphonBlock.FACING, facing).setValue(GloamSiphonBlock.RECEIVES, receives));
    }

    /** One that is placed as a receiver or a sender. */
    private static ItemStack item(boolean receives) {
        ItemStack stack = new ItemStack(ElsewhereItems.GLOAM_SIPHON);
        stack.set(ElsewhereDataComponents.SIPHON_SETTINGS,
            new SiphonSettings(GulletChannel.NONE, Optional.empty(), false, receives));
        return stack;
    }

    /** A pump turned by a motor next to it. */
    private static void pump(ServerLevel level, BlockPos pos, Direction facing, int rpm) {
        level.setBlockAndUpdate(pos, AllBlocks.MECHANICAL_PUMP.defaultBlockState().setValue(PumpBlock.FACING, facing));
        level.setBlockAndUpdate(pos.east(), AllBlocks.COGWHEEL.defaultBlockState()
            .setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        level.setBlockAndUpdate(pos.east().above(), AllBlocks.CREATIVE_MOTOR.defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.DOWN));
        ((CreativeMotorBlockEntity) level.getBlockEntity(pos.east().above())).generatedSpeed.setValue(rpm);
    }

    private static void tune(GloamSiphonBlockEntity siphon, boolean receives) {
        siphon.frequency().setFrequency(true, new ItemStack(Items.ENDER_PEARL));
        siphon.frequency().setFrequency(false, new ItemStack(Items.AMETHYST_SHARD));
        siphon.setFilter(new ItemStack(Items.WATER_BUCKET));
        siphon.setSplit(GulletSplit.ROUND_ROBIN);
        siphon.setReceiver(receives);
    }

    private static FluidStack water(int mb) {
        return liquid(Fluids.WATER, mb);
    }

    private static FluidStack liquid(Fluid fluid, int mb) {
        return new FluidStack(fluid, mb * GloamTank.MB);
    }

    /** What a pipe finds there. */
    private static FluidInventory tank(MinecraftServer s, BlockPos pos, Direction side) {
        return FluidHelper.getFluidInventory(s.overworld(), pos, side);
    }

    /** Puts water in at the sender's opening like a pipe; returns how much went in. */
    private static int pumpIn(MinecraftServer s, int mb) {
        return pumpIn(s, Fluids.WATER, mb);
    }

    private static int pumpIn(MinecraftServer s, Fluid fluid, int mb) {
        FluidStack stack = liquid(fluid, mb);
        return tank(s, SENDER, Direction.UP).insert(stack, stack.getAmount(), Direction.UP) / GloamTank.MB;
    }

    private static int held(MinecraftServer s, BlockPos pos) {
        return siphon(s, pos).tank().millibuckets();
    }

    private static int inTank(MinecraftServer s, BlockPos pos) {
        return ((FluidTankBlockEntity) s.overworld().getBlockEntity(pos)).getTankInventory().getFluid().getAmount()
            / GloamTank.MB;
    }

    private static int dropped(MinecraftServer s) {
        return s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(TARGET).inflate(20)).stream()
            .filter(entity -> entity.getItem().is(ElsewhereItems.GLOAM_SIPHON)).mapToInt(entity -> entity.getItem().getCount())
            .sum();
    }

    private static boolean isLoaded(MinecraftServer s, ResourceKey<Level> dimension) {
        return s.getLevel(dimension).isLoaded(THERE);
    }

    private static GloamSiphonBlockEntity there(MinecraftServer s, ResourceKey<Level> dimension) {
        return (GloamSiphonBlockEntity) s.getLevel(dimension).getBlockEntity(THERE);
    }

    private static GloamSiphonBlockEntity siphon(MinecraftServer s, BlockPos pos) {
        return s.overworld().getBlockEntity(pos) instanceof GloamSiphonBlockEntity siphon ? siphon : null;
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
