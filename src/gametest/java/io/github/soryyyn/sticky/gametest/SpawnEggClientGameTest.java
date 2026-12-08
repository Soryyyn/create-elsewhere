package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.bee.Bees;
import io.github.soryyyn.sticky.bee.CagedBeeItem;
import io.github.soryyyn.sticky.registry.StickyCreativeTab;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Bee spawn eggs, the creative tab and the Caged Bee's name: each variant's egg hatches a bee of that variant; the
 * Sticky Situation tab has the eggs and the vanilla things the mod works with but no caged bees, and the eggs also sit
 * next to vanilla's bee egg; a Caged Bee is called Caged Bee and its tooltip says which bee is inside.
 */
public class SpawnEggClientGameTest implements FabricClientGameTest {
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
                "fill -12 " + Y + " -4 12 " + (Y + 6) + " 14 minecraft:air",
                "fill -12 " + Y + " -4 12 " + Y + " 14 minecraft:smooth_stone"))
                server.runCommand(command);
            context.waitTicks(5);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
                int x = -9;
                for (Map.Entry<BeeVariant, SpawnEggItem> egg : StickyItems.BEE_SPAWN_EGGS.entrySet()) {
                    BlockPos floor = new BlockPos(x, Y, 0);
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(egg.getValue()));
                    player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false)));
                    List<Bee> bees = level.getEntitiesOfClass(Bee.class, new AABB(floor.above()).inflate(0.5));
                    BeeVariant hatched = bees.isEmpty() ? null : Bees.variant(bees.getFirst());
                    check(failures, hatched == egg.getKey(), egg.getKey() + " egg hatches a " + egg.getKey() + " bee: "
                        + hatched);
                    bees.forEach(bee -> bee.setNoAi(true));
                    x += 2;
                }
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                int slot = 0;
                for (SpawnEggItem egg : StickyItems.BEE_SPAWN_EGGS.values())
                    player.getInventory().setItem(slot++, new ItemStack(egg));
            });
            // the hatched bees from in front, the eggs in the hotbar
            server.runOnServer(s -> {
                ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.teleportTo(s.overworld(), -1, Y + 0.6, 5.5, Set.of(), 180, 6, true);
            });
            context.runOnClient(mc -> {
                if (mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
            context.waitTicks(30);
            context.takeScreenshot("bee_spawn_eggs");

            String cage = context.computeOnClient(mc -> {
                ItemStack caged = CagedBeeItem.of(BeeVariant.SCULK);
                return caged.getHoverName().getString() + " | " + caged.getTooltipLines(Item.TooltipContext.EMPTY,
                    mc.player, TooltipFlag.NORMAL).stream().map(line -> line.getString()).collect(Collectors.joining(" | "));
            });
            check(failures, cage.startsWith("Caged Bee | ") && cage.contains("Inside: Sculk Bee"),
                "a Caged Bee is called Caged Bee and says which bee is inside: " + cage);

            String tabs = context.computeOnClient(mc -> {
                CreativeModeTabs.tryRebuildTabContents(mc.player.connection.enabledFeatures(), true,
                    mc.level.registryAccess());
                CreativeModeTab ours = BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(StickyCreativeTab.MAIN);
                List<Item> items = ours.getDisplayItems().stream().map(ItemStack::getItem).toList();
                List<Item> eggs = BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(CreativeModeTabs.SPAWN_EGGS)
                    .getDisplayItems().stream().map(ItemStack::getItem).toList();
                int bee = eggs.indexOf(Items.BEE_SPAWN_EGG);
                boolean next = bee >= 0 && eggs.size() > bee + 1
                    && StickyItems.BEE_SPAWN_EGGS.containsValue(eggs.get(bee + 1));
                return items.containsAll(StickyItems.BEE_SPAWN_EGGS.values()) + " " + items.contains(Items.BEE_SPAWN_EGG)
                    + " " + items.containsAll(List.of(Items.HONEY_BLOCK, Items.BEEHIVE, Items.BEE_NEST, Items.HONEY_BOTTLE))
                    + " " + items.contains(StickyItems.BEE_CAGE) + " " + !items.contains(StickyItems.CAGED_BEE) + " " + next;
            });
            check(failures, tabs.equals("true true true true true true"),
                "tab has eggs, vanilla bee egg, honey things, the empty cage, no caged bees; eggs next to vanilla's: " + tabs);

            context.runOnClient(mc -> {
                CreativeModeInventoryScreen screen = new CreativeModeInventoryScreen(mc.player,
                    mc.player.connection.enabledFeatures(), true);
                mc.gui.setScreen(screen);
                ((FabricCreativeModeInventoryScreen) screen).setSelectedTab(
                    BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(StickyCreativeTab.MAIN));
            });
            context.waitTicks(10);
            context.takeScreenshot("creative_tab");
            context.runOnClient(mc -> mc.gui.setScreen(null));
        }
        if (!failures.isEmpty())
            throw new AssertionError("Spawn egg test failed: " + failures);
        LOGGER.info("Spawn egg test passed");
    }

    private static void check(List<String> failures, boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
