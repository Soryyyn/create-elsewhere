package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.content.fluids.spout.SpoutBlockEntity;
import com.zurrtum.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.kinetics.crafter.MechanicalCraftingRecipe;
import com.zurrtum.create.content.kinetics.deployer.DeployerBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.logistics.depot.DepotBlockEntity;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlockEntity;
import com.zurrtum.create.content.processing.sequenced.SequencedAssemblyItem;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereCreativeTab;
import io.github.soryyyn.elsewhere.registry.MachineParts;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Create's machines make each machine part: Bellows and Matter Cells go along a belt from machine to machine and are half
 * finished in between, the others take one machine. Every machine that shows a part needs it, and what the part took the
 * place of is no longer in its recipe.
 */
public class MachinePartsClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos BASE = new BlockPos(40, 160, 40);
    private static final int RPM = 128, BUCKET = 81000;

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            server.runCommand("gamemode creative @a");
            server.runOnServer(s -> {
                ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
                s.overworld().setBlockAndUpdate(BASE.below(), Blocks.BARRIER.defaultBlockState());
                player.teleportTo(s.overworld(), BASE.getX() + 0.5, BASE.getY(), BASE.getZ() + 0.5, Set.of(), 0, 0, true);
            });
            context.waitTicks(20);
            bellows(context, server);
            matterCell(context, server);
            byOneMachine(context, server);
            recipes(server);
            tabAndTags(server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Machine parts test failed: " + failures);
    }

    private void bellows(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos belt = BASE.south(4);
        server.runOnServer(s -> bellowsLine(s.overworld(), belt, 1));
        context.waitTicks(20);

        // Act
        server.runOnServer(s -> drop(s.overworld(), belt, new ItemStack(Items.LEATHER)));
        Set<ItemStack> seen = watch(context, server, belt, 7, 600);

        // Assert
        halfFinished(seen, MachineParts.INCOMPLETE_BELLOWS, 6);
        ItemStack made = out(server, belt.east(8));
        check(made.is(MachineParts.BELLOWS) && made.getCount() == 1, "a belt past two rounds of Deployer, Deployer and Press makes Bellows: " + made);
        List<ItemStack> left = server.computeOnServer(s -> IntStream.of(1, 2, 4, 5).mapToObj(i -> hand(s.overworld(), belt.east(i).above(2)).copy()).toList());
        check(left.stream().allMatch(ItemStack::isEmpty), "they take 2 iron nuggets and 2 leather more: left " + left);
    }

    private void matterCell(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos belt = BASE.south(10);
        server.runOnServer(s -> matterCellLine(s.overworld(), belt, 1));
        context.waitTicks(20);

        // Act
        server.runOnServer(s -> drop(s.overworld(), belt, new ItemStack(MachineParts.DRIFTSILVER_SHEET)));
        Set<ItemStack> seen = watch(context, server, belt, 5, 400);

        // Assert
        halfFinished(seen, MachineParts.INCOMPLETE_MATTER_CELL, 3);
        ItemStack made = out(server, belt.east(6));
        check(made.is(MachineParts.MATTER_CELL) && made.getCount() == 1, "a belt past Deployer, Spout and Press makes a Matter Cell: " + made);
        long poured = BUCKET - server.computeOnServer(s -> ((SpoutBlockEntity) s.overworld().getBlockEntity(belt.east(3).above(2)))
            .tank.getPrimaryHandler().getFluid().getAmount());
        check(poured == BUCKET / 4, "it takes 250 mB of Unstable Matter: " + poured);
    }

    private void byOneMachine(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        record Step(String machine, Item of, Item held, Item part, int count) {
        }
        List<Step> steps = List.of(
            new Step("Deployer", AllItems.IRON_SHEET, Items.LEATHER, MachineParts.SEALED_PISTON, 1),
            new Step("Deployer", Items.COMPASS, DepthsItems.PELAGITE_DUST, MachineParts.VACUUM_GAUGE, 1),
            new Step("Deployer", DepthsItems.HADALITE_SHARD, AllItems.SAND_PAPER, MachineParts.POLISHED_HADALITE, 1),
            new Step("Mechanical Press", DepthsItems.DRIFTSILVER_INGOT, null, MachineParts.DRIFTSILVER_SHEET, 1),
            new Step("Mechanical Saw", AllItems.COPPER_SHEET, null, MachineParts.COPPER_COIL, 1),
            new Step("Mechanical Saw", Items.IRON_TRAPDOOR, null, MachineParts.IRON_SHUTTER, 2));
        BlockPos first = BASE.south(16), basin = first.east(steps.size() * 3).above();
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (int i = 0; i < steps.size(); i++) {
                BlockPos at = first.east(i * 3);
                Step step = steps.get(i);
                if (step.machine.equals("Mechanical Saw")) {
                    level.setBlockAndUpdate(at, AllBlocks.MECHANICAL_SAW.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP)
                        .setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, false));
                    motor(level, at.north());
                    // a saw pushes what it has cut to one of its sides, which one goes by the way it turns
                    for (Direction side : List.of(Direction.EAST, Direction.WEST))
                        level.setBlockAndUpdate(at.relative(side), AllBlocks.DEPOT.defaultBlockState());
                    continue;
                }
                level.setBlockAndUpdate(at, AllBlocks.DEPOT.defaultBlockState());
                if (step.held == null)
                    press(level, at);
                else
                    deployer(level, at, new ItemStack(step.held));
            }
            level.setBlockAndUpdate(basin.below(), AllBlocks.BLAZE_BURNER.defaultBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.KINDLED));
            ((BlazeBurnerBlockEntity) level.getBlockEntity(basin.below())).isCreative = true;
            level.setBlockAndUpdate(basin, AllBlocks.BASIN.defaultBlockState());
            press(level, basin);
        });
        context.waitTicks(20);

        // Act
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (int i = 0; i < steps.size(); i++)
                if (steps.get(i).machine.equals("Mechanical Saw"))
                    drop(level, first.east(i * 3), new ItemStack(steps.get(i).of));
                else
                    ((DepotBlockEntity) level.getBlockEntity(first.east(i * 3))).setHeldItem(new TransportedItemStack(new ItemStack(steps.get(i).of)));
            BasinBlockEntity full = (BasinBlockEntity) level.getBlockEntity(basin);
            full.itemCapability.setItem(0, new ItemStack(MachineParts.DRIFTSILVER_SHEET, 2));
            full.notifyChangeOfContents();
        });
        context.waitTicks(300);

        // Assert
        for (int i = 0; i < steps.size(); i++) {
            Step step = steps.get(i);
            BlockPos at = first.east(i * 3);
            ItemStack made = step.machine.equals("Mechanical Saw")
                ? Stream.of(at.east(), at.west()).map(side -> out(server, side)).filter(stack -> !stack.isEmpty()).findFirst().orElse(ItemStack.EMPTY)
                : out(server, at);
            check(made.is(step.part) && made.getCount() == step.count, "a " + step.machine + (step.held == null ? "" : " with " + step.held)
                + " makes " + step.count + " " + step.part + " of " + step.of + ": " + made);
        }
        List<ItemStack> pressed = server.computeOnServer(s -> {
            BasinBlockEntity full = (BasinBlockEntity) s.overworld().getBlockEntity(basin);
            return IntStream.range(0, full.itemCapability.getContainerSize()).mapToObj(full.itemCapability::getItem).filter(stack -> !stack.isEmpty())
                .map(ItemStack::copy).toList();
        });
        check(pressed.size() == 1 && pressed.getFirst().is(MachineParts.DRIFTSILVER_RING) && pressed.getFirst().getCount() == 1,
            "a Press over a heated Basin makes a Driftsilver Ring of 2 sheets: " + pressed);
    }

    private void recipes(TestServerContext server) {
        // Arrange
        record Machine(String recipe, Map<Item, Integer> parts, List<Item> gone) {
        }
        List<Machine> machines = List.of(
            new Machine("void_lung", Map.of(MachineParts.BELLOWS, 1), List.of(AllItems.FLUID_TANK)),
            new Machine("canister_pump", Map.of(MachineParts.BELLOWS, 1), List.of(Items.LEATHER)),
            new Machine("atmospheric_engine", Map.of(MachineParts.SEALED_PISTON, 1), List.of(AllItems.ANDESITE_ALLOY)),
            new Machine("condenser", Map.of(MachineParts.COPPER_COIL, 1), List.of(AllItems.FLUID_PIPE)),
            new Machine("vacuum_regulator", Map.of(MachineParts.VACUUM_GAUGE, 1), List.of(Items.COMPASS)),
            new Machine("vacuum_canister", Map.of(MachineParts.VACUUM_GAUGE, 1), List.of()),
            new Machine("intake", Map.of(MachineParts.IRON_SHUTTER, 2), List.of(Items.IRON_TRAPDOOR)),
            new Machine("voidport", Map.of(MachineParts.IRON_SHUTTER, 2, MachineParts.MATTER_CELL, 1), List.of(DepthsItems.HADALITE_SHARD)),
            new Machine("void_dome", Map.of(MachineParts.DRIFTSILVER_RING, 2), List.of(DepthsItems.DRIFTSILVER_INGOT)),
            new Machine("destabilizer", Map.of(MachineParts.POLISHED_HADALITE, 1), List.of(DepthsItems.HADALITE_SHARD)),
            new Machine("mechanical_crafting/foot_valve", Map.of(MachineParts.DRIFTSILVER_SHEET, 8, MachineParts.MATTER_CELL, 4),
                List.of(DepthsItems.DRIFTSILVER_INGOT, DepthsItems.HADALITE_SHARD)),
            new Machine("mechanical_crafting/cloning_chamber", Map.of(MachineParts.MATTER_CELL, 2), List.of(AllItems.PRECISION_MECHANISM)));

        for (Machine machine : machines) {
            // Act
            List<Ingredient> slots = server.computeOnServer(s -> s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,
                Identifier.parse("create_elsewhere:" + machine.recipe))).map(recipe -> slots(recipe.value())).orElse(List.of()));

            // Assert
            machine.parts.forEach((part, count) -> check(count(slots, part) == count, machine.recipe + " needs " + count + " " + part + ": " + count(slots, part)));
            for (Item item : machine.gone)
                check(!slots.isEmpty() && count(slots, item) == 0, machine.recipe + " no longer needs " + item);
        }
    }

    private void tabAndTags(TestServerContext server) {
        // Act
        List<Item> shown = ElsewhereCreativeTab.shown().stream().map(ItemStack::getItem).toList();
        List<Item> plates = List.of(AllItems.IRON_SHEET, MachineParts.DRIFTSILVER_SHEET);

        // Assert
        List<Item> parts = Stream.of(MachineParts.OF_VACUUM, MachineParts.OF_THE_VOID, List.of(MachineParts.MATTER_CELL)).flatMap(List::stream).toList();
        check(parts.size() == 9 && shown.containsAll(parts), "the creative tab shows all 9 parts");
        check(!shown.contains(MachineParts.INCOMPLETE_BELLOWS) && !shown.contains(MachineParts.INCOMPLETE_MATTER_CELL), "and no half-finished ones");
        server.runOnServer(s -> {
            for (Item plate : plates)
                check(new ItemStack(plate).is(tag("c:plates")), plate + " is in c:plates");
            check(new ItemStack(MachineParts.DRIFTSILVER_SHEET).is(tag("c:plates/driftsilver")), "Driftsilver Sheet is in c:plates/driftsilver");
        });
    }

    /** A belt to the east past two rounds of iron nugget, leather and Press, and a Depot at its end. Each Deployer holds what {@code many} Bellows need. */
    static void bellowsLine(ServerLevel level, BlockPos belt, int many) {
        VacuumCanisterClientGameTest.belt(level, belt, belt.east(7), RPM / 2);
        level.setBlockAndUpdate(belt.east(8), AllBlocks.DEPOT.defaultBlockState());
        for (int round : new int[] {0, 3}) {
            deployer(level, belt.east(round + 1), new ItemStack(Items.IRON_NUGGET, many));
            deployer(level, belt.east(round + 2), new ItemStack(Items.LEATHER, many));
            press(level, belt.east(round + 3));
        }
    }

    /** A belt to the east past Polished Hadalite, a Spout with a bucket of Unstable Matter and a Press, and a Depot at its end. */
    static void matterCellLine(ServerLevel level, BlockPos belt, int many) {
        VacuumCanisterClientGameTest.belt(level, belt, belt.east(5), RPM / 2);
        level.setBlockAndUpdate(belt.east(6), AllBlocks.DEPOT.defaultBlockState());
        deployer(level, belt.east(1), new ItemStack(MachineParts.POLISHED_HADALITE, many));
        level.setBlockAndUpdate(belt.east(3).above(2), AllBlocks.SPOUT.defaultBlockState());
        ((SpoutBlockEntity) level.getBlockEntity(belt.east(3).above(2))).tank.getPrimaryHandler()
            .setFluid(new FluidStack(ElsewhereFluids.UNSTABLE_MATTER, BUCKET));
        press(level, belt.east(4));
    }

    private static void deployer(ServerLevel level, BlockPos under, ItemStack held) {
        BlockPos at = under.above(2);
        level.setBlockAndUpdate(at, AllBlocks.DEPLOYER.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN)
            .setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, false));
        motor(level, at.north());
        DeployerBlockEntity deployer = (DeployerBlockEntity) level.getBlockEntity(at);
        deployer.initHandler();
        deployer.getPlayer().cast().setItemInHand(InteractionHand.MAIN_HAND, held);
    }

    private static void press(ServerLevel level, BlockPos under) {
        level.setBlockAndUpdate(under.above(2), AllBlocks.MECHANICAL_PRESS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        motor(level, under.above(2).north());
    }

    private static void motor(ServerLevel level, BlockPos at) {
        level.setBlockAndUpdate(at, AllBlocks.CREATIVE_MOTOR.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH));
        ((CreativeMotorBlockEntity) level.getBlockEntity(at)).generatedSpeed.setValue(RPM);
    }

    private static ItemStack hand(ServerLevel level, BlockPos deployer) {
        return ((DeployerBlockEntity) level.getBlockEntity(deployer)).getPlayer().cast().getMainHandItem();
    }

    static void drop(ServerLevel level, BlockPos onto, ItemStack stack) {
        Vec3 over = Vec3.atCenterOf(onto).add(0, 0.6, 0);
        level.addFreshEntity(new ItemEntity(level, over.x, over.y, over.z, stack, 0, 0, 0));
    }

    /** Every different stack on the belt until it is empty again, for as many ticks at most. */
    private static Set<ItemStack> watch(ClientGameTestContext context, TestServerContext server, BlockPos belt, int length, int ticks) {
        Map<Integer, ItemStack> seen = new LinkedHashMap<>();
        for (int tick = 0; tick < ticks; tick++) {
            context.waitTick();
            List<ItemStack> now = server.computeOnServer(s -> ((BeltBlockEntity) s.overworld().getBlockEntity(belt)).getControllerBE().getInventory()
                .getTransportedItems().stream().map(item -> item.stack.copy()).toList());
            now.forEach(stack -> seen.putIfAbsent(ItemStack.hashItemAndComponents(stack), stack));
            if (now.isEmpty() && seen.size() > 1 && !out(server, belt.east(length + 1)).isEmpty())
                break;
        }
        return new LinkedHashSet<>(seen.values());
    }

    private void halfFinished(Set<ItemStack> seen, SequencedAssemblyItem item, int steps) {
        List<Integer> bars = seen.stream().filter(stack -> stack.is(item)).map(item::getBarWidth).toList();
        List<Integer> wanted = IntStream.range(1, steps).mapToObj(step -> Math.round(step * 13F / steps)).toList();
        check(bars.equals(wanted), item + " rides the belt with a bar that grows a step at a machine: " + bars + ", wanted " + wanted);
    }

    private static ItemStack out(TestServerContext server, BlockPos depot) {
        return server.computeOnServer(s -> ((DepotBlockEntity) s.overworld().getBlockEntity(depot)).depotBehaviour.getHeldItemStack().copy());
    }

    private static int count(List<Ingredient> slots, Item item) {
        return (int) slots.stream().filter(slot -> slot.test(new ItemStack(item))).count();
    }

    /** What goes into each filled slot of the grid. Create's Mechanical Crafter recipes leave the placement info empty. */
    private static List<Ingredient> slots(Recipe<?> recipe) {
        if (recipe instanceof MechanicalCraftingRecipe crafted)
            return crafted.raw().ingredients().stream().flatMap(Optional::stream).toList();
        PlacementInfo grid = recipe.placementInfo();
        return grid.slotsToIngredientIndex().intStream().filter(i -> i >= 0).mapToObj(grid.ingredients()::get).toList();
    }

    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, Identifier.parse(name));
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
