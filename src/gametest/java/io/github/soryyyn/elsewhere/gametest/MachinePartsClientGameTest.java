package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllFluids;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.content.fluids.spout.SpoutBlockEntity;
import com.zurrtum.create.content.fluids.tank.FluidTankBlockEntity;
import com.zurrtum.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.kinetics.crafter.MechanicalCraftingRecipe;
import com.zurrtum.create.content.kinetics.crusher.CrushingRecipe;
import com.zurrtum.create.content.kinetics.deployer.DeployerBlockEntity;
import com.zurrtum.create.content.kinetics.mixer.MixingRecipe;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.logistics.depot.DepotBlockEntity;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.content.processing.sequenced.SequencedAssemblyItem;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereCreativeTab;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.MachineParts;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.unstablematter.UnstableMatterTank;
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
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.locale.Language;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Create's machines make each machine part: One-Way Valves, Leather Pressure Indicators and Matter Cells go along a
 * belt from machine to machine and are half finished in between. A Mixer makes Liquid Rubber and a Press Airtight Seals of
 * that; the sheet takes one machine. Every machine that is said to need a part needs it, and what the part took the place of
 * is no longer in its recipe. End stone goes the same way: Crushing Wheels make it dust, and a Mixer sets Unstable Matter with
 * that into Stabilized Matter.
 */
