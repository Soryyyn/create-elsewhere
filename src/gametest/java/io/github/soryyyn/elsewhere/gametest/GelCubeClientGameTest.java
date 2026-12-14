package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.content.fluids.drain.ItemDrainBlockEntity;
import com.zurrtum.create.content.fluids.spout.SpoutBlockEntity;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.logistics.depot.DepotBlockEntity;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.droneport.DroneportBlockEntity;
import io.github.soryyyn.elsewhere.droneport.DroneportInventory;
import io.github.soryyyn.elsewhere.gel.GelContents;
import io.github.soryyyn.elsewhere.gel.GelCubes;
import io.github.soryyyn.elsewhere.honey.ElsewhereFluids;
import io.github.soryyyn.elsewhere.ooze.ChamberCubes;
import io.github.soryyyn.elsewhere.ooze.CloningChamberBlockEntity;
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
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Gel Cubes: a Slime Sheet pressed from a slimeball, an Empty Gel Cube crafted from it and copper sheets. A spout over
 * a depot fills a cube a bucket at a time up to 8 buckets of one fluid, and refuses another fluid; an item drain takes
 * a bucket each pass, and the last one pops the skin into 4 copper sheets. A basin clicked with a cube fills or empties it
 * a bucket a click. A Droneport empties Molten Wax cubes a drone brought into its tank, and a funnel on a Cloning
 * Chamber puts Mysterious Ooze cubes in.
 */
