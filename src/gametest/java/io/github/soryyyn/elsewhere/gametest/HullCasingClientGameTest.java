package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.kinetics.crafter.MechanicalCraftingRecipe;
import com.zurrtum.create.content.kinetics.deployer.DeployerBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.logistics.depot.DepotBlockEntity;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import io.github.soryyyn.elsewhere.registry.MachineParts;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * An Iron Sheet used on deepslate, End Stone or Driftstone turns the block into a Hull Casing and is used up, by hand and by
 * a Deployer over a Depot; other stone stays as it is. The crafting recipe is gone, and one Hull Casing is part of each
 * pressure machine that is built round it. What makes, moves and keeps the first vacuum takes nothing from the End.
 */
public class HullCasingClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos BASE = new BlockPos(40, 160, 40);
    private static final List<Block> STONES = List.of(Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE, Blocks.END_STONE, DepthsBlocks.DRIFTSTONE);
    private static final List<String> MADE_OF_IT = List.of("condenser", "crystallization_chamber", "void_lung", "vacuum_pump", "vacuum_tank",
        "atmospheric_engine", "destabilizer", "mechanical_crafting/foot_valve", "void_dome");
    private static final List<String> BEFORE_THE_END = List.of("condenser", "vacuum_line", "vacuum_pump", "vacuum_tank", "vacuum_regulator", "vacuum_gauge",
        "vacuum_canister", "canister_pump", "canister_rack", "intake");
    private static final Set<Item> MADE_AT_HOME = Set.of(DepthsBlocks.HULL_CASING.asItem(), PressureBlocks.VACUUM_LINE.asItem(),
        MachineParts.AIRTIGHT_SEAL, MachineParts.ONE_WAY_VALVE, MachineParts.LEATHER_PRESSURE_INDICATOR);

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            server.runCommand("gamemode survival @a");
            server.runOnServer(s -> {
                s.overworld().setBlockAndUpdate(BASE.below(), Blocks.BARRIER.defaultBlockState());
                player(s).teleportTo(s.overworld(), BASE.getX() + 0.5, BASE.getY(), BASE.getZ() + 0.5, Set.of(), 0, 0, true);
            });
            context.waitTicks(20);
            byHand(server);
            byDeployer(context, server);
            recipes(server);
            beforeTheEnd(server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Hull Casing test failed: " + failures);
    }

    private void byHand(TestServerContext server) {
        for (Block stone : Stream.concat(STONES.stream(), Stream.of(Blocks.COBBLESTONE)).toList()) {
            // Arrange
            BlockPos at = BASE.south(2);
            boolean works = STONES.contains(stone);

            // Act
            int left = server.computeOnServer(s -> {
                s.overworld().setBlockAndUpdate(at, stone.defaultBlockState());
                ItemStack sheets = new ItemStack(AllItems.IRON_SHEET, 2);
                player(s).setItemInHand(InteractionHand.MAIN_HAND, sheets);
                player(s).gameMode.useItemOn(player(s), s.overworld(), sheets, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false));
                return player(s).getMainHandItem().getCount();
            });

            // Assert
            Block now = server.computeOnServer(s -> s.overworld().getBlockState(at).getBlock());
            check(now == (works ? DepthsBlocks.HULL_CASING : stone), "an Iron Sheet used on " + stone + " leaves " + now);
            check(left == (works ? 1 : 2), "of 2 Iron Sheets " + left + " are left");
        }
    }

    private void byDeployer(ClientGameTestContext context, TestServerContext server) {
        for (Block stone : STONES) {
            // Arrange
            BlockPos depot = BASE.south(6), deployer = depot.above(2);
            server.runOnServer(s -> {
                s.overworld().setBlockAndUpdate(depot, AllBlocks.DEPOT.defaultBlockState());
                s.overworld().setBlockAndUpdate(deployer, AllBlocks.DEPLOYER.defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.DOWN).setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
                s.overworld().setBlockAndUpdate(deployer.west(), AllBlocks.CREATIVE_MOTOR.defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.EAST));
                ((CreativeMotorBlockEntity) s.overworld().getBlockEntity(deployer.west())).generatedSpeed.setValue(128);
            });
            context.waitTicks(10);

            // Act
            server.runOnServer(s -> {
                deployer(s, deployer).getPlayer().cast().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AllItems.IRON_SHEET, 2));
                depot(s, depot).setHeldItem(new TransportedItemStack(new ItemStack(stone)));
            });
            context.waitTicks(100);

            // Assert
            ItemStack made = server.computeOnServer(s -> depot(s, depot).depotBehaviour.getHeldItemStack().copy());
            int left = server.computeOnServer(s -> deployer(s, deployer).getPlayer().cast().getMainHandItem().getCount());
            check(made.is(DepthsBlocks.HULL_CASING.asItem()) && made.getCount() == 1, "a Deployer over a Depot makes one of " + stone + ": " + made);
            check(left == 1, "and uses up one Iron Sheet of 2: " + left + " left");
            server.runOnServer(s -> List.of(deployer.west(), deployer, depot).forEach(pos -> s.overworld().removeBlock(pos, false)));
        }
    }

    private void recipes(TestServerContext server) {
        for (String name : MADE_OF_IT) {
            // Act
            long casings = server.computeOnServer(s -> s.getRecipeManager().byKey(key(name)).map(recipe -> slots(recipe.value()).stream()
                .filter(slot -> slot.test(new ItemStack(DepthsBlocks.HULL_CASING))).count()).orElse(-1L));

            // Assert
            check(casings == 1, "one Hull Casing is part of " + name + ": " + casings);
        }
        check(server.computeOnServer(s -> s.getRecipeManager().getRecipes().stream()
            .noneMatch(recipe -> recipe.id().identifier().getPath().equals("hull_casing"))), "it is not crafted on a table");
    }

    private void beforeTheEnd(TestServerContext server) {
        for (String name : BEFORE_THE_END) {
            // Act
            List<Item> ours = server.computeOnServer(s -> slots(s.getRecipeManager().byKey(key(name)).orElseThrow().value()).stream()
                .flatMap(Ingredient::items).map(Holder::value)
                .filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("create_elsewhere")).distinct().toList());

            // Assert
            check(!ours.isEmpty() && MADE_AT_HOME.containsAll(ours), name + " can be made before the End: of ours it takes " + ours);
        }
    }

    /** What goes into each filled slot of the grid. Create's Mechanical Crafter recipes leave the placement info empty. */
    private static List<Ingredient> slots(Recipe<?> recipe) {
        if (recipe instanceof MechanicalCraftingRecipe crafted)
            return crafted.raw().ingredients().stream().flatMap(Optional::stream).toList();
        PlacementInfo grid = recipe.placementInfo();
        return grid.slotsToIngredientIndex().intStream().filter(i -> i >= 0).mapToObj(grid.ingredients()::get).toList();
    }

    private static ResourceKey<Recipe<?>> key(String name) {
        return ResourceKey.create(Registries.RECIPE, Identifier.parse("create_elsewhere:" + name));
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static DepotBlockEntity depot(MinecraftServer s, BlockPos pos) {
        return (DepotBlockEntity) s.overworld().getBlockEntity(pos);
    }

    private static DeployerBlockEntity deployer(MinecraftServer s, BlockPos pos) {
        return (DeployerBlockEntity) s.overworld().getBlockEntity(pos);
    }

    private void check(boolean ok, String what) {
        if (ok)
            LOGGER.info("ok: {}", what);
        else {
            LOGGER.error("FAILED: {}", what);
            failures.add(what);
        }
    }
}
