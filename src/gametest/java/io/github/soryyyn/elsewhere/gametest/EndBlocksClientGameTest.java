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
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;

/**
 * The End's blocks: bone meal spreads Umbra Grass onto End stone next to it (used on the End stone or on the grass),
 * not onto End stone with no grass near; covered by a full block it turns back to End stone on a random tick, under
 * glass it stays; without silk touch it drops End stone; Carved Vestige gives light; the stonecutter makes every
 * Vestige variant from the Vestige Block (the brick ones also from the bricks), smelting cracks the bricks, and
 * nothing crafts the Vestige Block. Screenshot: end_blocks, every block in a row.
 */
public class EndBlocksClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;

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
                "fill -14 " + (Y - 1) + " -6 40 " + (Y + 6) + " 10 minecraft:air",
                "fill -14 " + (Y - 1) + " -6 40 " + Y + " 10 minecraft:end_stone"))
                server.runCommand(command);
            context.waitTicks(5);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                bonemeal(failures, level);
                cover(failures, level);
                drops(failures, level);
                recipes(failures, s.getRecipeManager().getRecipes());
            });
            // Carved Vestige lights the air next to it
            server.runCommand("setblock 30 " + (Y + 1) + " 0 create_elsewhere:carved_vestige");
            context.waitTicks(10);
            int light = server.computeOnServer(s -> s.overworld().getBrightness(LightLayer.BLOCK,
                new BlockPos(31, Y + 1, 0)));
            check(failures, ElsewhereBlocks.CARVED_VESTIGE.defaultBlockState().getLightEmission() == 12 && light == 11,
                "Carved Vestige gives light 12, 11 next to it: " + light);
            screenshot(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("End blocks test failed: " + failures);
        LOGGER.info("End blocks test passed");
    }

    private static void bonemeal(List<String> failures, ServerLevel level) {
        // on End stone next to the grass
        BlockPos grass = new BlockPos(0, Y, 0);
        level.setBlockAndUpdate(grass, ElsewhereBlocks.UMBRA_GRASS.defaultBlockState());
        BlockPos next = grass.east();
        ItemStack meal = new ItemStack(Items.BONE_MEAL, 4);
        boolean used = BoneMealItem.growCrop(meal, level, next);
        check(failures, used && level.getBlockState(next).is(ElsewhereBlocks.UMBRA_GRASS) && meal.getCount() == 3,
            "bone meal on End stone next to Umbra Grass turns it: " + level.getBlockState(next) + ", " + meal.getCount()
                + " bone meal left");
        // on End stone with no grass near
        BlockPos far = new BlockPos(-10, Y, 0);
        check(failures, !BoneMealItem.growCrop(meal, level, far) && level.getBlockState(far).is(Blocks.END_STONE)
            && meal.getCount() == 3, "bone meal on End stone away from grass does nothing");
        // on the grass itself: one End stone around it turns
        BlockPos alone = new BlockPos(10, Y, 0);
        level.setBlockAndUpdate(alone, ElsewhereBlocks.UMBRA_GRASS.defaultBlockState());
        long before = grassAround(level, alone);
        used = BoneMealItem.growCrop(meal, level, alone);
        long after = grassAround(level, alone);
        check(failures, used && before == 1 && after == 2 && meal.getCount() == 2,
            "bone meal on Umbra Grass spreads it to one End stone next to it: " + before + " -> " + after);
        // End stone under a block that keeps the light out stays End stone
        BlockPos covered = alone.west();
        level.setBlockAndUpdate(covered.above(), Blocks.STONE.defaultBlockState());
        if (!level.getBlockState(covered).is(Blocks.END_STONE))
            level.setBlockAndUpdate(covered, Blocks.END_STONE.defaultBlockState());
        check(failures, !BoneMealItem.growCrop(meal, level, covered) && level.getBlockState(covered).is(Blocks.END_STONE),
            "covered End stone next to the grass doesn't take bone meal");
    }

    private static long grassAround(ServerLevel level, BlockPos pos) {
        return BlockPos.betweenClosedStream(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))
            .filter(around -> level.getBlockState(around).is(ElsewhereBlocks.UMBRA_GRASS)).count();
    }

    private static void cover(List<String> failures, ServerLevel level) {
        BlockPos covered = new BlockPos(20, Y, 0);
        BlockPos glazed = new BlockPos(22, Y, 0);
        level.setBlockAndUpdate(covered, ElsewhereBlocks.UMBRA_GRASS.defaultBlockState());
        level.setBlockAndUpdate(covered.above(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(glazed, ElsewhereBlocks.UMBRA_GRASS.defaultBlockState());
        level.setBlockAndUpdate(glazed.above(), Blocks.GLASS.defaultBlockState());
        for (BlockPos pos : List.of(covered, glazed))
            level.getBlockState(pos).randomTick(level, pos, level.getRandom());
        check(failures, level.getBlockState(covered).is(Blocks.END_STONE),
            "Umbra Grass under stone turns to End stone: " + level.getBlockState(covered));
        check(failures, level.getBlockState(glazed).is(ElsewhereBlocks.UMBRA_GRASS),
            "Umbra Grass under glass stays: " + level.getBlockState(glazed));
    }

    private static void drops(List<String> failures, ServerLevel level) {
        BlockPos pos = new BlockPos(0, Y + 3, 0);
        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        ItemStack silk = new ItemStack(Items.DIAMOND_PICKAXE);
        silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH),
            1);
        BlockState grass = ElsewhereBlocks.UMBRA_GRASS.defaultBlockState();
        check(failures, dropsOnly(Block.getDrops(grass, level, pos, null, null, pickaxe), Items.END_STONE),
            "Umbra Grass mined with a pickaxe drops End stone");
        check(failures, dropsOnly(Block.getDrops(grass, level, pos, null, null, silk), ElsewhereItems.UMBRA_GRASS),
            "Umbra Grass mined with silk touch drops itself");
        for (Block block : List.of(ElsewhereBlocks.GLOAM_STAINED_END_STONE, ElsewhereBlocks.VESTIGE_BLOCK,
            ElsewhereBlocks.VESTIGE_PILLAR, ElsewhereBlocks.CRACKED_VESTIGE_BRICKS, ElsewhereBlocks.CARVED_VESTIGE,
            ElsewhereBlocks.VESTIGE_BRICK_WALL))
            check(failures, dropsOnly(Block.getDrops(block.defaultBlockState(), level, pos, null, null, pickaxe),
                block.asItem()), BuiltInRegistries.BLOCK.getKey(block) + " drops itself");
    }

    private static boolean dropsOnly(List<ItemStack> drops, Item item) {
        return drops.size() == 1 && drops.getFirst().is(item) && drops.getFirst().getCount() == 1;
    }

    private static void recipes(List<String> failures, java.util.Collection<RecipeHolder<?>> all) {
        List<Item> fromBlock = List.of(ElsewhereItems.VESTIGE_PILLAR, ElsewhereItems.VESTIGE_STAIRS,
            ElsewhereItems.VESTIGE_SLAB, ElsewhereItems.VESTIGE_BRICKS, ElsewhereItems.VESTIGE_BRICK_STAIRS,
            ElsewhereItems.VESTIGE_BRICK_SLAB, ElsewhereItems.VESTIGE_BRICK_WALL, ElsewhereItems.CARVED_VESTIGE);
        for (Item result : fromBlock)
            check(failures, makes(all, RecipeType.STONECUTTING, ElsewhereItems.VESTIGE_BLOCK, result),
                "the stonecutter makes " + result + " from a Vestige Block");
        for (Item result : List.of(ElsewhereItems.VESTIGE_BRICK_STAIRS, ElsewhereItems.VESTIGE_BRICK_SLAB,
            ElsewhereItems.VESTIGE_BRICK_WALL, ElsewhereItems.CARVED_VESTIGE))
            check(failures, makes(all, RecipeType.STONECUTTING, ElsewhereItems.VESTIGE_BRICKS, result),
                "the stonecutter makes " + result + " from Vestige Bricks");
        check(failures, makes(all, RecipeType.SMELTING, ElsewhereItems.VESTIGE_BRICKS,
            ElsewhereItems.CRACKED_VESTIGE_BRICKS), "smelting Vestige Bricks cracks them");
        check(failures, all.stream().noneMatch(holder -> holder.id().identifier().getPath().startsWith("vestige_block")),
            "no recipe makes the Vestige Block");
    }

    private static boolean makes(java.util.Collection<RecipeHolder<?>> all, RecipeType<?> type, Item from, Item result) {
        ItemStack input = new ItemStack(from);
        return all.stream().anyMatch(holder -> holder.value() instanceof SingleItemRecipe recipe
            && recipe.getType() == type && recipe.input().test(input)
            && recipe.assemble(new SingleRecipeInput(input)).is(result));
    }

    /** Every block on End stone in a row, labelled, in daylight. */
    private static void screenshot(ClientGameTestContext context, TestServerContext server) {
        List<String> ids = List.of("umbra_grass", "gloam_stained_end_stone", "vestige_block", "vestige_pillar",
            "vestige_stairs", "vestige_slab", "vestige_bricks", "vestige_brick_stairs", "vestige_brick_slab",
            "vestige_brick_wall", "cracked_vestige_bricks", "carved_vestige");
        server.runCommand("fill -14 " + (Y + 1) + " -6 40 " + (Y + 6) + " 10 minecraft:air");
        server.runCommand("fill -14 " + Y + " -6 40 " + Y + " 10 minecraft:end_stone");
        for (int i = 0; i < ids.size(); i++) {
            int x = -11 + 2 * i;
            server.runCommand("setblock " + x + " " + (Y + 1) + " 0 create_elsewhere:" + ids.get(i)
                + (ids.get(i).endsWith("_stairs") ? "[facing=west]" : ""));
            server.runCommand("summon minecraft:text_display " + (x + 0.5) + " " + (Y + 2.25) + " 0.5 {text:\""
                + ids.get(i).replace('_', ' ') + "\",billboard:\"center\",transformation:{left_rotation:[0f,0f,0f,1f],"
                + "right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.5f,0.5f,0.5f]}}");
        }
        server.runOnServer(s -> {
            var player = s.getPlayerList().getPlayers().getFirst();
            player.getInventory().clearContent();
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.teleportTo(s.overworld(), 0.5, Y + 4.0, 9.5, Set.of(), 180, 20, true);
        });
        context.runOnClient(mc -> {
            if (!mc.gui.hud.isHidden())
                mc.gui.hud.toggle();
        });
        context.waitTicks(40);
        context.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        context.takeScreenshot("end_blocks");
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
