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
import com.zurrtum.create.content.equipment.clipboard.ClipboardCloneable;
import com.zurrtum.create.content.fluids.pump.PumpBlock;
import com.zurrtum.create.content.fluids.tank.FluidTankBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.foundation.fluid.FluidHelper;
import com.zurrtum.create.foundation.utility.BlockHelper;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.client.siphon.SiphonScreen;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.gloam.GloamTank;
import io.github.soryyyn.elsewhere.gullet.GulletDirection;
import io.github.soryyyn.elsewhere.gullet.GulletSplit;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonBlockEntity;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonBlockEntity.Status;
import io.github.soryyyn.elsewhere.siphon.SiphonMenu;
import io.github.soryyyn.elsewhere.siphon.SiphonPartBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * Gloam Siphons: placing, turning and breaking one in every direction, what opens and closes it, who gets the liquid, why
 * it waits, pumps and tanks at its ends, its screen, and liquid to the Nether, the End and back.
 */
public class GloamSiphonClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200, Y1 = Y + 1;
    /** The exits. All but {@link #LYING} stand. */
    private static final BlockPos SENDER = new BlockPos(0, Y1, 0), NEAR = new BlockPos(6, Y1 + 3, 0),
        FAR = new BlockPos(12, Y1 + 3, 0), LYING = new BlockPos(6, Y1, 8), THERE = new BlockPos(1000, 101, 1000);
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
            testCopying(context, server);

            server.runOnServer(s -> {
                for (BlockPos pos : List.of(SENDER, NEAR, FAR))
                    place(s.overworld(), pos, Direction.DOWN);
            });
            context.waitTicks(5);
            testOpening(context, server);
            testClipboard(server);
            testSharing(context, server);
            testFilters(context, server);
            testFilterSlot(context, server);
            testPouring(context, server);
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
        server.runOnServer(s -> {
            check(s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,
                Identifier.parse("create_elsewhere:mechanical_crafting/gloam_siphon"))).isPresent(), "the recipe loads");
            s.overworld().setBlockAndUpdate(TARGET, Blocks.STONE.defaultBlockState());
        });
        for (Direction face : Direction.values())
            for (boolean sneaking : List.of(false, true)) {
                server.runOnServer(s -> clickFace(s, TARGET, face, new ItemStack(ElsewhereItems.GLOAM_SIPHON), sneaking));
                context.waitTicks(3);
                server.runOnServer(s -> {
                    BlockPos near = TARGET.relative(face), far = near.relative(face);
                    BlockPos exit = sneaking ? far : near;
                    GloamSiphonBlockEntity siphon = siphon(s, exit);
                    check(siphon != null && siphon.facing() == (sneaking ? face : face.getOpposite())
                        && isEntry(s, sneaking ? near : far), "placed on the " + face + " side"
                        + (sneaking ? " sneaking, its entry is at the block" : ", its exit points at the block"));
                    s.overworld().destroyBlock(sneaking ? near : far, true, player(s));
                });
                context.waitTicks(3);
                server.runOnServer(s -> {
                    check(isGone(s, TARGET.relative(face)) && isGone(s, TARGET.relative(face, 2)) && dropped(s) == 1,
                        "breaking its entry breaks both and drops one: " + dropped(s));
                    s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(TARGET).inflate(20)).forEach(Entity::discard);
                });
            }
        server.runOnServer(s -> {
            place(s.overworld(), TARGET.above(), Direction.DOWN);
            s.overworld().setBlockAndUpdate(TARGET.north(2), Blocks.STONE.defaultBlockState());
        });
        context.waitTicks(3);
        server.runOnServer(s -> {
            player(s).gameMode.destroyBlock(TARGET.above(2));
            clickFace(s, TARGET, Direction.NORTH, new ItemStack(ElsewhereItems.GLOAM_SIPHON), false);
        });
        context.waitTicks(3);
        server.runOnServer(s -> {
            check(isGone(s, TARGET.above()) && dropped(s) == 0, "in creative it goes without dropping: " + dropped(s));
            check(isGone(s, TARGET.north()) && s.overworld().getBlockState(TARGET.north(2)).is(Blocks.STONE),
                "without room for both it isn't placed");
            s.overworld().removeBlock(TARGET.north(2), false);
            player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ElsewhereItems.GLOAM_SIPHON));
            look(player(s), Vec3.atBottomCenterOf(TARGET).add(3, 0, 3), Vec3.atCenterOf(TARGET));
        });
        context.waitTicks(15);
        context.takeScreenshot("gloam_siphon_preview");
        server.runOnServer(s -> player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
    }

    /** A wrench swaps entry and exit, whichever half it is used on, and everything else stays. */
    private void testWrench(ClientGameTestContext context, TestServerContext server) {
        BlockPos exit = TARGET.above();
        server.runOnServer(s -> place(s.overworld(), exit, Direction.DOWN));
        context.waitTicks(3);
        server.runOnServer(s -> {
            siphon(s, exit).activate();
            tune(siphon(s, exit), GulletDirection.RECEIVE);
        });
        context.waitTicks(3);
        server.runOnServer(s -> {
            siphon(s, exit).tank().setFluid(water(700));
            clickFace(s, exit.above(), Direction.UP, new ItemStack(AllItems.WRENCH), false);
        });
        context.waitTicks(3);
        server.runOnServer(s -> {
            GloamSiphonBlockEntity turned = siphon(s, exit.above());
            check(turned != null && turned.facing() == Direction.UP && isEntry(s, exit), "a wrench swaps entry and exit");
            check(turned != null && turned.tank().millibuckets() == 700 && turned.direction() == GulletDirection.RECEIVE
                && turned.channel().first().getStack().is(Items.ENDER_PEARL) && turned.status().works(),
                "it keeps its liquid, its settings and its Gloam");
            check(dropped(s) == 0, "and drops nothing");
        });
        check(context.computeOnClient(mc -> mc.level.getBlockEntity(exit.above()) instanceof GloamSiphonBlockEntity siphon
            && siphon.tank().millibuckets() == 700), "the client sees it turned too");
        server.runOnServer(s -> {
            s.overworld().destroyBlock(exit, false);
            s.overworld().removeBlock(TARGET, false);
        });
        context.waitTicks(3);
    }

    /** Copies made by commands, structures and schematics are whole, and contraptions leave it alone. */
    private void testCopying(ClientGameTestContext context, TestServerContext server) {
        BlockPos exit = TARGET.above(), cloned = new BlockPos(5, Y1 + 5, 10), turned = new BlockPos(10, Y1 + 5, 10),
            printed = new BlockPos(15, Y1 + 5, 10);
        server.runOnServer(s -> {
            s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(TARGET).inflate(20)).forEach(Entity::discard);
            place(s.overworld(), exit, Direction.EAST);
            place(s.overworld(), printed, Direction.DOWN);
        });
        context.waitTicks(3);
        server.runOnServer(s -> {
            check(isEntry(s, exit.west()), "a command that places only the exit gets the entry too");
            siphon(s, exit).activate();
        });
        server.runCommand("clone " + at(exit.west()) + " " + at(exit) + " " + at(cloned.west()));
        server.runOnServer(s -> {
            StructureTemplate template = new StructureTemplate();
            template.fillFromWorld(s.overworld(), exit.west(), new Vec3i(2, 1, 1), false, List.of());
            template.placeInWorld(s.overworld(), turned, turned,
                new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90), s.overworld().getRandom(),
                Block.UPDATE_CLIENTS);
            BlockHelper.placeSchematicBlock(s.overworld(), s.overworld().getBlockState(exit)
                .setValue(SiphonPartBlock.FACING, Direction.DOWN).setValue(SiphonPartBlock.OPEN, true), printed, null, null);
        });
        context.waitTicks(4);
        server.runOnServer(s -> {
            check(siphon(s, cloned) != null && isEntry(s, cloned.west()), "a cloned Siphon is whole");
            check(siphon(s, turned.south()) != null && siphon(s, turned.south()).facing() == Direction.SOUTH
                && isEntry(s, turned), "a structure turned by 90 degrees is whole");
            check(!s.overworld().getBlockState(printed).getValue(SiphonPartBlock.OPEN), "a printed one is closed");
            check(dropped(s) == 0, "none of them dropped anything");
            for (BlockPos pos : List.of(exit, exit.west()))
                check(!BlockMovementChecks.isMovementAllowed(s.overworld().getBlockState(pos), s.overworld(), pos),
                    "contraptions don't take it");
            for (BlockPos pos : List.of(exit, cloned, turned.south(), printed))
                s.overworld().destroyBlock(pos, false);
        });
        context.waitTicks(3);
    }

    /** A clipboard copies the link and the modes, from and to either half. */
    private void testClipboard(TestServerContext server) {
        server.runOnServer(s -> {
            GloamSiphonBlockEntity from = siphon(s, SENDER), to = siphon(s, NEAR);
            from.setMode(GulletDirection.SEND, GulletSplit.NEAREST);
            to.frequency().setFrequency(true, new ItemStack(Items.CLOCK));
            to.setFilter(new ItemStack(Items.LAVA_BUCKET));
            TagValueOutput copied = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, s.registryAccess());
            clipboard(s, SENDER.above()).writeToClipboard(copied, Direction.NORTH);
            clipboard(s, NEAR.above()).readFromClipboard(TagValueInput.create(ProblemReporter.DISCARDING,
                s.registryAccess(), copied.buildResult()), player(s), Direction.NORTH, false);
            check(to.channel().equals(from.channel()) && to.direction() == GulletDirection.SEND
                && to.split() == GulletSplit.NEAREST && to.filter().is(Items.WATER_BUCKET),
                "a clipboard copies its link, filter and modes: " + to.direction() + ", " + to.split());
            tune(from, GulletDirection.SEND);
            tune(to, GulletDirection.RECEIVE);
        });
    }

    private static ClipboardCloneable clipboard(MinecraftServer s, BlockPos pos) {
        return (ClipboardCloneable) s.overworld().getBlockEntity(pos);
    }

    private static String at(BlockPos pos) {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }

    /** What goggles show on the Siphon with its exit there. */
    private static List<String> goggles(ClientGameTestContext context, BlockPos exit) {
        return context.computeOnClient(mc -> {
            List<Component> lines = new ArrayList<>();
            if (BlockEntityBehaviour.get(mc.level, exit, TooltipBehaviour.TYPE) instanceof IHaveGoggleInformation goggles)
                goggles.addToGoggleTooltip(lines, false);
            return lines.stream().map(line -> line.getString().strip()).toList();
        });
    }

    private void testOpening(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            check(siphon(s, SENDER).status() == Status.NO_GLOAM, "closed without Gloam: " + siphon(s, SENDER).status());
            tune(siphon(s, SENDER), GulletDirection.SEND);
            check(pumpIn(s, 100) == 0, "and takes in nothing");
            siphon(s, SENDER).frequency().setFrequency(true, ItemStack.EMPTY);
            siphon(s, SENDER).frequency().setFrequency(false, ItemStack.EMPTY);
            clickFace(s, SENDER.above(), Direction.NORTH, new ItemStack(ElsewhereFluids.GLOAM_BUCKET), false);
            clickFace(s, NEAR, Direction.NORTH, new ItemStack(ElsewhereFluids.GLOAM_BUCKET), false);
            clickFace(s, FAR, Direction.NORTH, new ItemStack(ElsewhereFluids.GLOAM_BUCKET), false);
        });
        context.waitTicks(5);
        server.runOnServer(s -> {
            GloamSiphonBlockEntity sender = siphon(s, SENDER);
            check(sender.status() == Status.UNSET && s.overworld().getBlockState(SENDER.above()).getValue(SiphonPartBlock.OPEN),
                "a bucket of Gloam opens both halves, but it needs items: " + sender.status());
            check(pumpIn(s, 100) == 0, "without items it takes in nothing");
            tune(sender, GulletDirection.SEND);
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
            tune(sender, GulletDirection.SEND);
            tune(siphon(s, NEAR), GulletDirection.RECEIVE);
            tune(siphon(s, FAR), GulletDirection.RECEIVE);
            check(s.overworld().getBlockEntity(SENDER) == sender && tank(s, SENDER, Direction.DOWN) != null
                && tank(s, SENDER, Direction.NORTH) == null && tank(s, SENDER.above(), Direction.UP) != null
                && tank(s, SENDER.above(), Direction.DOWN) == null, "pipes only join its two ends");
        });
        context.waitTicks(10);
        server.runOnServer(s -> {
            check(siphon(s, SENDER).receivers() == 2, "it counts those it reaches: " + siphon(s, SENDER).receivers());
            check(tank(s, NEAR.above(), Direction.UP).insert(water(100), water(100).getAmount(), Direction.UP) == 0,
                "a receiver takes in nothing at its entry");
            s.overworld().setBlockAndUpdate(SENDER.above().east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        });
        context.waitTicks(10);
        server.runOnServer(s -> {
            check(siphon(s, SENDER).status() == Status.POWERED && pumpIn(s, 100) == 0, "a signal at either half closes it");
            s.overworld().removeBlock(SENDER.above().east(), false);
        });
        context.waitTicks(10);
        server.runOnServer(s -> check(siphon(s, SENDER).status() == Status.IDLE, "and it opens again after it"));
    }

    private void testSharing(ClientGameTestContext context, TestServerContext server) {
        for (int i = 0; i < 4; i++) {
            server.runOnServer(s -> pumpIn(s, 200));
            context.waitTicks(2);
        }
        server.runOnServer(s -> check(held(s, NEAR) == 400 && held(s, FAR) == 400 && held(s, SENDER) == 0,
            "round robin: " + held(s, NEAR) + " and " + held(s, FAR)));
        server.runOnServer(s -> {
            siphon(s, SENDER).setMode(GulletDirection.SEND, GulletSplit.NEAREST);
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
        check(goggles.size() == 4 && goggles.get(1).contains("Water") && goggles.get(1).contains("4")
            && goggles.get(2).contains("2"), "goggles show the liquid, how many it reaches and why it waits: " + goggles);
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
            siphon(s, NEAR).setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
            siphon(s, FAR).frequency().setFrequency(true, new ItemStack(Items.CLOCK));
        });
        context.waitTicks(30);
        server.runOnServer(s -> {
            check(siphon(s, SENDER).status() == Status.NO_RECEIVER && siphon(s, SENDER).receivers() == 0
                && held(s, SENDER) == 4000, "another link or mode gets nothing: " + siphon(s, SENDER).status());
            for (BlockPos pos : List.of(SENDER, NEAR, FAR))
                siphon(s, pos).tank().clearContent();
            tune(siphon(s, NEAR), GulletDirection.RECEIVE);
        });
        context.waitTicks(5);
    }

    /** Several liquids on one link: each goes where the filter lets it in. */
    private void testFilters(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            tune(siphon(s, SENDER), GulletDirection.SEND);
            tune(siphon(s, FAR), GulletDirection.RECEIVE);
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
            siphon(s, SENDER).setFilter(new ItemStack(ElsewhereFluids.GLOAM_BUCKET));
            pumpIn(s, ElsewhereFluids.GLOAM, 500);
        });
        context.waitTicks(30);
        server.runOnServer(s -> {
            check(held(s, SENDER) == 500 && siphon(s, SENDER).status() == Status.NOT_WANTED
                && siphon(s, SENDER).receivers() == 0, "Gloam waits, as nobody lets it in: " + siphon(s, SENDER).status());
            for (BlockPos pos : List.of(SENDER, NEAR, FAR))
                siphon(s, pos).tank().clearContent();
            tune(siphon(s, SENDER), GulletDirection.SEND);
            siphon(s, FAR).setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
        });
        context.waitTicks(5);
    }

    /** The filter is on the sides of the funnel's rim too, and a click there sets it as on a Funnel. */
    private void testFilterSlot(ClientGameTestContext context, TestServerContext server) {
        BlockPos lying = new BlockPos(-4, Y1 + 1, 0);
        server.runOnServer(s -> {
            place(s.overworld(), lying, Direction.WEST);
            siphon(s, SENDER).setFilter(ItemStack.EMPTY);
        });
        context.waitTicks(5);
        clickSlot(context, server, lying.east(), Direction.UP, Items.LAVA_BUCKET);
        server.runOnServer(s -> {
            check(siphon(s, lying).filter().isEmpty(), "before it is opened the slot isn't there");
            siphon(s, lying).activate();
            tune(siphon(s, lying), GulletDirection.SEND);
        });
        context.waitTicks(10);
        clickSlot(context, server, lying.east(), Direction.UP, Items.LAVA_BUCKET);
        clickSlot(context, server, SENDER.above(), Direction.SOUTH, Items.WATER_BUCKET);
        server.runOnServer(s -> check(siphon(s, lying).filter().is(Items.LAVA_BUCKET)
            && siphon(s, SENDER).filter().is(Items.WATER_BUCKET), "a click on the rim sets the filter, also lying down"));
        clickSlot(context, server, SENDER.above(), Direction.EAST, Items.COBBLESTONE);
        clickSlot(context, server, SENDER.above(), Direction.EAST, AllItems.WRENCH);
        server.runOnServer(s -> {
            check(siphon(s, SENDER).filter().is(Items.WATER_BUCKET), "cobblestone and a wrench don't change it");
            player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            look(player(s), new Vec3(-1.3, Y1 + 1, 3), new Vec3(-1, Y1 + 1.4, 0.5));
        });
        context.waitTicks(15);
        context.takeScreenshot("gloam_siphon_filter");
        server.runOnServer(s -> look(player(s), new Vec3(1, Y1 + 0.4, 2.2), Vec3.atCenterOf(SENDER.above()).add(0, 0.3, 0.45)));
        context.waitTicks(15);
        context.takeScreenshot("gloam_siphon_filter_hovered");
        server.runOnServer(s -> s.overworld().destroyBlock(lying, false));
        context.waitTicks(5);
    }

    /** What a click of the player on the rim of the funnel at {@code entry} does on their side and on the server's. */
    private static void clickSlot(ClientGameTestContext context, TestServerContext server, BlockPos entry, Direction side,
        Item held) {
        server.runOnServer(s -> {
            player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(held));
            look(player(s), Vec3.atCenterOf(entry).add(0.5, 1, 2), Vec3.atCenterOf(entry));
        });
        context.waitTicks(5);
        context.runOnClient(mc -> {
            Direction mouth = mc.level.getBlockState(entry).getValue(SiphonPartBlock.FACING).getOpposite();
            Vec3 at = Vec3.atCenterOf(entry).add(mouth.getUnitVec3().scale(5 / 16.0)).add(side.getUnitVec3().scale(0.5));
            ValueSettingsInputHandler.onBlockActivated(mc.level, mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(at, side, entry, false));
        });
        context.waitTicks(5);
    }

    /** Two senders to one full receiver: both get their part of what it can still take. */
    private void testManySenders(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            tune(siphon(s, FAR), GulletDirection.RECEIVE);
            tune(siphon(s, LYING), GulletDirection.SEND);
            for (BlockPos pos : List.of(SENDER, LYING, FAR))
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
            int one = 4000 - held(s, SENDER), other = 4000 - held(s, LYING);
            check(one + other == 40 * 128 && held(s, FAR) == 4000, "they fill it again: " + (one + other) + " mB");
            check(Math.abs(one - other) <= 256, "and take turns: " + one + " and " + other);
            for (BlockPos pos : List.of(SENDER, LYING, FAR))
                siphon(s, pos).tank().clearContent();
            siphon(s, FAR).setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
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
            place(s.overworld(), LYING, Direction.EAST);
            s.overworld().setBlockAndUpdate(LYING.east(2), AllBlocks.FLUID_TANK.defaultBlockState());
        });
        waitUntil(context, server, s -> inTank(s, below) == 1500, 30, "once it is gone it pours on");
        server.runOnServer(s -> {
            siphon(s, LYING).activate();
            siphon(s, NEAR).setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
            tune(siphon(s, LYING), GulletDirection.RECEIVE);
            pumpIn(s, 300);
        });
        waitUntil(context, server, s -> inTank(s, LYING.east(2)) == 300, 40, "one that lies down pours sideways");
        server.runOnServer(s -> {
            siphon(s, LYING).setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
            tune(siphon(s, NEAR), GulletDirection.RECEIVE);
        });
        context.waitTicks(5);
    }

    /** One pair keeps up with a Mechanical Pump at 256 RPM, and another pump can empty the receiver. */
    private void testPump(ClientGameTestContext context, TestServerContext server) {
        BlockPos below = NEAR.below(3), pulled = FAR.below(2);
        server.runOnServer(s -> {
            ((FluidTankBlockEntity) s.overworld().getBlockEntity(below)).getTankInventory().clearContent();
            ServerLevel level = s.overworld();
            level.setBlockAndUpdate(SENDER.above(3), AllBlocks.CREATIVE_FLUID_TANK.defaultBlockState());
            ((FluidTankBlockEntity) level.getBlockEntity(SENDER.above(3))).getTankInventory().setFluid(water(8000));
            pump(level, SENDER.above(2), Direction.DOWN, 256);
        });
        waitUntil(context, server, s -> inTank(s, below) > 0, 100, "pumped water arrives");
        int before = server.computeOnServer(s -> inTank(s, below));
        long start = server.computeOnServer(s -> s.overworld().getGameTime());
        server.runOnServer(s -> look(player(s), new Vec3(2.3, Y1 + 2.6, 3.2), Vec3.atCenterOf(SENDER.above())));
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
            siphon(s, NEAR).setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
            tune(siphon(s, FAR), GulletDirection.RECEIVE);
            siphon(s, FAR).tank().clearContent();
            level.setBlockAndUpdate(pulled, AllBlocks.FLUID_TANK.defaultBlockState());
            pump(level, FAR.below(), Direction.DOWN, 64);
        });
        waitUntil(context, server, s -> inTank(s, pulled) > 1000, 150, "a pump pulls it out of the exit");
        server.runOnServer(s -> {
            s.overworld().removeBlock(SENDER.above(2), false);
            s.overworld().removeBlock(FAR.below(), false);
            siphon(s, FAR).setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
            for (BlockPos pos : List.of(SENDER, NEAR, FAR))
                siphon(s, pos).tank().clearContent();
        });
        context.waitTicks(5);
    }

    /** Turned or closed while a pump pulls from its exit: the pump gets nothing more, and nothing is doubled. */
    private void testTurningWhilePumped(ClientGameTestContext context, TestServerContext server) {
        BlockPos pulled = FAR.below(2);
        server.runOnServer(s -> {
            ((FluidTankBlockEntity) s.overworld().getBlockEntity(pulled)).getTankInventory().clearContent();
            tune(siphon(s, FAR), GulletDirection.RECEIVE);
            siphon(s, FAR).tank().setFluid(water(4000));
            pump(s.overworld(), FAR.below(), Direction.DOWN, 32);
        });
        waitUntil(context, server, s -> inTank(s, pulled) > 200, 150, "a slow pump pulls from it");
        server.runOnServer(s -> clickFace(s, FAR, Direction.NORTH, new ItemStack(AllItems.WRENCH), false));
        int after = server.computeOnServer(s -> inTank(s, pulled));
        context.waitTicks(40);
        server.runOnServer(s -> check(inTank(s, pulled) == after && held(s, FAR.above()) == 4000 - after,
            "turned meanwhile, it keeps the rest: " + inTank(s, pulled) + " + " + held(s, FAR.above())));
        server.runOnServer(s -> clickFace(s, FAR, Direction.NORTH, new ItemStack(AllItems.WRENCH), false));
        waitUntil(context, server, s -> inTank(s, pulled) > after + 200, 150, "turned back, the pump goes on");
        server.runOnServer(s -> s.overworld().setBlockAndUpdate(FAR.west(), Blocks.REDSTONE_BLOCK.defaultBlockState()));
        context.waitTicks(10);
        int closed = server.computeOnServer(s -> inTank(s, pulled));
        context.waitTicks(20);
        server.runOnServer(s -> {
            FluidInventory end = tank(s, FAR, Direction.DOWN);
            check(inTank(s, pulled) == closed && held(s, FAR) == 4000 - closed, "closed, it gives nothing");
            check(end != null && end.stream(Direction.DOWN).findAny().isEmpty(), "and shows pipes no liquid, but they stay joined");
            clickFace(s, FAR, Direction.NORTH, new ItemStack(AllItems.WRENCH), false);
            check(siphon(s, FAR.above()).status() == Status.POWERED, "turned while closed, it stays closed");
            clickFace(s, FAR, Direction.NORTH, new ItemStack(AllItems.WRENCH), false);
            s.overworld().removeBlock(FAR.west(), false);
        });
        waitUntil(context, server, s -> inTank(s, pulled) == 4000 && held(s, FAR) == 0, 300, "open again, the pump gets all the rest");
        server.runOnServer(s -> {
            s.overworld().removeBlock(FAR.below(), false);
            siphon(s, FAR).setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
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
            server.runOnServer(s -> place(s.getLevel(dimension), THERE, Direction.DOWN));
            context.waitTicks(5);
            server.runOnServer(s -> {
                there(s, dimension).activate();
                tune(there(s, dimension), GulletDirection.RECEIVE);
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
                siphon(s, SENDER).setMode(GulletDirection.RECEIVE, GulletSplit.ROUND_ROBIN);
                there(s, dimension).setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
            });
            waitUntil(context, server, s -> held(s, SENDER) == 3000 && there(s, dimension).tank().isEmpty(), 60,
                name + ": and it comes back");
            server.runOnServer(s -> {
                siphon(s, SENDER).tank().clearContent();
                tune(siphon(s, SENDER), GulletDirection.SEND);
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
        server.runOnServer(s -> clickFace(s, SENDER.above(), Direction.SOUTH, ItemStack.EMPTY, false));
        context.waitTicks(10);
        check(context.computeOnClient(mc -> mc.gui.screen() instanceof SiphonScreen), "a click on its entry opens the screen");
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
        press(context, "Receive");
        server.runOnServer(s -> {
            GloamSiphonBlockEntity siphon = siphon(s, SENDER);
            check(siphon.channel().first().getStack().is(Items.ENDER_PEARL) && siphon.channel().last().getStack()
                .is(Items.AMETHYST_SHARD) && player(s).getInventory().countItem(Items.ENDER_PEARL) == 16,
                "two clicks link it, and the player keeps the items");
            check(siphon.filter().is(Items.WATER_BUCKET) && player(s).getInventory().countItem(Items.WATER_BUCKET) == 1,
                "another sets its filter, and the player keeps the bucket");
            check(siphon.direction() == GulletDirection.RECEIVE && siphon.split() == GulletSplit.NEAREST,
                "the buttons set its modes: " + siphon.direction() + ", " + siphon.split());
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

    private static void place(ServerLevel level, BlockPos exit, Direction facing) {
        level.setBlockAndUpdate(exit, ElsewhereBlocks.GLOAM_SIPHON.defaultBlockState()
            .setValue(SiphonPartBlock.FACING, facing));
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

    private static void tune(GloamSiphonBlockEntity siphon, GulletDirection direction) {
        siphon.frequency().setFrequency(true, new ItemStack(Items.ENDER_PEARL));
        siphon.frequency().setFrequency(false, new ItemStack(Items.AMETHYST_SHARD));
        siphon.setFilter(new ItemStack(Items.WATER_BUCKET));
        siphon.setMode(direction, GulletSplit.ROUND_ROBIN);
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

    /** Puts water in at the sender's entry like a pipe; returns how much went in. */
    private static int pumpIn(MinecraftServer s, int mb) {
        return pumpIn(s, Fluids.WATER, mb);
    }

    private static int pumpIn(MinecraftServer s, Fluid fluid, int mb) {
        FluidStack stack = liquid(fluid, mb);
        return tank(s, SENDER.above(), Direction.UP).insert(stack, stack.getAmount(), Direction.UP) / GloamTank.MB;
    }

    private static int held(MinecraftServer s, BlockPos exit) {
        return siphon(s, exit).tank().millibuckets();
    }

    private static int inTank(MinecraftServer s, BlockPos pos) {
        return ((FluidTankBlockEntity) s.overworld().getBlockEntity(pos)).getTankInventory().getFluid().getAmount()
            / GloamTank.MB;
    }

    private static boolean isEntry(MinecraftServer s, BlockPos pos) {
        return s.overworld().getBlockState(pos).is(ElsewhereBlocks.GLOAM_SIPHON_ENTRY);
    }

    private static boolean isGone(MinecraftServer s, BlockPos pos) {
        BlockState state = s.overworld().getBlockState(pos);
        return !(state.getBlock() instanceof SiphonPartBlock);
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

    private static GloamSiphonBlockEntity siphon(MinecraftServer s, BlockPos exit) {
        return s.overworld().getBlockEntity(exit) instanceof GloamSiphonBlockEntity siphon ? siphon : null;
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
