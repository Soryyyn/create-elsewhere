package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.kinetics.mixer.PotionRecipe;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.elsewhere.depths.VoidResistance;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.BrewingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.slf4j.Logger;

/**
 * A Potion of Void Resistance is brewed from a Plumbglobe, longer with redstone, as a splash and a lingering one, and in
 * Create's Mixer. With it the void does a survival player no harm, and it runs out as many times faster as the void pulls
 * where they are, on the screen too, but at normal speed over the islands, in the Overworld and in a Void Dome. It creaks
 * in the last seconds, and then the void kills again. Screenshots: void_resistance_hud, void_resistance_inventory.
 */
public class VoidResistanceClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int X = 800, Z = 800, FULL = 9600;

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_weather false", "gamerule spawn_mobs false", "gamerule natural_health_regeneration false",
                "gamemode creative @a"))
                server.runCommand(command);
            context.waitTicks(20);
            brewed(server);
            told(context);
            runsOut(context, server, Level.OVERWORLD, 200, 1);
            runsOut(context, server, Level.END, 100, 1);
            runsOut(context, server, Level.END, -64, 2.125F);
            runsOut(context, server, Level.END, -128, 3.25F);
            runsOut(context, server, Level.END, -320, 6.625F);
            runsOut(context, server, Level.END, -500, 1 + 9 * 500 / 512F);
            inDome(context, server);
            protects(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Void Resistance test failed: " + failures);
    }

    private void brewed(TestServerContext server) {
        // Arrange
        ItemStack globe = new ItemStack(DepthsBlocks.PLUMBGLOBE), redstone = new ItemStack(Items.REDSTONE);

        for (Item bottle : List.of(Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION)) {
            // Act
            ItemStack made = brew(server, PotionContents.createItemStack(bottle, Potions.AWKWARD), globe);
            ItemStack longer = brew(server, made, redstone);

            // Assert
            check(is(made, bottle, VoidResistance.POTION), "an Awkward " + bottle + " and a Plumbglobe make " + made);
            check(is(longer, bottle, VoidResistance.LONG_POTION), "redstone makes it longer: " + longer);
        }
        for (Holder<Potion> potion : List.of(VoidResistance.POTION, VoidResistance.LONG_POTION)) {
            // Act
            ItemStack splash = brew(server, PotionContents.createItemStack(Items.POTION, potion), new ItemStack(Items.GUNPOWDER));
            ItemStack lingering = brew(server, splash, new ItemStack(Items.DRAGON_BREATH));

            // Assert
            check(is(splash, Items.SPLASH_POTION, potion) && is(lingering, Items.LINGERING_POTION, potion),
                "gunpowder and Dragon's Breath make " + splash + " and " + lingering);
        }
        List<String> mixed = server.computeOnServer(s -> s.getRecipeManager().getRecipes().stream().map(RecipeHolder::value)
            .filter(recipe -> recipe instanceof PotionRecipe mixing && mixing.ingredient().test(globe))
            .map(recipe -> String.valueOf(((PotionRecipe) recipe).result().get(DataComponents.POTION_CONTENTS))).toList());
        check(mixed.size() == 3 && mixed.stream().allMatch(result -> result.contains("void_resistance")),
            "Create's Mixer makes it from a Plumbglobe too, one recipe a bottle: " + mixed);
    }

    private static ItemStack brew(TestServerContext server, ItemStack bottle, ItemStack reagent) {
        BrewingInput input = new BrewingInput(bottle, reagent);
        return server.computeOnServer(s -> s.getRecipeManager().getRecipeFor(RecipeType.BREWING, input, s.overworld())
            .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY));
    }

    private static boolean is(ItemStack stack, Item bottle, Holder<Potion> potion) {
        return stack.is(bottle) && stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(potion);
    }

    private void told(ClientGameTestContext context) {
        // Act
        List<String> lines = context.computeOnClient(mc -> PotionContents.createItemStack(Items.POTION, VoidResistance.POTION)
            .getTooltipLines(Item.TooltipContext.of(mc.level), mc.player, TooltipFlag.NORMAL).stream().map(line -> line.getString()).toList());

        // Assert
        check(lines.equals(List.of("Potion of Void Resistance", "Void Resistance (08:00)", "Runs out faster deeper in the void")), "its tooltip: " + lines);
    }

    private void runsOut(ClientGameTestContext context, TestServerContext server, ResourceKey<Level> dimension, int y, float speed) {
        // Arrange
        stand(context, server, dimension, y);
        give(server, FULL);
        context.waitTicks(2);
        int before = left(server);

        // Act
        context.waitTicks(100);

        // Assert
        int gone = before - left(server), wanted = Math.round(100 * speed);
        check(Math.abs(gone - wanted) <= 2 + speed, "at y " + y + " in " + dimension.identifier().getPath() + " 100 ticks take " + gone + ", should be " + wanted);
        int shown = context.computeOnClient(mc -> mc.player.getEffect(VoidResistance.EFFECT).getDuration());
        check(Math.abs(shown - left(server)) <= 3 * speed, "and the screen shows the same: " + shown + " of " + left(server));
    }

    private void inDome(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        stand(context, server, Level.END, -200);
        BlockPos dome = new BlockPos(X + 2, -200, Z);
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            end.setBlockAndUpdate(dome.below(), BuiltInRegistries.BLOCK.getValue(Identifier.parse("create:creative_motor")).defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.UP));
            ((CreativeMotorBlockEntity) end.getBlockEntity(dome.below())).generatedSpeed.setValue(32);
            end.setBlockAndUpdate(dome, PressureMachines.VOID_DOME.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        });
        context.waitTicks(100);
        give(server, FULL);
        int before = left(server);

        // Act
        context.waitTicks(100);

        // Assert
        int gone = before - left(server);
        check(Math.abs(gone - 100) <= 3, "in a Void Dome's bubble it runs out at normal speed: " + gone);
        server.runOnServer(s -> List.of(dome, dome.below()).forEach(pos -> s.getLevel(Level.END).setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState())));
    }

    /** At y -300 the void pulls at 6.27 VU: 1,600 ticks last 255, the last 200 of them creaking. */
    private void protects(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        stand(context, server, Level.END, -300);
        give(server, 1600);
        server.runCommand("gamemode survival @a");

        // Act
        context.waitTicks(30);

        // Assert
        check(!server.computeOnServer(s -> VoidResistance.creaks(player(s))), "it does not creak while there is time");
        context.runOnClient(mc -> {
            mc.gui.toastManager().clear();
            mc.gui.hud.getChat().clearMessages(false);
        });
        context.waitTicks(2);
        context.takeScreenshot("void_resistance_hud");
        context.setScreen(() -> new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
        context.waitTicks(3);
        context.takeScreenshot("void_resistance_inventory");
        context.setScreen(() -> null);

        // Act
        context.waitTicks(150);

        // Assert
        check(server.computeOnServer(s -> VoidResistance.creaks(player(s))), "it creaks in the last seconds, " + left(server) + " ticks of it left");
        float health = server.computeOnServer(s -> player(s).getHealth());
        check(health == 20, "all the while the void does no harm: " + health);

        // Act
        int waited = 0;
        while (left(server) > 0 && waited++ < 200)
            context.waitTicks(1);
        float atTheEnd = server.computeOnServer(s -> player(s).getHealth());
        context.waitTicks(15);

        // Assert
        float after = server.computeOnServer(s -> player(s).getHealth());
        check(atTheEnd >= 16 && after < atTheEnd, "it holds until it is over, and then the void kills again: " + atTheEnd + ", then " + after);
    }

    /** On a floor, as a survival player would fall. */
    private static void stand(ClientGameTestContext context, TestServerContext server, ResourceKey<Level> dimension, int y) {
        server.runOnServer(s -> {
            ServerLevel level = s.getLevel(dimension);
            for (BlockPos pos : BlockPos.betweenClosed(X - 1, y - 1, Z - 1, X + 1, y + 2, Z + 1))
                level.setBlockAndUpdate(pos, (pos.getY() < y ? Blocks.BARRIER : Blocks.AIR).defaultBlockState());
            player(s).removeAllEffects();
            player(s).teleportTo(level, X + 0.5, y, Z + 0.5, Set.of(), 0, 0, true);
        });
        context.waitTicks(40);
    }

    private static void give(TestServerContext server, int ticks) {
        server.runOnServer(s -> player(s).addEffect(new MobEffectInstance(VoidResistance.EFFECT, ticks)));
    }

    private static int left(TestServerContext server) {
        return server.computeOnServer(s -> {
            MobEffectInstance effect = player(s).getEffect(VoidResistance.EFFECT);
            return effect == null ? 0 : effect.getDuration();
        });
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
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