public class MachinePartsClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos BASE = new BlockPos(40, 160, 40);
    private static final int RPM = 128, BUCKET = 81000;
    private static final List<Item> PARTS = List.of(MachineParts.AIRTIGHT_SEAL, MachineParts.ONE_WAY_VALVE, MachineParts.LEATHER_PRESSURE_INDICATOR,
        MachineParts.DRIFTSILVER_SHEET, MachineParts.MATTER_CELL);
    private static final List<Item> HALF_FINISHED = List.of(MachineParts.INCOMPLETE_ONE_WAY_VALVE, MachineParts.INCOMPLETE_LEATHER_PRESSURE_INDICATOR,
        MachineParts.INCOMPLETE_MATTER_CELL);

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
            valve(context, server);
            indicator(context, server);
            leatherDeployerStandsStill(context, server);
            matterCell(context, server);
            sheetByPress(context, server);
            sealsOfRubber(context, server);
            rubberPouredOut(context, server);
            dustSetsMatter(context, server);
            endStoneLine(context, server);
            dustNumbers(server);
            recipes(server);
            tabAndTags(server);
            namesAndPictures(context);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Machine parts test failed: " + failures);
    }

    private void valve(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos belt = BASE.south(46);
        server.runOnServer(s -> valveLine(s.overworld(), belt, 1));
        context.waitTicks(20);

        // Act
        server.runOnServer(s -> drop(s.overworld(), belt, new ItemStack(AllItems.COPPER_SHEET)));
        Set<ItemStack> seen = watch(context, server, belt, 4, 400);

        // Assert
        halfFinished(seen, MachineParts.INCOMPLETE_ONE_WAY_VALVE, 2);
        ItemStack made = out(server, belt.east(5));
        check(made.is(MachineParts.ONE_WAY_VALVE) && made.getCount() == 1, "a belt past two Deployers makes a One-Way Valve: " + made);
        List<ItemStack> left = hands(server, belt.east(1), belt.east(3));
        check(left.stream().allMatch(ItemStack::isEmpty), "they take an Airtight Seal and an iron nugget: left " + left);
    }

    private void indicator(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos belt = BASE.south(4);
        server.runOnServer(s -> indicatorLine(s.overworld(), belt, 1));
        context.waitTicks(20);

        // Act
        server.runOnServer(s -> drop(s.overworld(), belt, new ItemStack(AllItems.IRON_SHEET)));
        Set<ItemStack> seen = watch(context, server, belt, 5, 600);

        // Assert
        halfFinished(seen, MachineParts.INCOMPLETE_LEATHER_PRESSURE_INDICATOR, 4);
        ItemStack made = out(server, belt.east(6));
        check(made.is(MachineParts.LEATHER_PRESSURE_INDICATOR) && made.getCount() == 1,
            "a belt past three Deployers and a Press makes a Leather Pressure Indicator: " + made);
        List<ItemStack> left = hands(server, belt.east(1), belt.east(2), belt.east(3));
        check(left.stream().allMatch(ItemStack::isEmpty), "they take a leather, an Airtight Seal and an iron nugget: left " + left);
    }

    /** A Deployer that doesn't turn lets the bare sheet ride on to the one with Airtight Seals. */
    private void leatherDeployerStandsStill(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos belt = BASE.south(28);
        server.runOnServer(s -> {
            indicatorLine(s.overworld(), belt, 1);
            s.overworld().removeBlock(belt.east(1).above(2).north(), false);
        });
        context.waitTicks(20);

        // Act
        server.runOnServer(s -> drop(s.overworld(), belt, new ItemStack(AllItems.IRON_SHEET)));
        context.waitTicks(400);

        // Assert
        ItemStack out = out(server, belt.east(6));
        check(out.is(AllItems.IRON_SHEET), "an Iron Sheet that got no leather leaves the indicator belt as an Iron Sheet: " + out);
    }

    private void matterCell(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos belt = BASE.south(10);
        server.runOnServer(s -> matterCellLine(s.overworld(), belt, 1));
        context.waitTicks(20);

        // Act
        server.runOnServer(s -> drop(s.overworld(), belt, new ItemStack(MachineParts.DRIFTSILVER_SHEET)));
        Set<ItemStack> seen = watch(context, server, belt, 6, 600);

        // Assert
        halfFinished(seen, MachineParts.INCOMPLETE_MATTER_CELL, 4);
        ItemStack made = out(server, belt.east(7));
        check(made.is(MachineParts.MATTER_CELL) && made.getCount() == 1, "a belt past two Deployers, a Spout and a Press makes a Matter Cell: " + made);
        List<ItemStack> left = hands(server, belt.east(1), belt.east(2));
        check(left.stream().allMatch(ItemStack::isEmpty), "they take a glass pane and an Airtight Seal: left " + left);
        long poured = BUCKET - server.computeOnServer(s -> ((SpoutBlockEntity) s.overworld().getBlockEntity(belt.east(4).above(2)))
            .tank.getPrimaryHandler().getFluid().getAmount());
        check(poured == BUCKET / 4, "it takes 250 mB of Unstable Matter: " + poured);
    }

    private void sheetByPress(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos depot = BASE.south(16);
        server.runOnServer(s -> {
            s.overworld().setBlockAndUpdate(depot, AllBlocks.DEPOT.defaultBlockState());
            press(s.overworld(), depot);
        });
        context.waitTicks(20);

        // Act
        server.runOnServer(s -> ((DepotBlockEntity) s.overworld().getBlockEntity(depot))
            .setHeldItem(new TransportedItemStack(new ItemStack(DepthsItems.DRIFTSILVER_INGOT))));
        context.waitTicks(300);

        // Assert
        ItemStack made = out(server, depot);
        check(made.is(MachineParts.DRIFTSILVER_SHEET) && made.getCount() == 1, "a Mechanical Press makes a Driftsilver Sheet of a Driftsilver Ingot: " + made);
    }

    /** The upper Basin pours what its Mixer makes into the one beside it, a block lower, which then gets a Press. */
    private void sealsOfRubber(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos mixed = BASE.offset(0, 1, 22), pressed = BASE.offset(1, 0, 22);
        server.runOnServer(s -> {
            mixer(s.overworld(), mixed);
            s.overworld().setBlockAndUpdate(pressed, AllBlocks.BASIN.defaultBlockState());
        });
        context.waitTicks(40);

        // Act
        server.runOnServer(s -> {
            BasinBlockEntity full = (BasinBlockEntity) s.overworld().getBlockEntity(mixed);
            full.itemCapability.setItem(0, new ItemStack(Items.DRIED_KELP, 9));
            full.fluidCapability.setStack(2, new FluidStack(AllFluids.HONEY, 750 * UnstableMatterTank.MB));
            full.fluidCapability.markDirty();
            full.notifyChangeOfContents();
        });
        context.waitTicks(400);

        // Assert
        List<ItemStack> kelp = inside(server, mixed);
        check(sum(kelp, Items.DRIED_KELP) == 1 && kelp.size() == 1, "a Mixer over a cold Basin takes 8 of 9 dried kelp: left " + kelp);
        check(poured(server, mixed, AllFluids.HONEY) == 250, "and 500 of 750 mB of Honey: left " + poured(server, mixed, AllFluids.HONEY));
        check(poured(server, pressed, ElsewhereFluids.LIQUID_RUBBER) == 1000,
            "it pours 1000 mB of Liquid Rubber into the Basin below: " + poured(server, pressed, ElsewhereFluids.LIQUID_RUBBER));
        rubberPictures(context, server, pressed);

        // Act
        server.runOnServer(s -> press(s.overworld(), pressed));
        context.waitTicks(600);

        // Assert
        List<ItemStack> seals = inside(server, pressed);
        check(sum(seals, MachineParts.AIRTIGHT_SEAL) == 8 && seals.size() == 1, "a Press makes 8 Airtight Seals of that: " + seals);
        check(poured(server, pressed, ElsewhereFluids.LIQUID_RUBBER) == 0, "and leaves no Liquid Rubber: " + poured(server, pressed, ElsewhereFluids.LIQUID_RUBBER));
    }

    /** The Basin, a Fluid Tank beside it and the bucket in the player's hand. */
    private static void rubberPictures(ClientGameTestContext context, TestServerContext server, BlockPos basin) {
        BlockPos tank = basin.east();
        server.runOnServer(s -> {
            s.overworld().setBlockAndUpdate(tank, AllBlocks.FLUID_TANK.defaultBlockState());
            ((FluidTankBlockEntity) s.overworld().getBlockEntity(tank)).getTankInventory().insert(new FluidStack(ElsewhereFluids.LIQUID_RUBBER, 6 * BUCKET));
            stand(s, basin.getX() + 1, basin.getY() + 1, basin.getZ() + 1.9, 180, 55);
            player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ElsewhereFluids.BUCKET_OF_LIQUID_RUBBER));
        });
        context.waitTicks(20);
        Hud.shot(context, "liquid_rubber");
        server.runOnServer(s -> {
            player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            stand(s, BASE.getX() + 0.5, BASE.getY(), BASE.getZ() + 0.5, 0, 0);
        });
    }

    private void rubberPouredOut(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos source = BASE.offset(-6, 0, 22);
        server.runOnServer(s -> {
            BlockPos.betweenClosed(source.offset(-5, -1, -5), source.offset(5, -1, 5))
                .forEach(at -> s.overworld().setBlockAndUpdate(at, Blocks.SMOOTH_STONE.defaultBlockState()));
            stand(s, source.getX() + 0.5, source.getY() + 3, source.getZ() + 6.5, 180, 35);
        });
        context.waitTicks(5);

        // Act
        boolean poured = server.computeOnServer(s -> ElsewhereFluids.BUCKET_OF_LIQUID_RUBBER.emptyContents(null, s.overworld(), source, null));
        context.waitTicks(200);
        context.takeScreenshot("liquid_rubber_poured_out");
        List<Integer> reach = server.computeOnServer(s -> IntStream.rangeClosed(0, 5).map(away -> s.overworld().getFluidState(source.east(away)).getAmount()).boxed().toList());
        boolean water = server.computeOnServer(s -> s.overworld().getFluidState(source).is(FluidTags.WATER));
        ItemStack back = server.computeOnServer(s -> {
            BlockState state = s.overworld().getBlockState(source);
            return state.getBlock() instanceof BucketPickup fluid ? fluid.pickupBlock(null, s.overworld(), source, state) : ItemStack.EMPTY;
        });
        long held = server.computeOnServer(s -> {
            Storage<FluidVariant> bucket = ContainerItemContext.withConstant(new ItemStack(ElsewhereFluids.BUCKET_OF_LIQUID_RUBBER)).find(FluidStorage.ITEM);
            return bucket == null ? 0 : StorageUtil.simulateExtract(bucket, FluidVariant.of(ElsewhereFluids.LIQUID_RUBBER), BUCKET, null);
        });

        // Assert
        check(poured && reach.equals(List.of(8, 6, 4, 2, 0, 0)), "Liquid Rubber poured out spreads 3 blocks, like Create's Honey: " + reach);
        check(water, "one swims in it");
        check(back.is(ElsewhereFluids.BUCKET_OF_LIQUID_RUBBER), "a bucket takes it back: " + back);
        check(held == BUCKET, "and Create's machines find a bucket of it in there: " + held);
        server.runOnServer(s -> stand(s, BASE.getX() + 0.5, BASE.getY(), BASE.getZ() + 0.5, 0, 0));
    }

    private void dustSetsMatter(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos basin = BASE.south(34);
        server.runOnServer(s -> mixer(s.overworld(), basin));
        context.waitTicks(20);

        // Act
        server.runOnServer(s -> {
            BasinBlockEntity full = (BasinBlockEntity) s.overworld().getBlockEntity(basin);
            full.itemCapability.setItem(0, new ItemStack(ElsewhereItems.END_STONE_DUST, 9));
            full.fluidCapability.setStack(2, new FluidStack(ElsewhereFluids.UNSTABLE_MATTER, 250 * UnstableMatterTank.MB));
            full.fluidCapability.markDirty();
            full.notifyChangeOfContents();
        });
        context.waitTicks(300);

        // Assert
        List<ItemStack> mixed = inside(server, basin);
        long matter = server.computeOnServer(s -> ((BasinBlockEntity) s.overworld().getBlockEntity(basin)).fluidCapability.getStack(2).getAmount());
        check(sum(mixed, ElsewhereItems.STABILIZED_MATTER) == 2 && sum(mixed, ElsewhereItems.END_STONE_DUST) == 1 && mixed.size() == 2,
            "a Mixer over a cold Basin makes 2 Stabilized Matter of 9 End Stone Dust and leaves 1: " + mixed);
        check(matter == 50 * UnstableMatterTank.MB, "they take 200 of 250 mB of Unstable Matter: left " + matter / UnstableMatterTank.MB);
    }

    private void endStoneLine(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos at = BASE.south(40);
        server.runOnServer(s -> stabilizedMatterLine(s.overworld(), at));
        context.waitTicks(20);

        // Act
        server.runOnServer(s -> drop(s.overworld(), at.above(5), new ItemStack(Items.END_STONE, 8)));
        context.waitTicks(600);

        // Assert
        List<ItemStack> made = server.computeOnServer(s -> Stream.concat(Stream.of(((DepotBlockEntity) s.overworld().getBlockEntity(at.east(10))).depotBehaviour.getHeldItemStack()),
            ((BeltBlockEntity) s.overworld().getBlockEntity(at.east(8))).getControllerBE().getInventory().getTransportedItems().stream().map(item -> item.stack))
            .map(ItemStack::copy).toList());
        int matter = sum(made, ElsewhereItems.STABILIZED_MATTER);
        check(matter >= 2 && matter <= 4 && made.stream().allMatch(stack -> stack.is(ElsewhereItems.STABILIZED_MATTER)),
            "a line of belts, Crushing Wheels and a Mixer makes 2 to 4 Stabilized Matter of 8 End stone: " + made);
    }

    private void dustNumbers(TestServerContext server) {
        // Act
        CrushingRecipe dust = (CrushingRecipe) recipe(server, "create_elsewhere:crushing/end_stone");
        CrushingRecipe flour = (CrushingRecipe) recipe(server, "create:crushing/netherrack");
        MixingRecipe sets = (MixingRecipe) recipe(server, "create_elsewhere:mixing/stabilized_matter");
        MixingRecipe turnsBack = (MixingRecipe) recipe(server, "create_elsewhere:mixing/unstable_matter");

        // Assert
        List<List<Number>> numbers = Stream.of(dust, flour).map(recipe -> Stream.concat(Stream.<Number>of(recipe.time()),
            recipe.results().stream().flatMap(out -> Stream.<Number>of(out.count(), out.chance()))).toList()).toList();
        check(numbers.get(0).equals(numbers.get(1)) && dust.results().stream().allMatch(out -> out.create().is(ElsewhereItems.END_STONE_DUST)),
            "End stone crushes to dust with the numbers of Netherrack: " + numbers);
        long takes = sets.fluidIngredients().getFirst().amount(), back = turnsBack.fluidResults().getFirst().getAmount() / 4;
        check(back < takes, "a Stabilized Matter turned back gives less Unstable Matter than it takes to make one: " + back + " of " + takes);
    }

    private void recipes(TestServerContext server) {
        // Arrange
        record Machine(String recipe, Map<Item, Integer> parts, List<Item> gone) {
        }
        List<Machine> machines = List.of(
            new Machine("vacuum_line", Map.of(MachineParts.AIRTIGHT_SEAL, 1), List.of(AllItems.IRON_SHEET)),
            new Machine("vacuum_pump", Map.of(MachineParts.ONE_WAY_VALVE, 1), List.of(AllItems.IRON_SHEET)),
            new Machine("vacuum_tank", Map.of(MachineParts.LEATHER_PRESSURE_INDICATOR, 1), List.of(AllItems.IRON_SHEET)),
            new Machine("vacuum_canister", Map.of(MachineParts.ONE_WAY_VALVE, 1, MachineParts.LEATHER_PRESSURE_INDICATOR, 1), List.of(PressureBlocks.VACUUM_LINE.asItem())),
            new Machine("canister_pump", Map.of(MachineParts.LEATHER_PRESSURE_INDICATOR, 1), List.of(Items.LEATHER)),
            new Machine("canister_rack", Map.of(MachineParts.ONE_WAY_VALVE, 2), List.of(PressureBlocks.VACUUM_LINE.asItem())),
            new Machine("vacuum_regulator", Map.of(MachineParts.LEATHER_PRESSURE_INDICATOR, 1), List.of(Items.COMPASS)),
            new Machine("vacuum_gauge", Map.of(MachineParts.LEATHER_PRESSURE_INDICATOR, 1), List.of()),
            new Machine("condenser", Map.of(MachineParts.AIRTIGHT_SEAL, 2), List.of(AllItems.IRON_SHEET)),
            new Machine("destabilizer", Map.of(MachineParts.AIRTIGHT_SEAL, 2), List.of(AllItems.IRON_SHEET)),
            new Machine("intake", Map.of(MachineParts.ONE_WAY_VALVE, 1), List.of(Items.IRON_TRAPDOOR)),
            new Machine("voidport", Map.of(MachineParts.AIRTIGHT_SEAL, 2, MachineParts.MATTER_CELL, 1), List.of(AllItems.IRON_SHEET, ElsewhereItems.STABILIZED_MATTER)),
            new Machine("void_lung", Map.of(MachineParts.LEATHER_PRESSURE_INDICATOR, 1), List.of(AllItems.IRON_SHEET)),
            new Machine("atmospheric_engine", Map.of(MachineParts.AIRTIGHT_SEAL, 2), List.of(AllItems.IRON_SHEET)),
            new Machine("void_dome", Map.of(MachineParts.DRIFTSILVER_SHEET, 4), List.of(DepthsItems.DRIFTSILVER_INGOT)),
            new Machine("mechanical_crafting/foot_valve", Map.of(MachineParts.ONE_WAY_VALVE, 1, MachineParts.DRIFTSILVER_SHEET, 8, MachineParts.MATTER_CELL, 4),
                List.of(DepthsItems.DRIFTSILVER_INGOT, DepthsItems.HADALITE_SHARD, PressureBlocks.VACUUM_LINE.asItem())),
            new Machine("mechanical_crafting/cloning_chamber", Map.of(MachineParts.MATTER_CELL, 2), List.of(AllItems.PRECISION_MECHANISM)));

        for (Machine machine : machines) {
            // Act
            List<Ingredient> slots = slots(recipe(server, "create_elsewhere:" + machine.recipe));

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
        check(shown.containsAll(PARTS), "the creative tab shows all parts: " + PARTS);
        check(shown.containsAll(List.of(ElsewhereItems.END_STONE_DUST, ElsewhereFluids.BUCKET_OF_LIQUID_RUBBER)), "and End Stone Dust and the Bucket of Liquid Rubber");
        check(HALF_FINISHED.stream().noneMatch(shown::contains), "and no half-finished ones");
        check(HALF_FINISHED.stream().allMatch(item -> new ItemStack(item).getMaxStackSize() == 1), "which don't stack, like Create's");
        server.runOnServer(s -> {
            for (Item plate : plates)
                check(new ItemStack(plate).is(tag("c:plates")), plate + " is in c:plates");
            check(new ItemStack(MachineParts.DRIFTSILVER_SHEET).is(tag("c:plates/driftsilver")), "Driftsilver Sheet is in c:plates/driftsilver");
        });
    }

    private void namesAndPictures(ClientGameTestContext context) {
        // Arrange
        List<Item> all = Stream.of(PARTS, HALF_FINISHED, List.of(ElsewhereItems.END_STONE_DUST, ElsewhereFluids.BUCKET_OF_LIQUID_RUBBER)).flatMap(List::stream).toList();

        // Act
        Map<Item, String> pictures = context.computeOnClient(mc -> {
            Map<Item, String> found = new LinkedHashMap<>();
            for (Item item : all) {
                ItemStackRenderState shown = new ItemStackRenderState();
                mc.getItemModelResolver().updateForTopItem(shown, new ItemStack(item), ItemDisplayContext.GUI, mc.level, null, 0);
                Material.Baked picture = shown.pickParticleMaterial(mc.level.getRandom());
                found.put(item, picture == null ? "none" : picture.sprite().contents().name().toString());
            }
            return found;
        });

        List<Integer> frames = context.computeOnClient(mc -> {
            FluidModel rubber = mc.getModelManager().getFluidStateModelSet().get(ElsewhereFluids.LIQUID_RUBBER.defaultFluidState());
            return Stream.of(rubber.stillMaterial(), rubber.flowingMaterial()).map(material -> material.sprite().contents().getUniqueFrames().size()).toList();
        });

        // Assert
        check(frames.equals(List.of(32, 32)), "Liquid Rubber moves, still and flowing: " + frames + " frames");
        check(Language.getInstance().has(ElsewhereFluids.LIQUID_RUBBER_BLOCK.getDescriptionId()) && Language.getInstance().has("fluid.create_elsewhere.liquid_rubber"),
            "Liquid Rubber has a name");
        for (Item item : all) {
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            check(Language.getInstance().has(item.getDescriptionId()), id + " has a name");
            check(pictures.get(item).equals(id.withPrefix("item/").toString()), id + " has its own picture: " + pictures.get(item));
        }
        check(Language.getInstance().has("tag.item.c.plates.driftsilver"), "the tag of Driftsilver Sheets has a name");
    }

    /** A belt to the east past an Airtight Seal and an iron nugget, and a Depot at its end. Each Deployer holds what {@code many} need. */
    static void valveLine(ServerLevel level, BlockPos belt, int many) {
        VacuumCanisterClientGameTest.belt(level, belt, belt.east(4), RPM / 2);
        level.setBlockAndUpdate(belt.east(5), AllBlocks.DEPOT.defaultBlockState());
        deployer(level, belt.east(1), new ItemStack(MachineParts.AIRTIGHT_SEAL, many));
        deployer(level, belt.east(3), new ItemStack(Items.IRON_NUGGET, many));
    }

    /** A belt to the east past leather, an Airtight Seal, an iron nugget and a Press, and a Depot at its end. Each Deployer holds what {@code many} need. */
    static void indicatorLine(ServerLevel level, BlockPos belt, int many) {
        VacuumCanisterClientGameTest.belt(level, belt, belt.east(5), RPM / 2);
        level.setBlockAndUpdate(belt.east(6), AllBlocks.DEPOT.defaultBlockState());
        deployer(level, belt.east(1), new ItemStack(Items.LEATHER, many));
        deployer(level, belt.east(2), new ItemStack(MachineParts.AIRTIGHT_SEAL, many));
        deployer(level, belt.east(3), new ItemStack(Items.IRON_NUGGET, many));
        press(level, belt.east(4));
    }

    /** A belt to the east past a glass pane, an Airtight Seal, a Spout with a bucket of Unstable Matter and a Press, and a Depot at its end. */
    static void matterCellLine(ServerLevel level, BlockPos belt, int many) {
        VacuumCanisterClientGameTest.belt(level, belt, belt.east(6), RPM / 2);
        level.setBlockAndUpdate(belt.east(7), AllBlocks.DEPOT.defaultBlockState());
        deployer(level, belt.east(1), new ItemStack(Items.GLASS_PANE, many));
        deployer(level, belt.east(2), new ItemStack(MachineParts.AIRTIGHT_SEAL, many));
        level.setBlockAndUpdate(belt.east(4).above(2), AllBlocks.SPOUT.defaultBlockState());
        ((SpoutBlockEntity) level.getBlockEntity(belt.east(4).above(2))).tank.getPrimaryHandler()
            .setFluid(new FluidStack(ElsewhereFluids.UNSTABLE_MATTER, BUCKET));
        press(level, belt.east(5));
    }

    /**
     * End stone rides in on the upper belt. Crushing Wheels drop its dust on the lower one, which feeds a Basin under a Mixer, and a pump
     * brings that Unstable Matter from the tank beside it. Stabilized Matter leaves on the last belt, with a Depot at its end.
     */
    static void stabilizedMatterLine(ServerLevel level, BlockPos at) {
        BlockPos between = at.offset(4, 3, 0), basin = at.offset(7, 1, 0), pipe = basin.north(), pump = pipe.east(), tank = pump.east();
        VacuumCanisterClientGameTest.belt(level, at.offset(-4, 5, 0), at.offset(2, 5, 0), RPM / 2);
        for (int side : new int[] {-1, 1}) {
            BlockPos wheel = between.east(side);
            level.setBlockAndUpdate(wheel, AllBlocks.CRUSHING_WHEEL.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
            motor(level, wheel.north());
            ((CreativeMotorBlockEntity) level.getBlockEntity(wheel.north())).generatedSpeed.setValue(RPM * side);
        }
        VacuumCanisterClientGameTest.belt(level, at.offset(2, 1, 0), basin.west(), RPM / 2);
        mixer(level, basin);
        VacuumCanisterClientGameTest.belt(level, at.east(8), at.east(9), RPM / 2);
        level.setBlockAndUpdate(at.east(10), AllBlocks.DEPOT.defaultBlockState());

        level.setBlockAndUpdate(tank, AllBlocks.FLUID_TANK.defaultBlockState());
        ((FluidTankBlockEntity) level.getBlockEntity(tank)).getTankInventory().insert(new FluidStack(ElsewhereFluids.UNSTABLE_MATTER, 8 * BUCKET));
        level.setBlockAndUpdate(pump, AllBlocks.MECHANICAL_PUMP.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        level.setBlockAndUpdate(pump.north(), AllBlocks.COGWHEEL.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        motor(level, pump.north().east(), Direction.WEST);
        level.setBlockAndUpdate(pipe, AllBlocks.FLUID_PIPE.updateBlockState(AllBlocks.FLUID_PIPE.defaultBlockState(), Direction.SOUTH, null, level, pipe));
    }

    private static void mixer(ServerLevel level, BlockPos basin) {
        level.setBlockAndUpdate(basin.below(), Blocks.SMOOTH_STONE.defaultBlockState());
        level.setBlockAndUpdate(basin, AllBlocks.BASIN.defaultBlockState());
        level.setBlockAndUpdate(basin.above(2), AllBlocks.MECHANICAL_MIXER.defaultBlockState());
        level.setBlockAndUpdate(basin.above(2).north(), AllBlocks.COGWHEEL.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        motor(level, basin.above().north(), Direction.UP);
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
        motor(level, at, Direction.SOUTH);
    }

    private static void motor(ServerLevel level, BlockPos at, Direction facing) {
        level.setBlockAndUpdate(at, AllBlocks.CREATIVE_MOTOR.defaultBlockState().setValue(BlockStateProperties.FACING, facing));
        ((CreativeMotorBlockEntity) level.getBlockEntity(at)).generatedSpeed.setValue(RPM);
    }

    /** What the Deployers over these pieces of belt hold. */
    private static List<ItemStack> hands(TestServerContext server, BlockPos... under) {
        return server.computeOnServer(s -> Stream.of(under)
            .map(at -> ((DeployerBlockEntity) s.overworld().getBlockEntity(at.above(2))).getPlayer().cast().getMainHandItem().copy()).toList());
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

    private static List<ItemStack> inside(TestServerContext server, BlockPos basin) {
        return server.computeOnServer(s -> {
            BasinBlockEntity full = (BasinBlockEntity) s.overworld().getBlockEntity(basin);
            return IntStream.range(0, full.itemCapability.getContainerSize()).mapToObj(full.itemCapability::getItem).filter(stack -> !stack.isEmpty())
                .map(ItemStack::copy).toList();
        });
    }

    /** How many mB of a fluid are in a Basin. */
    private static long poured(TestServerContext server, BlockPos basin, Fluid fluid) {
        return server.computeOnServer(s -> {
            BasinBlockEntity full = (BasinBlockEntity) s.overworld().getBlockEntity(basin);
            return IntStream.range(0, full.fluidCapability.size()).mapToObj(full.fluidCapability::getStack).filter(stack -> stack.getFluid() == fluid)
                .mapToLong(FluidStack::getAmount).sum() / UnstableMatterTank.MB;
        });
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static void stand(MinecraftServer s, double x, double y, double z, float yaw, float pitch) {
        player(s).getAbilities().flying = true;
        player(s).onUpdateAbilities();
        player(s).teleportTo(s.overworld(), x, y, z, Set.of(), yaw, pitch, true);
    }

    private static int sum(List<ItemStack> stacks, Item item) {
        return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static Recipe<?> recipe(TestServerContext server, String id) {
        return server.computeOnServer(s -> s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse(id))).orElseThrow().value());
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
