package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.client.HoneyLook;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Honey sticks, slime bounces: the Honey Blob and its recipes, everything that sticks crafted with a Honey Blob
 * instead of a slimeball, no slimeball from dough, a chassis side made sticky with a Honey Blob (not a slimeball), and
 * the Honey Look pack recolouring the sticky faces (screenshots with the pack on and off).
 */
public class HoneyLookClientGameTest implements FabricClientGameTest {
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
                "fill -8 " + Y + " -4 8 " + (Y + 6) + " 8 minecraft:air",
                "fill -8 " + Y + " -4 8 " + Y + " 8 minecraft:smooth_stone",
                // the sticky faces, turned to the camera
                "setblock -4 " + (Y + 1) + " 0 minecraft:sticky_piston[facing=south]",
                "setblock -2 " + (Y + 1) + " 0 create:sticky_mechanical_piston[facing=south]",
                "setblock 0 " + (Y + 1) + " 0 create:sticker[facing=south]",
                "setblock 2 " + (Y + 1) + " 0 create:linear_chassis[axis=z,sticky_top=true,sticky_bottom=true]",
                "setblock 4 " + (Y + 1) + " 0 create:radial_chassis[axis=y,sticky_south=true,sticky_west=true]",
                // made sticky below: with a slimeball (stays plain), with a Honey Blob
                "setblock -2 " + (Y + 1) + " -3 create:linear_chassis[axis=z]",
                "setblock 2 " + (Y + 1) + " -3 create:linear_chassis[axis=z]"))
                server.runCommand(command);
            context.waitTicks(5);

            String recipes = server.computeOnServer(s -> {
                RecipeManager manager = s.getRecipeManager();
                ServerLevel level = s.overworld();
                ItemStack blob = new ItemStack(StickyItems.HONEY_BLOB), slime = new ItemStack(Items.SLIME_BALL);
                List<String> wrong = new ArrayList<>();
                expect(wrong, "sticky piston from honey", craft(manager, level, 1, 2, blob, stack(Items.PISTON)),
                    Items.STICKY_PISTON, 1);
                expect(wrong, "no sticky piston from slime", craft(manager, level, 1, 2, slime, stack(Items.PISTON)),
                    Items.AIR, 0);
                expect(wrong, "sticky mechanical piston", craft(manager, level, 1, 2, blob, stack("create:mechanical_piston")),
                    item("create:sticky_mechanical_piston"), 1);
                expect(wrong, "no sticky mechanical piston from slime",
                    craft(manager, level, 1, 2, slime, stack("create:mechanical_piston")), Items.AIR, 0);
                ItemStack alloy = stack("create:andesite_alloy"), cobble = stack(Items.COBBLESTONE);
                expect(wrong, "sticker", craft(manager, level, 3, 2, alloy, blob, alloy, cobble, stack(Items.REDSTONE),
                    cobble), item("create:sticker"), 1);
                expect(wrong, "super glue", craft(manager, level, 2, 2, blob, stack("create:iron_sheet"),
                    stack(Items.IRON_NUGGET), blob), item("create:super_glue"), 1);
                expect(wrong, "no super glue from slime", craft(manager, level, 2, 2, slime, stack("create:iron_sheet"),
                    stack(Items.IRON_NUGGET), slime), Items.AIR, 0);
                expect(wrong, "frogport", craft(manager, level, 1, 3, blob, stack("create:item_vault"), alloy),
                    item("create:package_frogport"), 1);
                expect(wrong, "no slimeball from dough", craft(manager, level, 1, 2, stack("create:dough"),
                    stack("minecraft:lime_dye")), Items.AIR, 0);
                expect(wrong, "blob from a bottle", craft(manager, level, 1, 1, stack(Items.HONEY_BOTTLE)),
                    StickyItems.HONEY_BLOB, 1);
                Optional<RecipeHolder<CraftingRecipe>> bottle = manager.getRecipeFor(RecipeType.CRAFTING,
                    CraftingInput.of(1, 1, List.of(stack(Items.HONEY_BOTTLE))), level);
                if (bottle.isEmpty() || !bottle.get().value().getRemainingItems(CraftingInput.of(1, 1,
                    List.of(stack(Items.HONEY_BOTTLE)))).getFirst().is(Items.GLASS_BOTTLE))
                    wrong.add("the bottle comes back");
                expect(wrong, "honey block from 4 blobs", craft(manager, level, 2, 2, blob, blob, blob, blob),
                    Items.HONEY_BLOCK, 1);
                expect(wrong, "4 blobs from a honey block", craft(manager, level, 1, 1, stack(Items.HONEY_BLOCK)),
                    StickyItems.HONEY_BLOB, 4);
                if (manager.byKey(ResourceKey.create(Registries.RECIPE, CreateSticky.asResource("compacting/honey_blob")))
                    .isEmpty())
                    wrong.add("compacting 250 mB honey");
                return String.join(", ", wrong);
            });
            check(failures, recipes.isEmpty(), "recipes take a Honey Blob, not a slimeball; wrong: " + recipes);

            // a slimeball doesn't make a chassis side sticky any more, a Honey Blob does
            String chassis = server.computeOnServer(s -> {
                ServerLevel level = s.overworld();
                ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
                return stick(level, player, new BlockPos(-2, Y + 1, -3), Items.SLIME_BALL) + " "
                    + stick(level, player, new BlockPos(2, Y + 1, -3), StickyItems.HONEY_BLOB);
            });
            check(failures, chassis.equals("false true"), "slimeball / Honey Blob on a chassis side: " + chassis);

            server.runOnServer(s -> {
                ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
                int slot = 0;
                for (Item item : List.of(StickyItems.HONEY_BLOB, Items.SLIME_BALL, item("create:super_glue"),
                    Items.STICKY_PISTON, item("create:sticky_mechanical_piston"), item("create:sticker"),
                    Items.HONEY_BOTTLE, Items.HONEY_BLOCK))
                    player.getInventory().setItem(slot++, new ItemStack(item));
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.teleportTo(s.overworld(), 0.5, Y + 1.2, 6.5, Set.of(), 180, 14, true);
            });
            context.runOnClient(mc -> {
                if (mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
            context.waitTicks(30);
            clearScreen(context);
            check(failures, context.computeOnClient(mc -> HoneyLook.active()), "Honey Look is on by default");
            context.takeScreenshot("honey_look_on");
            // the Sticker up close: its sticky face is a honey block
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 0.5, Y + 0.6, 2.3,
                Set.of(), 180, 20, true));
            context.waitTicks(10);
            context.takeScreenshot("honey_look_sticker");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 0.5, Y + 1.2, 6.5,
                Set.of(), 180, 14, true));
            context.waitTicks(10);

            // switch the pack off: everything sticky is slime-green again, the Honey Blob stays honey
            AtomicReference<CompletableFuture<Void>> reload = new AtomicReference<>();
            String pack = context.computeOnClient(mc -> {
                String id = mc.getResourcePackRepository().getAvailableIds().stream()
                    .filter(name -> name.contains("honey_look")).findFirst().orElse("");
                mc.getResourcePackRepository().removePack(id);
                reload.set(mc.reloadResourcePacks());
                return id;
            });
            context.waitFor(mc -> reload.get().isDone() && mc.gui.overlay() == null, 2400);
            context.waitTicks(20);
            clearScreen(context);
            check(failures, !pack.isEmpty() && !context.computeOnClient(mc -> HoneyLook.active()),
                "Honey Look switched off (" + pack + ")");
            context.takeScreenshot("honey_look_off");
            context.runOnClient(mc -> mc.getResourcePackRepository().addPack(pack));
        }
        if (!failures.isEmpty())
            throw new AssertionError("Honey look test failed: " + failures);
        LOGGER.info("Honey look test passed");
    }

    /** No chat lines or recipe toasts over the scene. */
    private static void clearScreen(ClientGameTestContext context) {
        context.runOnClient(mc -> {
            mc.gui.hud.getChat().clearMessages(false);
            mc.gui.toastManager().clear();
        });
        context.waitTicks(5);
    }

    /** Uses the item on the chassis' south side; whether that side is sticky afterwards. */
    private static boolean stick(ServerLevel level, ServerPlayer player, BlockPos pos, Item item) {
        ItemStack stack = new ItemStack(item);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockState state = level.getBlockState(pos);
        state.useItemOn(stack, level, player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0, 0.5), Direction.SOUTH, pos, false));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        BlockState after = level.getBlockState(pos);
        return after.getProperties().stream().filter(p -> p instanceof BooleanProperty && p.getName().startsWith("sticky"))
            .anyMatch(p -> after.getValue((BooleanProperty) p));
    }

    private static ItemStack craft(RecipeManager manager, ServerLevel level, int width, int height, ItemStack... grid) {
        CraftingInput input = CraftingInput.of(width, height, List.of(grid));
        return manager.getRecipeFor(RecipeType.CRAFTING, input, level).map(recipe -> recipe.value().assemble(input))
            .orElse(ItemStack.EMPTY);
    }

    private static void expect(List<String> wrong, String what, ItemStack result, Item item, int count) {
        if (!result.is(item) || result.getCount() != count)
            wrong.add(what + " (got " + result + ")");
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    private static ItemStack stack(String id) {
        return new ItemStack(item(id));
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
