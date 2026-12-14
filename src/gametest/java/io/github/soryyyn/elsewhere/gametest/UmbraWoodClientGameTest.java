package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.HangingSignEditScreen;
import net.minecraft.client.gui.screens.inventory.SignEditScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.entity.HangingSignBlockEntity;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The Umbra wood set: an axe strips a log (keeping its axis), a log crafts 4 planks, the sapling lives on Umbra Grass
 * only (not End stone or dirt), bone meal grows it into a tree (logs and leaves, the grass under it stays), random
 * ticks grow it in a shut dark box (no light, like the End's), signs,
 * hanging signs and shelves get their block entities, and a placed sign opens its editor and keeps what is typed.
 * Screenshots: umbra_sign_edit, umbra_hanging_sign_edit (the edit screens), umbra_tree (a grown tree) and umbra_wood
 * (the set in a row).
 */
public class UmbraWoodClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    /** The sapling in the dark box, behind the screenshots. */
    private static final BlockPos DARK = new BlockPos(0, Y + 1, 45);
    /** The set in the creative tab's order, then the potted sapling. */
    static final List<String> SET = List.of("umbra_log", "umbra_wood", "stripped_umbra_log", "stripped_umbra_wood",
        "umbra_planks", "umbra_stairs", "umbra_slab", "umbra_fence", "umbra_fence_gate", "umbra_door", "umbra_trapdoor",
        "umbra_pressure_plate", "umbra_button", "umbra_sign", "umbra_hanging_sign", "umbra_shelf", "umbra_leaves",
        "umbra_sapling", "potted_umbra_sapling");

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        List<String> failures = new ArrayList<>();
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
                "gamemode creative @a",
                "fill -22 " + (Y - 1) + " -12 22 " + (Y + 20) + " 12 minecraft:air",
                "fill -22 " + (Y - 1) + " -12 22 " + Y + " 12 minecraft:end_stone",
                // a shut stone box, tall enough for a tree, for the sapling growing in the dark
                "fill " + (DARK.getX() - 3) + " " + (Y - 1) + " " + (DARK.getZ() - 3) + " " + (DARK.getX() + 3) + " "
                    + (Y + 24) + " " + (DARK.getZ() + 3) + " minecraft:stone hollow",
                "setblock " + DARK.getX() + " " + Y + " " + DARK.getZ() + " create_elsewhere:umbra_grass",
                "setblock " + DARK.getX() + " " + (Y + 1) + " " + DARK.getZ() + " create_elsewhere:umbra_sapling"))
                server.runCommand(command);
            context.waitTicks(20);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
                strip(failures, level, player);
                planks(failures, s);
                sapling(failures, level);
                grow(failures, level);
                growInTheDark(failures, level);
                blockEntities(failures, level, player);
            });
            signEditing(failures, context, server);
            screenshots(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Umbra wood test failed: " + failures);
        LOGGER.info("Umbra wood test passed");
    }

    private static void strip(List<String> failures, ServerLevel level, ServerPlayer player) {
        BlockPos log = new BlockPos(-20, Y + 1, -10);
        BlockPos wood = new BlockPos(-18, Y + 1, -10);
        level.setBlockAndUpdate(log, ElsewhereBlocks.UMBRA_LOG.defaultBlockState()
            .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        level.setBlockAndUpdate(wood, ElsewhereBlocks.UMBRA_WOOD.defaultBlockState());
        for (BlockPos pos : List.of(log, wood)) {
            ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
            player.setItemInHand(InteractionHand.MAIN_HAND, axe);
            axe.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
        }
        BlockState stripped = level.getBlockState(log);
        check(failures, stripped.is(ElsewhereBlocks.STRIPPED_UMBRA_LOG)
                && stripped.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.X,
            "an axe strips a lying Umbra log and it keeps lying: " + stripped);
        check(failures, level.getBlockState(wood).is(ElsewhereBlocks.STRIPPED_UMBRA_WOOD),
            "an axe strips Umbra wood: " + level.getBlockState(wood));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static void planks(List<String> failures, MinecraftServer server) {
        for (ItemStack log : List.of(new ItemStack(ElsewhereItems.UMBRA_LOG), new ItemStack(ElsewhereItems.STRIPPED_UMBRA_WOOD))) {
            CraftingInput input = CraftingInput.of(1, 1, List.of(log));
            ItemStack result = server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, server.overworld())
                .map(holder -> holder.value().assemble(input)).orElse(ItemStack.EMPTY);
            check(failures, result.is(ElsewhereItems.UMBRA_PLANKS) && result.getCount() == 4,
                "a " + log.getItem() + " crafts 4 Umbra planks: " + result);
        }
    }

    private static void sapling(List<String> failures, ServerLevel level) {
        BlockState sapling = ElsewhereBlocks.UMBRA_SAPLING.defaultBlockState();
        int x = -14;
        for (BlockState ground : List.of(Blocks.END_STONE.defaultBlockState(), Blocks.DIRT.defaultBlockState(),
            Blocks.GRASS_BLOCK.defaultBlockState(), ElsewhereBlocks.UMBRA_GRASS.defaultBlockState())) {
            BlockPos pos = new BlockPos(x, Y + 1, -10);
            x += 2;
            level.setBlockAndUpdate(pos.below(), ground);
            boolean survives = sapling.canSurvive(level, pos);
            check(failures, survives == ground.is(ElsewhereBlocks.UMBRA_GRASS),
                "the Umbra sapling " + (survives ? "lives" : "can't live") + " on " + ground.getBlock());
        }
        // on Umbra Grass that turns back to End stone, it pops off
        BlockPos pos = new BlockPos(-8, Y + 1, -10);
        level.setBlockAndUpdate(pos, sapling);
        level.setBlockAndUpdate(pos.below(), Blocks.END_STONE.defaultBlockState());
        check(failures, level.getBlockState(pos).isAir(),
            "the sapling pops off when its Umbra Grass turns to End stone: " + level.getBlockState(pos));
    }

    private static void grow(List<String> failures, ServerLevel level) {
        BlockPos pos = new BlockPos(-14, Y + 1, 0);
        level.setBlockAndUpdate(pos.below(), ElsewhereBlocks.UMBRA_GRASS.defaultBlockState());
        level.setBlockAndUpdate(pos, ElsewhereBlocks.UMBRA_SAPLING.defaultBlockState());
        ItemStack meal = new ItemStack(Items.BONE_MEAL, 64);
        for (int i = 0; i < 60 && level.getBlockState(pos).is(ElsewhereBlocks.UMBRA_SAPLING); i++)
            BoneMealItem.growCrop(meal, level, pos);
        long logs = BlockPos.betweenClosedStream(pos.offset(-3, 0, -3), pos.offset(3, 20, 3))
            .filter(around -> level.getBlockState(around).is(ElsewhereBlocks.UMBRA_LOG)).count();
        long leaves = BlockPos.betweenClosedStream(pos.offset(-4, 0, -4), pos.offset(4, 20, 4))
            .filter(around -> level.getBlockState(around).is(ElsewhereBlocks.UMBRA_LEAVES)).count();
        check(failures, level.getBlockState(pos).is(ElsewhereBlocks.UMBRA_LOG) && logs >= 8 && leaves >= 20,
            "bone meal grows the sapling into a tree: " + logs + " logs, " + leaves + " leaves, "
                + (64 - meal.getCount()) + " bone meal");
        check(failures, level.getBlockState(pos.below()).is(ElsewhereBlocks.UMBRA_GRASS),
            "the Umbra Grass under the tree stays: " + level.getBlockState(pos.below()));
    }

    /**
     * In a shut stone box (light 0, where vanilla saplings need 9) random ticks alone grow the sapling into a tree.
     * A fixed seed keeps the ticks the same each run.
     */
    private static void growInTheDark(List<String> failures, ServerLevel level) {
        int light = level.getMaxLocalRawBrightness(DARK.above());
        check(failures, light < SaplingBlock.BRIGHTNESS_FOR_SAPLING_GROWTH,
            "the sapling's box is dark: light " + light);
        RandomSource random = RandomSource.create(42);
        int ticks = 0;
        for (; ticks < 500 && level.getBlockState(DARK).is(ElsewhereBlocks.UMBRA_SAPLING); ticks++)
            level.getBlockState(DARK).randomTick(level, DARK, random);
        long logs = BlockPos.betweenClosedStream(DARK, DARK.above(20))
            .filter(around -> level.getBlockState(around).is(ElsewhereBlocks.UMBRA_LOG)).count();
        check(failures, level.getBlockState(DARK).is(ElsewhereBlocks.UMBRA_LOG) && logs >= 8,
            "random ticks grow the sapling in the dark (light " + light + "): " + logs + " logs after " + ticks
                + " ticks");
    }

    private static void blockEntities(List<String> failures, ServerLevel level, ServerPlayer player) {
        BlockPos ceiling = new BlockPos(0, Y + 3, -10);
        level.setBlockAndUpdate(ceiling, ElsewhereBlocks.UMBRA_PLANKS.defaultBlockState());
        BlockPos wall = new BlockPos(2, Y + 1, -10);
        level.setBlockAndUpdate(wall, ElsewhereBlocks.UMBRA_PLANKS.defaultBlockState());
        // placed as a player places them: a hanging sign under the ceiling, wall signs on the wall's side
        place(player, ElsewhereItems.UMBRA_HANGING_SIGN, ceiling, Direction.DOWN);
        place(player, ElsewhereItems.UMBRA_SIGN, wall, Direction.SOUTH);
        place(player, ElsewhereItems.UMBRA_HANGING_SIGN, wall, Direction.EAST);
        place(player, ElsewhereItems.UMBRA_SHELF, wall, Direction.WEST);
        check(failures, level.getBlockState(ceiling.below()).is(ElsewhereBlocks.UMBRA_HANGING_SIGN)
                && level.getBlockEntity(ceiling.below()) instanceof HangingSignBlockEntity,
            "a hanging sign hangs under a block: " + level.getBlockState(ceiling.below()));
        check(failures, level.getBlockState(wall.south()).is(ElsewhereBlocks.UMBRA_WALL_SIGN)
                && level.getBlockEntity(wall.south()) instanceof SignBlockEntity,
            "a sign goes on a wall: " + level.getBlockState(wall.south()));
        check(failures, level.getBlockState(wall.east()).is(ElsewhereBlocks.UMBRA_WALL_HANGING_SIGN)
                && level.getBlockEntity(wall.east()) instanceof HangingSignBlockEntity,
            "a hanging sign goes on a wall: " + level.getBlockState(wall.east()));
        check(failures, level.getBlockState(wall.west()).is(ElsewhereBlocks.UMBRA_SHELF)
                && level.getBlockEntity(wall.west()) instanceof ShelfBlockEntity,
            "a shelf goes on a wall: " + level.getBlockState(wall.west()));
        // the wall signs drop the sign, the shelf itself
        check(failures, net.minecraft.world.level.block.Block.getDrops(level.getBlockState(wall.south()), level,
                wall.south(), level.getBlockEntity(wall.south())).stream().anyMatch(drop -> drop.is(ElsewhereItems.UMBRA_SIGN)),
            "a wall sign drops an Umbra sign");
    }

    private static void place(ServerPlayer player, net.minecraft.world.item.Item item, BlockPos against, Direction face) {
        ItemStack stack = new ItemStack(item);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        InteractionResult result = stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(against).relative(face, 0.5), face, against, false)));
        LOGGER.info("placed {} on {} of {}: {}", item, face, against, result);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    /** A sign placed on the ground opens its editor; what is typed is on the sign once it closes. */
    private static void signEditing(List<String> failures, ClientGameTestContext context, TestServerContext server) {
        closeScreen(context);
        BlockPos ground = new BlockPos(6, Y, -6);
        BlockPos ceiling = new BlockPos(9, Y + 3, -6);
        server.runOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            player.teleportTo(s.overworld(), 6.5, Y + 1.0, -2.5, Set.of(), 180, 20, true);
            place(player, ElsewhereItems.UMBRA_SIGN, ground, Direction.UP);
        });
        context.waitTicks(10);
        boolean signScreen = context.computeOnClient(mc -> mc.gui.screen() instanceof SignEditScreen);
        check(failures, signScreen, "placing an Umbra sign opens the sign editor");
        if (signScreen) {
            context.getInput().typeChars("Umbra");
            context.waitTicks(2);
            context.takeScreenshot("umbra_sign_edit");
            closeScreen(context);
        }
        String line = server.computeOnServer(s -> s.overworld().getBlockEntity(ground.above()) instanceof SignBlockEntity sign
            ? sign.getText(SignTextSlot.FRONT).getMessages(false).getFirst().getString() : "no sign");
        check(failures, line.equals("Umbra"), "the sign keeps what was typed: " + line);
        server.runOnServer(s -> {
            s.overworld().setBlockAndUpdate(ceiling, ElsewhereBlocks.UMBRA_PLANKS.defaultBlockState());
            place(s.getPlayerList().getPlayers().getFirst(), ElsewhereItems.UMBRA_HANGING_SIGN, ceiling, Direction.DOWN);
        });
        context.waitTicks(10);
        boolean hangingScreen = context.computeOnClient(mc -> mc.gui.screen() instanceof HangingSignEditScreen);
        check(failures, hangingScreen, "placing an Umbra hanging sign opens the hanging sign editor");
        if (hangingScreen) {
            context.getInput().typeChars("Elsewhere");
            context.waitTicks(2);
            context.takeScreenshot("umbra_hanging_sign_edit");
            closeScreen(context);
        }
    }

    private static void closeScreen(ClientGameTestContext context) {
        context.runOnClient(mc -> {
            if (mc.gui.screen() != null)
                mc.gui.screen().onClose();
        });
        context.waitTicks(5);
    }

    /** The grown tree up close, then the set in a row on Umbra Grass, labelled. */
    private static void screenshots(ClientGameTestContext context, TestServerContext server) {
        context.runOnClient(mc -> {
            if (!mc.gui.hud.isHidden())
                mc.gui.hud.toggle();
        });
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), -13.5, Y + 8.0,
            16.0, Set.of(), 180, 0, true));
        context.waitTicks(40);
        context.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        context.takeScreenshot("umbra_tree");
        int z = 8;
        server.runCommand("fill -20 " + Y + " " + (z - 1) + " 20 " + Y + " " + (z + 1)
            + " create_elsewhere:umbra_grass");
        for (int i = 0; i < SET.size(); i++) {
            int x = -18 + 2 * i;
            String id = SET.get(i);
            String state = switch (id) {
                case "umbra_stairs" -> "[facing=west]";
                case "umbra_button" -> "[face=floor]";
                case "umbra_door" -> "[half=lower]";
                default -> "";
            };
            if (id.equals("umbra_hanging_sign")) {
                server.runCommand("setblock " + x + " " + (Y + 2) + " " + z + " create_elsewhere:umbra_planks");
            }
            server.runCommand("setblock " + x + " " + (Y + 1) + " " + z + " create_elsewhere:" + id + state);
            if (id.equals("umbra_door"))
                server.runCommand("setblock " + x + " " + (Y + 2) + " " + z + " create_elsewhere:umbra_door[half=upper]");
            server.runCommand("summon minecraft:text_display " + (x + 0.5) + " " + (Y + 3.25) + " " + (z + 0.5)
                + " {text:\"" + id.replace('_', ' ') + "\",billboard:\"center\",transformation:{left_rotation:[0f,0f,0f,1f],"
                + "right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.5f,0.5f,0.5f]}}");
        }
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 0.5, Y + 6.0,
            z + 17.0, Set.of(), 180, 18, true));
        context.waitTicks(40);
        context.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        context.takeScreenshot("umbra_wood");
        context.runOnClient(mc -> {
            if (mc.gui.hud.isHidden())
                mc.gui.hud.toggle();
        });
    }

    private static void check(List<String> failures, boolean ok, String what) {
        if (ok)
            LOGGER.info("ok: {}", what);
        else {
            LOGGER.error("FAILED: {}", what);
            failures.add(what);
        }
    }
}
