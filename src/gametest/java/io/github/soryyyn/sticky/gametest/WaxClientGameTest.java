package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.catnip.data.Couple;
import com.zurrtum.create.content.fluids.potion.PotionFluidHandler;
import com.zurrtum.create.content.fluids.transfer.FillingRecipe;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.kinetics.deployer.DeployerBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.logistics.depot.DepotBehaviour;
import com.zurrtum.create.content.redstone.link.RedstoneLinkBlockEntity;
import com.zurrtum.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import com.zurrtum.create.content.redstone.link.ServerLinkBehaviour;
import com.zurrtum.create.content.redstone.link.controller.LinkedControllerServerHandler;
import com.zurrtum.create.foundation.fluid.FluidIngredient;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.honey.StickyFluids;
import io.github.soryyyn.sticky.mixin.CopperGolemAccessor;
import io.github.soryyyn.sticky.registry.StickyBlocks;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import io.github.soryyyn.sticky.registry.StickyItems;
import io.github.soryyyn.sticky.wax.CylinderPlayerBlockEntity;
import io.github.soryyyn.sticky.wax.WaxRecorderBlockEntity;
import io.github.soryyyn.sticky.wax.WaxRecording;
import io.github.soryyyn.sticky.copper.QuickOxItem;
import io.github.soryyyn.sticky.copper.QuickOxUses;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Step 2, wax: Molten Wax and its recipes; Quick Ox on copper (one block, the 3x3 patch, the copper golem; waxed
 * copper doesn't age); a Linked Controller recorded onto a Wax Cylinder, played back on Redstone Link at the recorded speed
 * and twice as fast, silent when stopped; a Deployer copying the cylinder onto a blank one. Screenshots of the scene,
 * the machines up close and the Frogport's honey tongue tip.
 */
public class WaxClientGameTest implements FabricClientGameTest {
    /** Ticks of a spray close-up, a screenshot each. */
    private static final int SPRAY_FRAMES = 20;
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final BlockPos RECORDER = new BlockPos(-6, Y + 1, 0);
    private static final BlockPos PLAYER = new BlockPos(-3, Y + 1, 0);
    private static final BlockPos PLAYER_MOTOR = new BlockPos(-3, Y + 1, -1);
    private static final BlockPos LINK_0 = new BlockPos(-1, Y + 2, 0);
    private static final BlockPos LINK_1 = new BlockPos(0, Y + 2, 0);
    private static final BlockPos DEPOT = new BlockPos(3, Y + 1, 0);
    private static final BlockPos DEPLOYER = new BlockPos(3, Y + 3, 0);
    private static final Item RED_WOOL = BuiltInRegistries.ITEM.getValue(Identifier.parse("minecraft:red_wool"));
    private static final Item BLUE_WOOL = BuiltInRegistries.ITEM.getValue(Identifier.parse("minecraft:blue_wool"));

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
                "fill -9 " + (Y - 1) + " -6 9 " + (Y + 6) + " 9 minecraft:air",
                "fill -9 " + (Y - 1) + " -6 9 " + Y + " 9 minecraft:smooth_stone",
                // copper walls facing the camera: sprayed once, sprayed three times, waxed then sprayed
                "fill -7 " + (Y + 1) + " -3 -5 " + (Y + 3) + " -3 minecraft:copper_block",
                "fill -3 " + (Y + 1) + " -3 -1 " + (Y + 3) + " -3 minecraft:copper_block",
                "fill 1 " + (Y + 1) + " -3 3 " + (Y + 3) + " -3 minecraft:waxed_copper_block",
                // a pool of Molten Wax
                "fill 6 " + Y + " 0 7 " + Y + " 1 create_sticky:molten_wax",
                // the machines
                "setblock " + pos(RECORDER) + " create_sticky:wax_recorder[facing=south]",
                "setblock " + pos(PLAYER) + " create_sticky:cylinder_player[facing=south]",
                "setblock " + pos(PLAYER_MOTOR) + " create:creative_motor[facing=south]",
                "setblock " + pos(LINK_0.below()) + " minecraft:redstone_lamp",
                "setblock " + pos(LINK_1.below()) + " minecraft:redstone_lamp",
                "setblock " + pos(LINK_0) + " create:redstone_link[facing=up,receiver=true]{}",
                "setblock " + pos(LINK_1) + " create:redstone_link[facing=up,receiver=true]{}",
                "setblock " + pos(DEPOT) + " create:depot",
                "setblock " + pos(DEPLOYER) + " create:deployer[facing=down,axis_along_first=true]",
                "setblock " + pos(DEPLOYER.east()) + " create:creative_motor[facing=west]",
                "summon minecraft:copper_golem 5.5 " + (Y + 1) + " -2.5 {NoAI:1b,Rotation:[0f,0f]}"))
                server.runCommand(command);
            context.waitTicks(5);

            String recipes = server.computeOnServer(s -> {
                RecipeManager manager = s.getRecipeManager();
                ServerLevel level = s.overworld();
                List<String> missing = new ArrayList<>();
                for (String id : List.of("mixing/molten_wax", "compacting/blank_wax_cylinder",
                    "filling/quick_ox", "filling/quick_ox_from_long_swiftness", "filling/quick_ox_from_strong_swiftness",
                    "deploying/copy_wax_cylinder"))
                    if (manager.byKey(ResourceKey.create(Registries.RECIPE, CreateSticky.asResource(id))).isEmpty())
                        missing.add(id);
                // Quick Ox fills with Swiftness poured in from bottles, not with water or another potion
                FluidIngredient oxFluid = manager.byKey(ResourceKey.create(Registries.RECIPE,
                        CreateSticky.asResource("filling/quick_ox"))).map(r -> ((FillingRecipe) r.value()).fluidIngredient())
                    .orElse(null);
                if (oxFluid == null || !oxFluid.test(PotionFluidHandler.getFluidFromPotionItem(
                    PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS)))
                    || oxFluid.test(PotionFluidHandler.getFluidFromPotionItem(
                    PotionContents.createItemStack(Items.POTION, Potions.LEAPING)))
                    || oxFluid.test(new FluidStack(Fluids.WATER, 81000)))
                    missing.add("quick ox takes swiftness only");
                expect(missing, "spray bottle", craft(manager, level, stack(Items.GLASS_BOTTLE),
                    stack(Items.COPPER_NUGGET), stack(Items.COPPER_NUGGET)), StickyItems.SPRAY_BOTTLE);
                expect(missing, "wax recorder", craft(manager, level, stack("create:brass_casing"),
                    stack("create:redstone_link"), stack(Items.IRON_NUGGET)), StickyItems.WAX_RECORDER);
                expect(missing, "cylinder player", craft(manager, level, stack("create:brass_casing"),
                    stack("create:redstone_link"), stack("create:shaft")), StickyItems.CYLINDER_PLAYER);
                return String.join(", ", missing);
            });
            check(failures, recipes.isEmpty(), "wax recipes; wrong: " + recipes);

            // uses: 50, 75 or 100 by the Swiftness filled in, one less per use, the empty bottle after the last
            String uses = server.computeOnServer(s -> {
                StringBuilder out = new StringBuilder();
                for (String id : List.of("filling/quick_ox", "filling/quick_ox_from_strong_swiftness",
                    "filling/quick_ox_from_long_swiftness")) {
                    ItemStack filled = s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,
                        CreateSticky.asResource(id))).map(r -> ((FillingRecipe) r.value()).result().create())
                        .orElse(ItemStack.EMPTY);
                    QuickOxUses full = QuickOxItem.uses(filled);
                    out.append(full.left()).append('/').append(full.full()).append(' ');
                }
                ItemStack spray = new ItemStack(StickyItems.QUICK_OX);
                ItemStack once = StickyItems.QUICK_OX.useUp(spray);
                ItemStack last = spray.copy();
                last.set(StickyDataComponents.QUICK_OX_USES, new QuickOxUses(1, 100));
                return out + "" + QuickOxItem.uses(once).left() + "/" + QuickOxItem.uses(once).full() + " "
                    + BuiltInRegistries.ITEM.getKey(StickyItems.QUICK_OX.useUp(last).getItem()).getPath();
            });
            check(failures, uses.equals("50/50 75/75 100/100 49/50 spray_bottle"),
                "filled 50/75/100, one less per use, then empty: " + uses);

            // copper: the 3x3 patch sprayed once, another three times, a waxed one doesn't age
            String copper = server.computeOnServer(s -> {
                ServerLevel level = s.overworld();
                ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
                player.setShiftKeyDown(true);
                use(level, player, StickyItems.QUICK_OX, new BlockPos(-6, Y + 2, -3));
                for (int i = 0; i < 3; i++)
                    use(level, player, StickyItems.QUICK_OX, new BlockPos(-2, Y + 2, -3));
                use(level, player, StickyItems.QUICK_OX, new BlockPos(2, Y + 2, -3));
                player.setShiftKeyDown(false);
                // one block alone
                level.setBlockAndUpdate(new BlockPos(-8, Y + 1, -3), BuiltInRegistries.BLOCK.getValue(Identifier.parse("minecraft:copper_block")).defaultBlockState());
                use(level, player, StickyItems.QUICK_OX, new BlockPos(-8, Y + 1, -3));
                return wall(level, -6) + " " + wall(level, -2) + " " + wall(level, 2) + " "
                    + name(level.getBlockState(new BlockPos(-8, Y + 1, -3)).getBlock()) + " "
                    + name(level.getBlockState(new BlockPos(-8, Y + 2, -3)).getBlock());
            });
            check(failures, copper.equals("exposed_copper oxidized_copper waxed_copper_block exposed_copper air"),
                "3x3 sprayed once / three times / waxed then sprayed, one block alone: " + copper);

            // the copper golem: sprayed twice ages it two stages, a honeycomb waxes it, then spraying does nothing
            String golem = server.computeOnServer(s -> {
                ServerLevel level = s.overworld();
                ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
                CopperGolem copperGolem = level.getEntitiesOfClass(CopperGolem.class, new AABB(-9, Y, -6, 9, Y + 6, 9))
                    .getFirst();
                StringBuilder out = new StringBuilder();
                for (Item item : List.of(StickyItems.QUICK_OX, StickyItems.QUICK_OX, Items.HONEYCOMB,
                    StickyItems.QUICK_OX)) {
                    ItemStack stack = new ItemStack(item);
                    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                    InteractionResult result = item == Items.HONEYCOMB
                        ? copperGolem.mobInteract(player, InteractionHand.MAIN_HAND)
                        : item.interactLivingEntity(stack, player, copperGolem, InteractionHand.MAIN_HAND);
                    out.append(result.consumesAction() ? "y" : "n");
                }
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                return out + " " + copperGolem.getWeatherState() + " "
                    + (((CopperGolemAccessor) copperGolem).createSticky$nextWeatheringTick() == -2);
            });
            check(failures, golem.equals("yyyn WEATHERED true"), "golem sprayed, sprayed, waxed, sprayed: " + golem);

            // record: two buttons of a Linked Controller, one after the other
            ItemStack controller = stack("create:linked_controller");
            List<ItemStack> frequencies = new ArrayList<>();
            for (int slot = 0; slot < 12; slot++)
                frequencies.add(slot < 2 ? stack(RED_WOOL) : slot < 4 ? stack(BLUE_WOOL) : ItemStack.EMPTY);
            controller.set(AllDataComponents.LINKED_CONTROLLER_ITEMS, ItemContainerContents.fromItems(frequencies));
            Couple<Frequency> red = Couple.create(Frequency.of(stack(RED_WOOL)), Frequency.of(stack(RED_WOOL)));
            Couple<Frequency> blue = Couple.create(Frequency.of(stack(BLUE_WOOL)),
                Frequency.of(stack(BLUE_WOOL)));
            String armed = server.computeOnServer(s -> {
                ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
                WaxRecorderBlockEntity recorder = recorder(s);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(StickyItems.BLANK_WAX_CYLINDER));
                recorder.use(player, InteractionHand.MAIN_HAND, player.getMainHandItem());
                recorder.use(player, InteractionHand.MAIN_HAND, controller);
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                return recorder.cylinder().getItem() + " " + recorder.armed() + " " + recorder.recording();
            });
            check(failures, armed.endsWith("true false") && armed.contains("blank_wax_cylinder"),
                "recorder armed, waiting for the first press: " + armed);
            context.waitTicks(15);
            press(context, server, red, true);
            context.waitTicks(10);
            press(context, server, red, false);
            context.waitTicks(10);
            press(context, server, blue, true);
            context.waitTicks(10);
            press(context, server, blue, false);
            context.waitTicks(10);
            String recorded = server.computeOnServer(s -> {
                ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
                WaxRecorderBlockEntity recorder = recorder(s);
                recorder.use(player, InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                WaxRecording recording = recorder.cylinder().get(StickyDataComponents.WAX_RECORDING);
                return recording == null ? "none" : recording.presses() + " " + recording.length() + " "
                    + recording.channel(0).equals(red) + " " + recording.channel(1).equals(blue) + " "
                    + recording.changes();
            });
            String[] parts = recorded.split(" ");
            int length = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
            check(failures, recorded.startsWith("2 ") && length >= 35 && length <= 50 && recorded.contains("true true"),
                "recorded two presses over about 40 ticks: " + recorded);

            // play it: links light up in the recorded rhythm
            String scene = server.computeOnServer(s -> s.overworld().getBlockState(LINK_0) + " "
                + s.overworld().getBlockEntity(LINK_0) + " " + s.overworld().getBlockState(PLAYER));
            LOGGER.info("scene: {}", scene);
            ItemStack master = server.computeOnServer(s -> recorder(s).cylinder().copy());
            server.runOnServer(s -> {
                ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
                motor(s, PLAYER_MOTOR).generatedSpeed.setValue(32);
                frequency(s, LINK_0, RED_WOOL);
                frequency(s, LINK_1, BLUE_WOOL);
                cylinderPlayer(s).use(player, InteractionHand.MAIN_HAND, master.copy());
            });
            int period32 = period(context, server, LINK_0, 140);
            check(failures, Math.abs(period32 - length) <= 3, "loop at 32 RPM takes " + period32 + " ticks (recorded "
                + length + ")");
            boolean blueToo = waitOnServer(context, server, s -> signal(s, LINK_1) > 0, 60);
            check(failures, blueToo, "the second button plays on its own frequency");
            boolean lit = waitOnServer(context, server, s -> s.overworld().getBlockState(LINK_1.below())
                .getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT), 3);
            check(failures, lit, "its link lights the lamp under it");
            server.runOnServer(s -> motor(s, PLAYER_MOTOR).generatedSpeed.setValue(64));
            context.waitTicks(10);
            int period64 = period(context, server, LINK_0, 100);
            check(failures, Math.abs(period64 - length / 2) <= 3, "loop at 64 RPM takes " + period64 + " ticks");

            // copy: the Deployer presses the master onto a blank on the depot, and keeps the master
            server.runOnServer(s -> {
                motor(s, DEPLOYER.east()).generatedSpeed.setValue(64);
                DeployerBlockEntity deployer = (DeployerBlockEntity) s.overworld().getBlockEntity(DEPLOYER);
                deployer.getPlayer().cast().setItemInHand(InteractionHand.MAIN_HAND, master.copy());
                deployer.heldItem = deployer.getPlayer().cast().getMainHandItem();
                BlockEntityBehaviour.get(s.overworld(), DEPOT, DepotBehaviour.TYPE)
                    .insert(new TransportedItemStack(new ItemStack(StickyItems.BLANK_WAX_CYLINDER)), false);
            });
            boolean copied = waitOnServer(context, server, s -> {
                ItemStack held = BlockEntityBehaviour.get(s.overworld(), DEPOT, DepotBehaviour.TYPE).getHeldItemStack();
                return held.is(StickyItems.WAX_CYLINDER)
                    && master.get(StickyDataComponents.WAX_RECORDING).equals(held.get(StickyDataComponents.WAX_RECORDING));
            }, 200);
            String kept = server.computeOnServer(s -> {
                DeployerBlockEntity deployer = (DeployerBlockEntity) s.overworld().getBlockEntity(DEPLOYER);
                return String.valueOf(deployer.getPlayer().cast().getMainHandItem().has(StickyDataComponents.WAX_RECORDING));
            });
            check(failures, copied && kept.equals("true"), "deployer copied the cylinder (kept master: " + kept + ")");

            // the scene
            server.runOnServer(s -> {
                ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
                int slot = 0;
                for (ItemStack item : List.of(new ItemStack(StickyItems.QUICK_OX),
                    new ItemStack(StickyItems.SPRAY_BOTTLE), new ItemStack(StickyFluids.MOLTEN_WAX_BUCKET),
                    new ItemStack(StickyItems.BLANK_WAX_CYLINDER), master.copy(), new ItemStack(StickyItems.WAX_RECORDER),
                    new ItemStack(StickyItems.CYLINDER_PLAYER)))
                    player.getInventory().setItem(slot++, item);
                motor(s, PLAYER_MOTOR).generatedSpeed.setValue(16);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.teleportTo(s.overworld(), 0.5, Y + 2.6, 9.5, Set.of(), 180, 16, true);
            });
            context.runOnClient(mc -> {
                if (mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
                mc.player.getInventory().setSelectedSlot(6);
            });
            context.waitTicks(30);
            clearScreen(context);
            waitOnServer(context, server, s -> s.overworld().getBlockState(LINK_0.below())
                .getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT), 120);
            context.waitTicks(2);
            context.takeScreenshot("wax_scene");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), -3.5, Y + 2.4,
                4.2, Set.of(), 180, 24, true));
            context.waitTicks(10);
            waitOnServer(context, server, s -> s.overworld().getBlockState(LINK_1.below())
                .getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT), 120);
            context.waitTicks(2);
            context.takeScreenshot("wax_machines");

            // stopped: every button let go
            server.runOnServer(s -> motor(s, PLAYER_MOTOR).generatedSpeed.setValue(0));
            context.waitTicks(10);
            String silent = server.computeOnServer(s -> signal(s, LINK_0) + " " + signal(s, LINK_1) + " "
                + cylinderPlayer(s).mask());
            check(failures, silent.equals("0 0 0"), "stopped player is silent: " + silent);

            // Quick Ox close-up, a frame a tick: one spray on the lone copper block, then the 3x3 wall beside it
            // sneaking; the drops fly from the bottle in hand to the copper
            BlockPos lone = new BlockPos(-8, Y + 1, -3);
            context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
            String sprayed = sprayClip(context, server, -7.5, Y + 1.4, 0.6, 35, lone, false, "wax_spray_one");
            check(failures, sprayed.equals("weathered_copper"), "the close-up spray aged the block: " + sprayed);
            String patch = sprayClip(context, server, -5.5, Y + 2.1, 1.2, 5, new BlockPos(-6, Y + 2, -3), true,
                "wax_spray_patch");
            String wall = server.computeOnServer(s -> wall(s.overworld(), -6));
            check(failures, wall.equals("weathered_copper"), "the sneaking spray aged the whole 3x3 wall: " + wall);

        }
        if (!failures.isEmpty())
            throw new AssertionError("Wax test failed: " + failures);
        LOGGER.info("Wax test passed");
    }

    private static String pos(BlockPos pos) {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }

    /**
     * Stands the player at x, y, z looking north (pitch down), sprays the block's south face with the Quick Ox in hand
     * (sneaking: the 3x3 patch) and takes a screenshot a tick for {@link #SPRAY_FRAMES} ticks. The block it ends as.
     */
    private static String sprayClip(ClientGameTestContext context, TestServerContext server, double x, double y,
        double z, float pitch, BlockPos pos, boolean sneak, String name) {
        server.runOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            player.getInventory().setItem(0, new ItemStack(StickyItems.QUICK_OX));
            player.teleportTo(s.overworld(), x, y, z, Set.of(), 180, pitch, true);
        });
        context.waitTicks(15);
        String block = server.computeOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            player.setShiftKeyDown(sneak);
            StickyItems.QUICK_OX.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0, 0.5), Direction.SOUTH, pos, false)));
            player.setShiftKeyDown(false);
            return name(s.overworld().getBlockState(pos).getBlock());
        });
        for (int frame = 0; frame < SPRAY_FRAMES; frame++) {
            context.waitTick();
            context.takeScreenshot(String.format(java.util.Locale.ROOT, "%s_%02d", name, frame));
        }
        return block;
    }

    /** Uses the item on the block's south face (the one facing the camera). */
    private static void use(ServerLevel level, ServerPlayer player, Item item, BlockPos pos) {
        ItemStack stack = new ItemStack(item);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        item.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0, 0.5), Direction.SOUTH, pos, false)));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    /** The 3x3 wall centred on x: its block if all nine are the same, else "mixed". */
    private static String wall(ServerLevel level, int x) {
        Block block = level.getBlockState(new BlockPos(x, Y + 2, -3)).getBlock();
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = 1; dy <= 3; dy++)
                if (!level.getBlockState(new BlockPos(x + dx, Y + dy, -3)).is(block))
                    return "mixed";
        return name(block);
    }

    private static String name(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).getPath();
    }

    private static void press(ClientGameTestContext context, TestServerContext server, Couple<Frequency> channel,
        boolean pressed) {
        server.runOnServer(s -> LinkedControllerServerHandler.receivePressed(s.overworld(), RECORDER.above(),
            s.getPlayerList().getPlayers().getFirst().getUUID(), List.of(channel), pressed));
    }

    private static WaxRecorderBlockEntity recorder(MinecraftServer server) {
        return (WaxRecorderBlockEntity) server.overworld().getBlockEntity(RECORDER);
    }

    private static CylinderPlayerBlockEntity cylinderPlayer(MinecraftServer server) {
        return (CylinderPlayerBlockEntity) server.overworld().getBlockEntity(PLAYER);
    }

    private static CreativeMotorBlockEntity motor(MinecraftServer server, BlockPos pos) {
        return (CreativeMotorBlockEntity) server.overworld().getBlockEntity(pos);
    }

    private static void frequency(MinecraftServer server, BlockPos link, Item item) {
        ServerLinkBehaviour behaviour = BlockEntityBehaviour.get(server.overworld(), link, ServerLinkBehaviour.TYPE);
        if (behaviour == null)
            throw new AssertionError("no link behaviour at " + link + ": " + server.overworld().getBlockState(link));
        behaviour.setFrequency(true, new ItemStack(item));
        behaviour.setFrequency(false, new ItemStack(item));
    }

    private static int signal(MinecraftServer server, BlockPos link) {
        return ((RedstoneLinkBlockEntity) server.overworld().getBlockEntity(link)).getReceivedSignal();
    }

    /** Ticks between the first two times the link switches on, or -1. */
    private static int period(ClientGameTestContext context, TestServerContext server, BlockPos link, int ticks) {
        List<Integer> rises = new ArrayList<>();
        boolean last = true;
        for (int tick = 0; tick < ticks && rises.size() < 2; tick++) {
            boolean on = server.computeOnServer(s -> signal(s, link) > 0);
            if (on && !last)
                rises.add(tick);
            last = on;
            context.waitTick();
        }
        return rises.size() < 2 ? -1 : rises.get(1) - rises.get(0);
    }

    private static boolean waitOnServer(ClientGameTestContext context, TestServerContext server,
        Predicate<MinecraftServer> done, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            if (server.computeOnServer(done::test))
                return true;
            context.waitTick();
        }
        return false;
    }

    /** No chat lines or recipe toasts over the scene. */
    private static void clearScreen(ClientGameTestContext context) {
        context.runOnClient(mc -> {
            mc.gui.hud.getChat().clearMessages(false);
            mc.gui.toastManager().clear();
        });
        context.waitTicks(5);
    }

    private static ItemStack craft(RecipeManager manager, ServerLevel level, ItemStack... ingredients) {
        CraftingInput input = CraftingInput.of(ingredients.length, 1, List.of(ingredients));
        return manager.getRecipeFor(RecipeType.CRAFTING, input, level).map(recipe -> recipe.value().assemble(input))
            .orElse(ItemStack.EMPTY);
    }

    private static void expect(List<String> wrong, String what, ItemStack result, Item item) {
        if (!result.is(item))
            wrong.add(what + " (got " + result + ")");
    }

    private static ItemStack stack(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)));
    }

    private static ItemStack stack(Item item) {
        return new ItemStack(item);
    }

    private static void check(List<String> failures, boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
