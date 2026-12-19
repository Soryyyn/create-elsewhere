package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.fluids.spout.FillingBySpout;
import com.zurrtum.create.content.fluids.transfer.FillingRecipe;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.gloam.GloamTank;
import io.github.soryyyn.elsewhere.registry.RuinsBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.slf4j.Logger;

/**
 * The blocks of the Ruins: a Spout makes four of them with Gloam, all have a recipe but the Upwell and what grows, and
 * each drops something. An Upwell carries a player, a mob and an item up and floats them at its top, also one who
 * rides or falls into it, lets a sneaking player sink, and stops below a block in its way. Floating in it kicks nobody.
 */
public class RuinsBlocksClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();

    /** See StrictFlightMixin. */
    public static volatile boolean kicksFloating;

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            singleplayer.getServer().runOnServer(s -> {
                spout(s);
                recipes(s);
                drops(s);
                shearedHalves(s);
            });
            kicksFloating = true;
            carries(context, singleplayer.getServer());
            mounted(context, singleplayer.getServer());
        } finally {
            kicksFloating = false;
        }
        if (!failures.isEmpty())
            throw new AssertionError("Ruins blocks test failed: " + failures);
        LOGGER.info("Ruins blocks test passed");
    }

    private void spout(MinecraftServer server) {
        // Arrange
        Map<Item, ItemLike> made = Map.of(Items.END_STONE, RuinsBlocks.FALLSTONE, Items.GLASS, RuinsBlocks.VOIDGLASS,
            RuinsBlocks.FALLSTONE_BRICKS.asItem(), RuinsBlocks.FRAYING_FALLSTONE_BRICKS,
            RuinsBlocks.FALLSTONE.asItem(), RuinsBlocks.FLICKERTURF);

        made.forEach((from, to) -> {
            FluidStack gloam = new FluidStack(ElsewhereFluids.GLOAM, 1000 * GloamTank.MB);
            int needed = FillingBySpout.getRequiredAmountForItem(server.overworld(), new ItemStack(from), gloam);

            // Act
            ItemStack result = FillingBySpout.fillItem(server.overworld(), needed, new ItemStack(from), gloam);

            // Assert
            check(result.is(to.asItem()), "a Spout makes " + from + " into " + result + " with " + needed / GloamTank.MB + " mB");
        });
    }

    private void recipes(MinecraftServer server) {
        // Arrange
        Set<ItemLike> found = Set.of(RuinsBlocks.UPWELL.asItem(), RuinsBlocks.FLICKERGRASS.asItem(),
            RuinsBlocks.TALL_FLICKERGRASS.asItem(), RuinsBlocks.RISEVINE.asItem());

        // Act
        Set<Item> made = server.getRecipeManager().getRecipes().stream()
            .flatMap(recipe -> recipe.value().display().stream())
            .flatMap(display -> display.result().resolveForStacks(SlotDisplayContext.fromLevel(server.overworld())).stream())
            .map(ItemStack::getItem).collect(Collectors.toSet());
        Set<Item> filled = server.getRecipeManager().getRecipes().stream()
            .filter(recipe -> recipe.value() instanceof FillingRecipe)
            .map(recipe -> ((FillingRecipe) recipe.value()).result().create().getItem()).collect(Collectors.toSet());

        // Assert
        for (ItemLike item : RuinsBlocks.ITEMS)
            check((made.contains(item.asItem()) || filled.contains(item.asItem())) != found.contains(item.asItem()),
                item.asItem() + (found.contains(item.asItem()) ? " is only found" : " has a recipe"));
    }

    private void drops(MinecraftServer server) {
        ItemStack pick = new ItemStack(Items.NETHERITE_PICKAXE), shears = new ItemStack(Items.SHEARS);
        for (ItemLike item : RuinsBlocks.ITEMS) {
            // Arrange
            BlockState state = Block.byItem(item.asItem()).defaultBlockState();

            // Act
            boolean drops = Stream.of(pick, shears).anyMatch(tool -> !Block.getDrops(state, server.overworld(), BlockPos.ZERO,
                null, null, tool).isEmpty());

            // Assert
            boolean whole = state.is(RuinsBlocks.VOIDGLASS) || state.is(RuinsBlocks.TALL_FLICKERGRASS);
            check(drops != whole, state.getBlock() + " drops" + (whole ? " nothing like this" : "") + ": " + drops);
        }
    }

    private void shearedHalves(MinecraftServer server) {
        // Arrange
        ServerLevel level = server.overworld();
        BlockPos lower = new BlockPos(3, 200, 3);
        DoublePlantBlock.placeAt(level, RuinsBlocks.TALL_FLICKERGRASS.defaultBlockState(), lower, Block.UPDATE_KNOWN_SHAPE);

        for (BlockPos half : List.of(lower, lower.above())) {
            // Act
            List<ItemStack> drops = Block.getDrops(level.getBlockState(half), level, half, null, null, new ItemStack(Items.SHEARS));

            // Assert
            check(drops.size() == 1 && drops.getFirst().getCount() == 1,
                "shears get one Tall Flickergrass from its half at " + half.getY() + ": " + drops);
        }
    }

    /** One under open sky with a player and a pig in its current, and one under a roof 9 blocks up with a pig and an item. */
    private void carries(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        int floor = 150, top = floor + 1 + ElsewhereConfig.UPWELL_BLOCKS;
        for (String command : List.of("forceload add -8 -8 30 8", "fill -8 149 -8 30 149 8 minecraft:stone", "fill 18 160 -2 22 160 2 minecraft:stone",
            "setblock 0 150 0 create_elsewhere:upwell",
            "setblock 20 150 0 create_elsewhere:upwell", "setblock 10 150 0 create_elsewhere:upwell",
            "summon minecraft:horse 10.5 151 0.5 {Tame:1b,equipment:{saddle:{id:\"minecraft:saddle\",count:1}}}",
            "summon minecraft:pig 0.5 151 0.5", "summon minecraft:pig 20.5 151 0.5",
            "summon minecraft:item 20.5 151 0.5 {Item:{id:\"minecraft:stick\",count:1}}", "gamemode survival @a"))
            server.runCommand(command);

        // Act
        server.runOnServer(s -> player(s).teleportTo(s.overworld(), 0.5, floor + 1, 0.5, Set.of(), 0, 0, true));
        context.waitTicks(140);

        // Assert
        double high = server.computeOnServer(s -> player(s).getY());
        check(high > top - 3 && high < top + 1, "the current carries a player to its top at " + top + ": " + high);
        check(server.computeOnServer(s -> player(s).getHealth() == player(s).getMaxHealth() && player(s).isAlive()),
            "the player is unharmed and still connected");
        double pig = highest(server, 0, EntityTypes.PIG), item = highest(server, 20, EntityTypes.ITEM);
        check(pig > top - 3 && pig < top + 1, "and a pig: " + pig);
        check(item > 155 && item < 160, "and an item, up to a roof at 160: " + item);
        double roofed = highest(server, 20, EntityTypes.PIG);
        check(roofed > 155 && roofed < 160, "under a roof at 160 a pig stays below it: " + roofed);

        context.takeScreenshot("upwell_top");

        // Act
        context.getInput().holdKey(options -> options.keyShift);
        context.waitTicks(40);
        double sunk = server.computeOnServer(s -> player(s).getY());
        context.getInput().releaseKey(options -> options.keyShift);

        // Assert
        check(sunk < high - 8 && sunk > high - 16, "a sneaking player sinks slowly: from " + high + " to " + sunk);

        // Act
        server.runOnServer(s -> player(s).teleportTo(s.overworld(), 0.5, top + 45, 0.5, Set.of(), 0, 0, true));
        context.waitTicks(70);

        // Assert
        double caught = server.computeOnServer(s -> player(s).getY());
        check(caught > floor + 5 && caught < top + 1 && server.computeOnServer(s -> player(s).getHealth() == player(s).getMaxHealth()),
            "a fall of 45 blocks into the current does no harm: " + caught);
    }

    /** Longer than a server lets a vehicle float. */
    private void mounted(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runCommand("tp @e[type=minecraft:horse] 10.5 151 0.5");

        // Act
        server.runCommand("ride @p mount @e[type=minecraft:horse,limit=1]");
        context.waitTicks(130);

        // Assert
        check(server.computeOnServer(s -> !s.getPlayerList().getPlayers().isEmpty()
            && player(s).getControlledVehicle() != null && player(s).getY() > 190), "the current carries a horse and its rider up");
    }

    private static double highest(TestServerContext server, int x, EntityType<?> type) {
        return server.computeOnServer(s -> s.overworld().getEntities(type, new AABB(x - 4, 100, -4, x + 5, 260, 5),
            entity -> true).stream().mapToDouble(Entity::getY).max().orElse(0));
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private void check(boolean ok, String what) {
        if (!ok)
            failures.add(what);
        LOGGER.info("{} {}", ok ? "ok:" : "FAILED:", what);
    }
}
