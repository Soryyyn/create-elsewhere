package io.github.soryyyn.sticky.gametest;

import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.BlockState;
import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import io.github.soryyyn.sticky.grease.Grease;
import io.github.soryyyn.sticky.grease.GreaseArmPoint;
import io.github.soryyyn.sticky.grease.GreasedMachine;
import io.github.soryyyn.sticky.grease.GreaseSyringeItem;
import io.github.soryyyn.sticky.CreateSticky;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import io.github.soryyyn.sticky.registry.StickyBlocks;
import io.github.soryyyn.sticky.registry.StickyItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import com.zurrtum.create.content.kinetics.fan.EncasedFanBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import io.github.soryyyn.sticky.honey.StickyFluids;
import org.slf4j.Logger;

/**
 * The honey features: Bulk Waxing (an encased fan blowing through Molten Wax waxes copper, also Create's, and
 * turns string into candles; mobs in the stream get slow), and the Grease Syringe: a greased machine puts a quarter less
 * stress on its network until it wears off; a Mechanical Arm can bring the syringe.
 */
public class HoneyClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final BlockPos FAN = new BlockPos(0, Y1, 0);
    private static final BlockPos GREASE_MIXER = new BlockPos(6, Y1, -2);
    private static final BlockPos GREASE_MILLSTONE = new BlockPos(10, Y1, -2);
    /** Away from the rest, for a close-up: nothing else is here. */
    private static final BlockPos GREASE_PUMP = new BlockPos(24, Y1 + 2, 24);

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

            // a fast creative motor turns the fan; the Molten Wax goes on the side the air comes out of
            Direction[] flow = new Direction[1];
            server.runOnServer(s -> {
                if (s.overworld().getBlockEntity(FAN.west()) instanceof CreativeMotorBlockEntity motor)
                    motor.generatedSpeed.setValue(128);
            });
            context.waitTicks(10);
            server.runOnServer(s -> {
                EncasedFanBlockEntity fan = s.overworld().getBlockEntity(FAN) instanceof EncasedFanBlockEntity f ? f : null;
                flow[0] = fan == null ? null : fan.getAirFlowDirection();
                check(flow[0] == Direction.EAST, "fan blows east, away from the motor: " + flow[0]);
            });
            Direction d = Direction.EAST;
            BlockPos items = FAN.relative(d, 3);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                // glass along both sides and at the end: the wax flows down the stream only, and the items stay in it
                level.setBlockAndUpdate(FAN.relative(d), StickyFluids.MOLTEN_WAX_BLOCK.defaultBlockState());
                level.setBlockAndUpdate(FAN.relative(d, 5), Blocks.GLASS.defaultBlockState());
                for (int k = 1; k <= 5; k++)
                    for (Direction side : List.of(d.getClockWise(), d.getCounterClockWise()))
                        level.setBlockAndUpdate(FAN.relative(d, k).relative(side), Blocks.GLASS.defaultBlockState());
                for (Item item : List.of(item("minecraft:copper_block"), item("create:copper_shingles"), Items.STRING, Items.COBBLESTONE)) {
                    ItemEntity entity = new ItemEntity(level, items.getX() + 0.5, Y1 + 0.2, items.getZ() + 0.5,
                        new ItemStack(item, 8));
                    entity.setDeltaMovement(Vec3.ZERO);
                    entity.setPickUpDelay(32767);
                    level.addFreshEntity(entity);
                }
                Pig pig = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
                if (pig != null) {
                    pig.snapTo(FAN.relative(d, 2).getX() + 0.5, Y1, FAN.relative(d, 2).getZ() + 0.5, 0, 0);
                    pig.setNoAi(true);
                    level.addFreshEntity(pig);
                }
            });
            shot(context, server, "bulk_waxing", Vec3.atBottomCenterOf(FAN.relative(d, 3)).add(0, 1.5, 4.5),
                Vec3.atCenterOf(FAN.relative(d, 2)));
            AABB stream = new AABB(FAN).expandTowards(Vec3.atLowerCornerOf(d.getUnitVec3i()).scale(5)).inflate(1.5, 1, 1.5);
            waitUntil(context, server, s -> found(s, stream, item("minecraft:waxed_copper_block")) == 8
                && found(s, stream, item("create:waxed_copper_shingles")) == 8 && found(s, stream, Items.CANDLE) == 8,
                600, "waxing: copper, Create shingles and string done");
            server.runOnServer(s -> {
                check(found(s, stream, item("minecraft:waxed_copper_block")) == 8, "copper blocks waxed: "
                    + found(s, stream, item("minecraft:waxed_copper_block")));
                check(found(s, stream, item("create:waxed_copper_shingles")) == 8, "Create's copper shingles waxed: "
                    + found(s, stream, item("create:waxed_copper_shingles")));
                check(found(s, stream, Items.CANDLE) == 8, "string made into candles: " + found(s, stream, Items.CANDLE));
                check(found(s, stream, Items.COBBLESTONE) == 8, "cobblestone left alone: "
                    + found(s, stream, Items.COBBLESTONE));
                List<Pig> pigs = s.overworld().getEntitiesOfClass(Pig.class, stream);
                check(!pigs.isEmpty() && pigs.getFirst().hasEffect(MobEffects.SLOWNESS), "a pig in the stream gets slow");
            });
            context.takeScreenshot("bulk_waxing_done");

            // the Grease Syringe: a quarter less stress until the machine has turned 30,000 times; a worn coat can be
            // topped up any time, a fresh one not
            float[] stress = new float[1];
            server.runOnServer(s -> {
                if (s.overworld().getBlockEntity(GREASE_MIXER.east().above()) instanceof CreativeMotorBlockEntity motor)
                    motor.generatedSpeed.setValue(256);
            });
            context.waitTicks(10);
            server.runOnServer(s -> {
                KineticBlockEntity mixer = kinetic(s, GREASE_MIXER);
                stress[0] = mixer.getOrCreateNetwork().calculateStress();
                check(stress[0] > 0 && !Grease.greased(mixer), "the mixer loads its network: " + stress[0]);
                ServerPlayer player = player(s);
                player.setGameMode(GameType.SURVIVAL);
                InteractionResult first = use(s, GREASE_MIXER, new ItemStack(StickyItems.GREASE_SYRINGE));
                float greased = mixer.getOrCreateNetwork().calculateStress();
                check(first.consumesAction() && Grease.greased(mixer), "the syringe greases the mixer: " + first);
                check(Math.abs(greased - stress[0] * 0.75f) < 0.01f, "a quarter less stress: " + stress[0] + " -> "
                    + greased);
                check(GreaseSyringeItem.uses(player.getMainHandItem()) == 4, "one coat used: "
                    + GreaseSyringeItem.uses(player.getMainHandItem()));
                InteractionResult second = player.gameMode.useItemOn(player, s.overworld(), player.getMainHandItem(),
                    InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(GREASE_MIXER), Direction.NORTH,
                        GREASE_MIXER, false));
                check(!second.consumesAction() && GreaseSyringeItem.uses(player.getMainHandItem()) == 4,
                    "no second coat on a fresh one: " + second);
                ((GreasedMachine) mixer).create_sticky$setGrease(Grease.FULL * 0.6f);
                InteractionResult topUp = player.gameMode.useItemOn(player, s.overworld(), player.getMainHandItem(),
                    InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(GREASE_MIXER), Direction.NORTH,
                        GREASE_MIXER, false));
                check(topUp.consumesAction() && Grease.fresh(mixer)
                    && GreaseSyringeItem.uses(player.getMainHandItem()) == 3,
                    "a worn coat tops up to full for a whole coat: " + topUp + ", "
                        + GreaseSyringeItem.uses(player.getMainHandItem()) + " coats left");
                ItemStack last = new ItemStack(StickyItems.GREASE_SYRINGE);
                last.set(io.github.soryyyn.sticky.registry.StickyDataComponents.GREASE_USES, 1);
                ItemStack empty = GreaseSyringeItem.useUp(last);
                check(empty.is(StickyItems.GREASE_SYRINGE) && GreaseSyringeItem.uses(empty) == 0,
                    "the last coat leaves an empty syringe: " + empty);
                Item syringeItem = StickyItems.GREASE_SYRINGE;
                check(syringeItem.isBarVisible(empty) && syringeItem.getBarWidth(empty) == 0
                    && syringeItem.getBarWidth(player.getMainHandItem()) == 8
                    && !syringeItem.isBarVisible(new ItemStack(syringeItem)),
                    "the bar shows how full it is: none when full, 8/13 at 3 coats, 0 when empty");
                ((GreasedMachine) mixer).create_sticky$setGrease(0);
                check(!use(s, GREASE_MIXER, empty.copy()).consumesAction() && !Grease.greased(mixer),
                    "an empty syringe greases nothing");
                // the spout refills an empty syringe only, with Molten Wax; a honeycomb does not
                Recipe<?> filling = s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,
                    CreateSticky.asResource("filling/grease_syringe"))).map(recipe -> recipe.value()).orElse(null);
                check(filling instanceof com.zurrtum.create.content.fluids.transfer.FillingRecipe fill
                    && fill.ingredient().test(empty) && !fill.ingredient().test(last),
                    "the spout fills an empty syringe only: " + filling);
                check(craft(s, 2, 1, empty.copy(), new ItemStack(Items.HONEYCOMB)).isEmpty(),
                    "a honeycomb does not fill a syringe");
                // nugget top right, bottle in the middle, sheet bottom left: the syringe as it lies in the grid
                ItemStack crafted = craft(s, 3, 3, ItemStack.EMPTY, ItemStack.EMPTY, new ItemStack(Items.IRON_NUGGET),
                    ItemStack.EMPTY, new ItemStack(Items.GLASS_BOTTLE), ItemStack.EMPTY,
                    new ItemStack(item("create:iron_sheet")), ItemStack.EMPTY, ItemStack.EMPTY);
                check(crafted.is(StickyItems.GREASE_SYRINGE) && GreaseSyringeItem.uses(crafted) == 0,
                    "a new syringe is crafted empty: " + crafted);
                player.setGameMode(GameType.CREATIVE);
                // nearly worn: at 256 RPM a turn takes under 5 ticks
                ((GreasedMachine) mixer).create_sticky$setGrease(5);
            });
            waitUntil(context, server, s -> !Grease.greased(kinetic(s, GREASE_MIXER)), 100, "the grease wears off");
            server.runOnServer(s -> {
                float after = kinetic(s, GREASE_MIXER).getOrCreateNetwork().calculateStress();
                check(Math.abs(after - stress[0]) < 0.01f, "full stress again: " + after);
            });

            // a Mechanical Arm brings the syringe: the mixer is a grease target, the millstone keeps its own target
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                ArmInteractionPoint point = ArmInteractionPoint.create(level, GREASE_MIXER,
                    level.getBlockState(GREASE_MIXER));
                check(point instanceof GreaseArmPoint, "the arm sees the mixer as a grease target: " + point);
                check(ArmInteractionPointType.getPrimaryType(level, GREASE_MILLSTONE,
                    level.getBlockState(GREASE_MILLSTONE)) != GreaseArmPoint.TYPE, "the millstone stays a millstone");
                ItemStack syringe = new ItemStack(StickyItems.GREASE_SYRINGE);
                ItemStack apple = new ItemStack(Items.APPLE);
                check(point.insert(null, apple, true) == apple, "the arm only greases with a syringe");
                ItemStack back = point.insert(null, syringe, false);
                check(Grease.greased(kinetic(s, GREASE_MIXER)) && GreaseSyringeItem.uses(back) == 4,
                    "the arm greases and keeps the syringe: " + GreaseSyringeItem.uses(back));
                check(point.insert(null, back, true) == back, "and refuses a second coat");
                ItemStack none = GreaseSyringeItem.empty();
                ((GreasedMachine) kinetic(s, GREASE_MIXER)).create_sticky$setGrease(0);
                check(point.insert(null, none, true) == none, "and an empty syringe");
            });

            // greased machines sparkle, a lot while a Grease Syringe is held
            server.runOnServer(s -> {
                for (BlockPos pos : List.of(GREASE_MIXER, GREASE_MILLSTONE)) {
                    ((GreasedMachine) kinetic(s, pos)).create_sticky$setGrease(Grease.FULL);
                    kinetic(s, pos).sendData();
                }
                player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(StickyItems.GREASE_SYRINGE));
            });
            shot(context, server, "grease_sparkle", new Vec3(8, Y1 - 0.4, 2.2), new Vec3(8, Y1 + 0.5, -2));
            // close up on a greased pump, a thin machine: the glints stand off its faces instead of sinking in
            server.runCommand(setblock(GREASE_PUMP, "create:mechanical_pump[facing=east]"));
            server.runOnServer(s -> {
                ((GreasedMachine) kinetic(s, GREASE_PUMP)).create_sticky$setGrease(Grease.FULL);
                kinetic(s, GREASE_PUMP).sendData();
            });
            shot(context, server, "grease_sparkle_pump", Vec3.atBottomCenterOf(GREASE_PUMP).add(1.2, -1.1, 1.6),
                Vec3.atCenterOf(GREASE_PUMP));
            server.runCommand(setblock(GREASE_PUMP, "air"));

            // the bar in the hotbar: full (no bar), 4 coats, 2 coats, empty
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                player.setGameMode(GameType.SURVIVAL);
                int slot = 0;
                for (int coats : new int[] {5, 4, 2, 0}) {
                    ItemStack syringe = new ItemStack(StickyItems.GREASE_SYRINGE);
                    syringe.set(io.github.soryyyn.sticky.registry.StickyDataComponents.GREASE_USES, coats);
                    player.getInventory().setItem(slot++, syringe);
                }
            });
            context.waitTicks(5);
            context.runOnClient(mc -> mc.gui.setScreen(
                new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
            context.waitTicks(5);
            context.takeScreenshot("grease_syringe_bars");
            context.runOnClient(mc -> mc.gui.setScreen(null));
        }
        if (!failures.isEmpty())
            throw new AssertionError("Honey test failed: " + failures);
        LOGGER.info("Honey test passed");
    }

    private static KineticBlockEntity kinetic(MinecraftServer s, BlockPos pos) {
        return (KineticBlockEntity) s.overworld().getBlockEntity(pos);
    }

    private static InteractionResult use(MinecraftServer s, BlockPos pos, ItemStack stack) {
        ServerPlayer player = player(s);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
        return player.gameMode.useItemOn(player, s.overworld(), stack, InteractionHand.MAIN_HAND, hit);
    }

    private static ItemStack craft(MinecraftServer s, int width, int height, ItemStack... ingredients) {
        net.minecraft.world.item.crafting.CraftingInput input = net.minecraft.world.item.crafting.CraftingInput.of(
            width, height, List.of(ingredients));
        return s.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input,
            s.overworld()).map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    private static int found(MinecraftServer s, AABB area, Item item) {
        int count = 0;
        for (ItemEntity entity : s.overworld().getEntitiesOfClass(ItemEntity.class, area))
            if (entity.getItem().is(item))
                count += entity.getItem().getCount();
        return count;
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
        return List.of(
            "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
            "gamemode creative @a",
            "fill -10 " + Y + " -8 10 " + Y + " 8 minecraft:smooth_stone",
            "fill -10 " + Y1 + " -8 10 " + (Y + 10) + " 8 minecraft:air",
            "setblock " + (FAN.getX() - 1) + " " + Y1 + " " + FAN.getZ() + " create:creative_motor[facing=east]",
            "setblock " + FAN.getX() + " " + Y1 + " " + FAN.getZ() + " create:encased_fan[facing=east]",
            // a mixer is a cog: it turns with a cogwheel beside it, not a shaft above
            setblock(GREASE_MIXER, "create:mechanical_mixer"),
            setblock(GREASE_MIXER.east(), "create:cogwheel[axis=y]"),
            setblock(GREASE_MIXER.east().above(), "create:creative_motor[facing=down]"),
            setblock(GREASE_MILLSTONE, "create:millstone"),
            "tp @a 0 " + Y1 + " 6");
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