public class GelCubeClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    /** A spout two above a depot. */
    private static final BlockPos DEPOT = new BlockPos(0, Y1, 0);
    private static final BlockPos SPOUT = DEPOT.above(2);
    /** An item drain that passes what it drained east onto a depot. */
    private static final BlockPos DRAIN = new BlockPos(4, Y1, 0);
    private static final BlockPos AFTER_DRAIN = DRAIN.east();
    /** A Droneport, for Molten Wax cubes. */
    private static final BlockPos PORT = new BlockPos(11, Y1, 4);
    /** A Cloning Chamber with a funnel on top, for Mysterious Ooze cubes. */
    private static final BlockPos CHAMBER = new BlockPos(11, Y1, -3);
    /** A basin to click with cubes. */
    private static final BlockPos BASIN = new BlockPos(8, Y1, 0);
    /** Cubes of each size, for a picture. */
    private static final BlockPos SHOWCASE = new BlockPos(0, Y1, 5);

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            context.runOnClient(mc -> {
                if (!mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
            for (String command : scene())
                server.runCommand(command);
            context.waitTicks(10);

            // recipes: a press makes a Slime Sheet from a slimeball, and copper in a plus with slime in the corners
            // makes an Empty Gel Cube
            server.runOnServer(s -> {
                check(s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,
                    io.github.soryyyn.elsewhere.CreateElsewhere.asResource("pressing/slime_sheet"))).isPresent(),
                    "a pressing recipe makes the Slime Sheet");
                ItemStack sheet = new ItemStack(ElsewhereItems.SLIME_SHEET);
                ItemStack copper = new ItemStack(AllItems.COPPER_SHEET);
                CraftingInput input = CraftingInput.of(3, 3, List.of(sheet, copper, sheet, copper, ItemStack.EMPTY,
                    copper, sheet, copper, sheet));
                ItemStack made = s.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, s.overworld())
                    .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
                check(made.is(ElsewhereItems.EMPTY_GEL_CUBE), "4 copper sheets and 4 Slime Sheets craft an Empty Gel Cube: "
                    + made);
            });

            // the spout pours a bucket at a time into the cube on the depot, until it holds 8
            server.runOnServer(s -> depot(s, DEPOT).depotBehaviour.setCenteredHeldItem(
                new TransportedItemStack(new ItemStack(ElsewhereItems.EMPTY_GEL_CUBE))));
            int[] poured = {0};
            waitUntil(context, server, s -> {
                if (spout(s).tank.getPrimaryHandler().isEmpty() && poured[0] < 12) {
                    spout(s).tank.getPrimaryHandler().setFluid(new FluidStack(Fluids.WATER, GelContents.BUCKET));
                    poured[0]++;
                }
                GelContents held = contents(depot(s, DEPOT).depotBehaviour.getHeldItemStack());
                return held != null && held.full();
            }, 1200, "the spout fills the cube on the depot to 8 buckets");
            context.waitTicks(60);
            server.runOnServer(s -> {
                ItemStack held = depot(s, DEPOT).depotBehaviour.getHeldItemStack();
                GelContents contents = contents(held);
                check(contents != null && contents.buckets() == 8 && contents.fluid().value() == Fluids.WATER,
                    "the cube holds 8 buckets of water: " + contents);
                check(contents != null && contents.size() == GelContents.Size.LARGE, "8 buckets is a large cube");
                check(poured[0] == 9, "a full cube takes no more: the ninth bucket stays in the spout (poured "
                    + poured[0] + ")");
                check(!spout(s).tank.getPrimaryHandler().isEmpty(), "the spout still holds the bucket it could not pour");
                check(held.getHoverName().getString().equals("Water Gel Cube"), "named after its fluid: "
                    + held.getHoverName().getString());
                check(ItemStack.matches(held, GelCubes.filled(contents)), "two cubes of the same fluid and amount match");
            });

            // another fluid does not go into a cube of water
            server.runOnServer(s -> {
                depot(s, DEPOT).depotBehaviour.setCenteredHeldItem(new TransportedItemStack(GelCubes.filled(
                    GelContents.of(new FluidStack(Fluids.WATER, GelContents.BUCKET), 1))));
                spout(s).tank.getPrimaryHandler().setFluid(new FluidStack(Fluids.LAVA, GelContents.BUCKET));
            });
            context.waitTicks(80);
            server.runOnServer(s -> {
                GelContents contents = contents(depot(s, DEPOT).depotBehaviour.getHeldItemStack());
                check(contents != null && contents.buckets() == 1 && contents.fluid().value() == Fluids.WATER,
                    "lava does not go into a cube of water: " + contents);
                check(spout(s).tank.getPrimaryHandler().getFluid().getAmount() == GelContents.BUCKET,
                    "the spout keeps its lava");
                spout(s).tank.getPrimaryHandler().setFluid(FluidStack.EMPTY);
                depot(s, DEPOT).depotBehaviour.removeHeldItem();
            });

            // the item drain takes one bucket a pass
            server.runOnServer(s -> drain(s).setHeldItem(new TransportedItemStack(cube(ElsewhereFluids.MOLTEN_WAX, 2)),
                Direction.EAST));
            waitUntil(context, server, s -> !depot(s, AFTER_DRAIN).depotBehaviour.getHeldItemStack().isEmpty(), 200,
                "the drain passes the cube on");
            server.runOnServer(s -> {
                GelContents contents = contents(depot(s, AFTER_DRAIN).depotBehaviour.getHeldItemStack());
                check(contents != null && contents.buckets() == 1, "one pass takes one bucket: " + contents);
                FluidStack drained = drain(s).internalTank.getPrimaryHandler().getFluid();
                check(drained.isOf(ElsewhereFluids.MOLTEN_WAX) && drained.getAmount() == GelContents.BUCKET,
                    "the drain holds the bucket: " + drained.getAmount() + " of " + drained.getFluid());
                drain(s).internalTank.getPrimaryHandler().setFluid(FluidStack.EMPTY);
                ItemStack rest = depot(s, AFTER_DRAIN).depotBehaviour.getHeldItemStack().copy();
                depot(s, AFTER_DRAIN).depotBehaviour.removeHeldItem();
                drain(s).setHeldItem(new TransportedItemStack(rest), Direction.EAST);
            });
            // the last bucket pops the skin: the copper sheets come back
            waitUntil(context, server, s -> !depot(s, AFTER_DRAIN).depotBehaviour.getHeldItemStack().isEmpty(), 200,
                "the drain passes the popped cube on");
            server.runOnServer(s -> {
                ItemStack left = depot(s, AFTER_DRAIN).depotBehaviour.getHeldItemStack();
                check(left.is(AllItems.COPPER_SHEET) && left.getCount() == GelCubes.SHEETS,
                    "the last bucket pops the skin into 4 copper sheets: " + left);
                check(drain(s).internalTank.getPrimaryHandler().getFluid().getAmount() == GelContents.BUCKET,
                    "the last bucket is drained too");
            });

            // by hand: a basin clicked with an empty cube fills it with a bucket, clicked with a filled one takes one
            server.runOnServer(s -> {
                player(s).setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                player(s).getInventory().clearContent();
                basin(s).insert(new FluidStack(Fluids.WATER, GelContents.BUCKET));
                use(s, BASIN, new ItemStack(ElsewhereItems.EMPTY_GEL_CUBE));
                ItemStack got = ItemStack.EMPTY;
                for (ItemStack stack : player(s).getInventory().getNonEquipmentItems())
                    if (stack.is(ElsewhereItems.GEL_CUBE))
                        got = stack;
                GelContents contents = contents(got);
                check(contents != null && contents.buckets() == 1 && contents.fluid().value() == Fluids.WATER,
                    "a basin clicked with an empty cube fills it with a bucket: " + contents);
                check(water(s) == 0, "the basin gives that bucket: " + water(s));
                use(s, BASIN, got.copy());
                check(water(s) == GelContents.BUCKET, "a basin clicked with a filled cube takes a bucket: " + water(s));
                ItemStack left = player(s).getMainHandItem();
                check(left.is(AllItems.COPPER_SHEET) && left.getCount() == GelCubes.SHEETS,
                    "the last bucket pops it in the hand too: " + left);
                player(s).getInventory().clearContent();
                player(s).setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            });

            // empty cubes don't stack (a depot grows only the item it holds); asked for part of a cube, Create's
            // fluid calls take whole buckets out of the cube itself
            server.runOnServer(s -> {
                check(new ItemStack(ElsewhereItems.EMPTY_GEL_CUBE).getMaxStackSize() == 1, "Empty Gel Cubes don't stack");
                try (var inv = com.zurrtum.create.foundation.fluid.FluidHelper.getFluidInventory(cube(Fluids.WATER, 3))) {
                    FluidStack taken = inv.extract(f -> true, GelContents.BUCKET + 1);
                    GelContents left = contents(inv.getContainer());
                    check(taken.getAmount() == GelContents.BUCKET && left != null && left.buckets() == 2,
                        "a partial extract takes one bucket from the cube: " + taken.getAmount() + ", left " + left);
                    check(inv.preciseExtract(f -> true, GelContents.BUCKET / 2).isEmpty()
                        && contents(inv.getContainer()).buckets() == 2, "half a bucket can't be taken");
                }
            });

            // a Droneport empties Molten Wax cubes a drone brought (in its arrived slots) into its tank; the copper
            // sheets stay in the slot
            server.runOnServer(s -> port(s).inventory.setItem(DroneportInventory.ARRIVED,
                cube(ElsewhereFluids.MOLTEN_WAX, 3)));
            waitUntil(context, server, s -> port(s).wax().millibuckets() == 3000, 200,
                "the Droneport empties a Molten Wax cube in its arrived slots into its tank");
            server.runOnServer(s -> {
                ItemStack left = port(s).inventory.getItem(DroneportInventory.ARRIVED);
                check(left.is(AllItems.COPPER_SHEET) && left.getCount() == GelCubes.SHEETS,
                    "the cube's copper sheets stay in the slot: " + left);
                // by hand, a bucket a click, like a Molten Wax bucket
                player(s).setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                use(s, PORT, cube(ElsewhereFluids.MOLTEN_WAX, 2));
                check(port(s).wax().millibuckets() == 4000, "a Molten Wax cube used on the port gives it a bucket: "
                    + port(s).wax().millibuckets() + " mB");
                GelContents contents = contents(player(s).getMainHandItem());
                check(contents != null && contents.buckets() == 1, "the cube keeps the other bucket: " + contents);
                player(s).getInventory().clearContent();
                player(s).setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            });

            // a funnel on a Cloning Chamber puts Mysterious Ooze cubes in; it fills its tank from them
            server.runOnServer(s -> drop(s, CHAMBER.above(), cube(ElsewhereFluids.MYSTERIOUS_OOZE, 3)));
            waitUntil(context, server, s -> chamber(s).tank().millibuckets() == CloningChamberBlockEntity.CAPACITY_MB,
                200, "a funnel puts a Mysterious Ooze cube into the Cloning Chamber, which fills its tank from it");
            context.waitTicks(30);
            server.runOnServer(s -> {
                GelContents contents = contents(chamber(s).cubes().getItem(ChamberCubes.CUBE));
                check(contents != null && contents.buckets() == 1, "with the tank full, the rest waits in the cube: "
                    + contents);
                chamber(s).tank().drain(CloningChamberBlockEntity.CAPACITY_MB);
            });
            waitUntil(context, server, s -> chamber(s).cubes().getItem(ChamberCubes.CUBE).isEmpty(), 100,
                "once there is room, the last bucket goes in too");
            server.runOnServer(s -> {
                ItemStack sheets = chamber(s).cubes().getItem(ChamberCubes.SHEETS);
                check(sheets.is(AllItems.COPPER_SHEET) && sheets.getCount() == GelCubes.SHEETS,
                    "the emptied cube's copper sheets wait in the chamber: " + sheets);
                check(chamber(s).tank().millibuckets() == 1000, "the tank holds that bucket: "
                    + chamber(s).tank().millibuckets() + " mB");
                // a side gives up the sheets, not a cube
                var side = net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(s.overworld(), CHAMBER,
                    Direction.NORTH);
                try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                    var taken = side == null ? null
                        : net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil.extractAny(side, 64, tx);
                    check(taken != null && taken.resource().getItem() == AllItems.COPPER_SHEET
                        && taken.amount() == GelCubes.SHEETS, "a side of the chamber gives up the copper sheets: "
                        + (taken == null ? null : taken.amount() + " " + taken.resource().getItem()));
                }
                drop(s, CHAMBER.above(), cube(Fluids.LAVA, 1));
            });
            context.waitTicks(40);
            server.runOnServer(s -> check(chamber(s).cubes().getItem(ChamberCubes.CUBE).isEmpty()
                && !s.overworld().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(CHAMBER.above()).inflate(1)).isEmpty(),
                "the funnel does not put a lava cube in"));

            // a large, medium and small cube and an empty one on depots, and their icons
            server.runOnServer(s -> {
                List<ItemStack> cubes = List.of(new ItemStack(ElsewhereItems.EMPTY_GEL_CUBE), cube(Fluids.WATER, 1),
                    cube(Fluids.LAVA, 4), cube(ElsewhereFluids.MYSTERIOUS_OOZE, 8));
                for (int i = 0; i < cubes.size(); i++) {
                    DepotBlockEntity depot = depot(s, SHOWCASE.east(2 * i));
                    depot.depotBehaviour.setCenteredHeldItem(new TransportedItemStack(cubes.get(i).copy()));
                    depot.notifyUpdate();
                }
                player(s).setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                for (int i = 0; i < cubes.size(); i++)
                    player(s).getInventory().setItem(i, cubes.get(i).copy());
                player(s).getInventory().setItem(4, new ItemStack(ElsewhereItems.SLIME_SHEET));
            });
            shot(context, server, "gel_cubes", Vec3.atBottomCenterOf(SHOWCASE).add(3, 0.6, 3.2),
                Vec3.atCenterOf(SHOWCASE.east(3)));
            // close: the small water and medium lava cube
            shot(context, server, "gel_cubes_close", new Vec3(SHOWCASE.getX() + 3.5, Y1 - 0.2, SHOWCASE.getZ() + 1.7),
                new Vec3(SHOWCASE.getX() + 3.5, Y1 + 0.95, SHOWCASE.getZ() + 0.5));
            context.runOnClient(mc -> mc.gui.setScreen(
                new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
            context.waitTicks(5);
            context.takeScreenshot("gel_cube_icons");
            context.runOnClient(mc -> mc.gui.setScreen(null));
        }
        if (!failures.isEmpty())
            throw new AssertionError("Gel Cube test failed: " + failures);
        LOGGER.info("Gel Cube test passed");
    }

    private static ItemStack cube(Fluid fluid, int buckets) {
        return GelCubes.filled(GelContents.of(new FluidStack(fluid, GelContents.BUCKET), buckets));
    }

    private static @Nullable GelContents contents(ItemStack stack) {
        return stack.is(ElsewhereItems.GEL_CUBE) ? stack.get(ElsewhereDataComponents.GEL_CONTENTS) : null;
    }

    private static com.zurrtum.create.infrastructure.fluids.FluidInventory basin(MinecraftServer s) {
        return com.zurrtum.create.foundation.fluid.FluidHelper.getFluidInventory(s.overworld(), BASIN, null);
    }

    /** The water in the basin, whatever components its tank put on it. */
    private static int water(MinecraftServer s) {
        int amount = 0;
        for (FluidStack fluid : basin(s))
            if (fluid.isOf(Fluids.WATER))
                amount += fluid.getAmount();
        return amount;
    }

    private static void use(MinecraftServer s, BlockPos pos, ItemStack stack) {
        ServerPlayer player = player(s);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        net.minecraft.world.phys.BlockHitResult hit = new net.minecraft.world.phys.BlockHitResult(
            Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
        player.gameMode.useItemOn(player, s.overworld(), stack, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
    }

    private static DroneportBlockEntity port(MinecraftServer s) {
        return (DroneportBlockEntity) s.overworld().getBlockEntity(PORT);
    }

    private static CloningChamberBlockEntity chamber(MinecraftServer s) {
        return (CloningChamberBlockEntity) s.overworld().getBlockEntity(CHAMBER);
    }

    /** {@code stack} dropped onto the block at {@code pos}, as a player throws it. */
    private static void drop(MinecraftServer s, BlockPos pos, ItemStack stack) {
        net.minecraft.world.entity.item.ItemEntity entity = new net.minecraft.world.entity.item.ItemEntity(
            s.overworld(), pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, stack);
        entity.setDeltaMovement(Vec3.ZERO);
        s.overworld().addFreshEntity(entity);
    }

    private static SpoutBlockEntity spout(MinecraftServer s) {
        return (SpoutBlockEntity) s.overworld().getBlockEntity(SPOUT);
    }

    private static ItemDrainBlockEntity drain(MinecraftServer s) {
        return (ItemDrainBlockEntity) s.overworld().getBlockEntity(DRAIN);
    }

    private static DepotBlockEntity depot(MinecraftServer s, BlockPos pos) {
        return (DepotBlockEntity) s.overworld().getBlockEntity(pos);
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

    private static List<String> scene() {
        List<String> commands = new ArrayList<>(List.of(
            "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
            "gamemode creative @a",
            "fill -6 " + Y + " -6 12 " + Y + " 10 minecraft:smooth_stone",
            "fill -6 " + Y1 + " -6 12 " + (Y + 8) + " 10 minecraft:air",
            setblock(DEPOT, "create:depot"),
            setblock(SPOUT, "create:spout"),
            setblock(DRAIN, "create:item_drain"),
            setblock(AFTER_DRAIN, "create:depot"),
            setblock(BASIN, "create:basin"),
            setblock(PORT, "create_elsewhere:droneport"),
            setblock(CHAMBER, "create_elsewhere:cloning_chamber"),
            setblock(CHAMBER.above(), "create:andesite_funnel[facing=up]"),
            "tp @a 0 " + Y1 + " -4"));
        for (int i = 0; i < 4; i++)
            commands.add(setblock(SHOWCASE.east(2 * i), "create:depot"));
        return commands;
    }

    private static String setblock(BlockPos pos, String block) {
        return "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block;
    }

    private static void shot(ClientGameTestContext context, TestServerContext server, String name, Vec3 feet,
        Vec3 target) {
        server.runOnServer(s -> look(player(s), feet, target));
        context.waitTicks(30);
        context.takeScreenshot(name);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static void look(ServerPlayer player, Vec3 feet, Vec3 target) {
        Vec3 eye = feet.add(0, player.getEyeHeight(), 0);
        Vec3 d = target.subtract(eye);
        float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
        float pitch = (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(player.level(), feet.x, feet.y, feet.z, Set.of(), yaw, pitch, true);
    }
}
