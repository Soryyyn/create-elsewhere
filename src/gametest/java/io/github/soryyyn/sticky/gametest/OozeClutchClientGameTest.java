package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.sticky.ooze.OozeClutchBlock;
import io.github.soryyyn.sticky.registry.StickyBlocks;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The Ooze Syringe and the Ooze Clutch: a dose of ooze turns a Create Clutch into an Ooze Clutch that passes a fifth of
 * the speed per dose (up to 5), a redstone signal takes a fifteenth of that away per level (a full one stops it), and
 * breaking it gives the plain clutch back. Also the syringe's recipes. Screenshot: ooze_clutch_doses (Ooze Clutches with
 * 1 to 5 doses, front to back, each between a 32 RPM motor and a shaft), and ooze_clutch_turning_NN frames of it.
 */
public class OozeClutchClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final float SPEED = 64;
    /** motor (0) -> shaft (1) -> clutch (2) -> shaft (3) -> shaft (4), all along x */
    private static final BlockPos MOTOR = new BlockPos(0, Y1, 0);
    private static final BlockPos CLUTCH = MOTOR.east(2);
    private static final BlockPos OUT = MOTOR.east(3);
    /** rows of Ooze Clutches with 1..5 doses for the screenshot, north of the test row */
    private static final int SHOW_Z = -3;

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
            context.waitTicks(5);
            server.runOnServer(s -> {
                for (int row = 0; row <= 5; row++)
                    if (s.overworld().getBlockEntity(MOTOR.north(row == 0 ? 0 : -SHOW_Z + 2 * (row - 1)))
                        instanceof CreativeMotorBlockEntity motor)
                        motor.generatedSpeed.setValue(row == 0 ? (int) SPEED : 32);
            });
            context.waitTicks(10);
            expectSpeed(context, server, SPEED, "a plain clutch passes it all");

            // the first dose makes an Ooze Clutch
            server.runOnServer(s -> {
                player(s).setGameMode(GameType.SURVIVAL);
                InteractionResult first = use(s, CLUTCH, new ItemStack(StickyItems.OOZE_SYRINGE));
                BlockState state = s.overworld().getBlockState(CLUTCH);
                check(first.consumesAction() && state.is(StickyBlocks.OOZE_CLUTCH)
                    && state.getValue(OozeClutchBlock.DOSES) == 1, "a dose oozes the clutch: " + state);
                check(StickyItems.OOZE_SYRINGE.dosesIn(player(s).getMainHandItem()) == 4,
                    "the syringe has 4 doses left");
            });
            expectSpeed(context, server, SPEED / 5, "one dose passes a fifth");
            check(server.computeOnServer(s -> kinetic(s, CLUTCH.west()).getSpeed()) == SPEED,
                "the motor's side still turns at full speed");

            // more doses, more speed
            dose(server, 2);
            expectSpeed(context, server, SPEED * 3 / 5, "three doses pass three fifths");
            dose(server, 2);
            expectSpeed(context, server, SPEED, "five doses pass it all");
            server.runOnServer(s -> {
                ItemStack empty = player(s).getMainHandItem();
                check(StickyItems.OOZE_SYRINGE.dosesIn(empty) == 0, "five doses empty the syringe");
                check(!use(s, CLUTCH, empty).consumesAction(), "an empty syringe does nothing");
                ItemStack full = new ItemStack(StickyItems.OOZE_SYRINGE);
                check(!use(s, CLUTCH, full).consumesAction() && StickyItems.OOZE_SYRINGE.dosesIn(
                    player(s).getMainHandItem()) == 5 && doses(s) == 5, "no sixth dose");
            });

            // redstone thins it: a line of 7 wires from a redstone block gives level 9, leaving 6/15
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                for (int z = 1; z <= 7; z++)
                    level.setBlockAndUpdate(CLUTCH.south(z), Blocks.REDSTONE_WIRE.defaultBlockState());
                level.setBlockAndUpdate(CLUTCH.south(8), Blocks.REDSTONE_BLOCK.defaultBlockState());
            });
            context.waitTicks(5);
            check(server.computeOnServer(s -> s.overworld().getBlockState(CLUTCH).getValue(OozeClutchBlock.POWER))
                == 9, "the clutch reads redstone level 9");
            expectSpeed(context, server, SPEED * 6 / 15, "level 9 leaves six fifteenths");
            server.runOnServer(s -> s.overworld().setBlockAndUpdate(CLUTCH.north(),
                Blocks.REDSTONE_BLOCK.defaultBlockState()));
            expectSpeed(context, server, 0, "a full signal stops it, like a plain clutch");
            server.runOnServer(s -> {
                s.overworld().setBlockAndUpdate(CLUTCH.north(), Blocks.AIR.defaultBlockState());
                s.overworld().setBlockAndUpdate(CLUTCH.south(8), Blocks.AIR.defaultBlockState());
            });
            expectSpeed(context, server, SPEED, "no signal, full speed again");

            // breaking it gives the plain clutch back
            server.runOnServer(s -> {
                s.overworld().destroyBlock(CLUTCH, true, player(s));
                player(s).setGameMode(GameType.CREATIVE);
            });
            context.waitTicks(5);
            check(server.computeOnServer(s -> found(s, item("create:clutch"))) == 1,
                "breaking it drops a Create Clutch");

            // recipes: crafted empty (copper nugget, glass bottle, copper sheet on a diagonal), a slime ball fills it
            server.runOnServer(s -> {
                ItemStack crafted = craft(s, 3, 3, ItemStack.EMPTY, ItemStack.EMPTY,
                    new ItemStack(Items.COPPER_NUGGET), ItemStack.EMPTY, new ItemStack(Items.GLASS_BOTTLE),
                    ItemStack.EMPTY, new ItemStack(item("create:copper_sheet")), ItemStack.EMPTY, ItemStack.EMPTY);
                check(crafted.is(StickyItems.OOZE_SYRINGE) && StickyItems.OOZE_SYRINGE.dosesIn(crafted) == 0,
                    "a new syringe is crafted empty: " + crafted);
                ItemStack refilled = craft(s, 2, 1, crafted, new ItemStack(Items.SLIME_BALL));
                check(refilled.is(StickyItems.OOZE_SYRINGE) && StickyItems.OOZE_SYRINGE.dosesIn(refilled) == 5,
                    "a slime ball fills an empty one: " + refilled);
                ItemStack half = StickyItems.OOZE_SYRINGE.lessOne(new ItemStack(StickyItems.OOZE_SYRINGE));
                check(craft(s, 2, 1, half, new ItemStack(Items.SLIME_BALL)).isEmpty(),
                    "but not one that still has doses");
            });

            // the screenshot: 1 to 5 doses, front to back
            Vec3 feet = new Vec3(5.5, Y1 + 2.5, SHOW_Z + 2.5);
            Vec3 target = new Vec3(2.5, Y1 + 0.5, SHOW_Z - 4.5);
            server.runOnServer(s -> look(player(s), feet, target));
            context.waitTicks(30);
            context.takeScreenshot("ooze_clutch_doses");
            for (int frame = 0; frame < 20; frame++) {
                context.waitTicks(1);
                context.takeScreenshot("ooze_clutch_turning_" + String.format("%02d", frame));
            }
        }
        if (!failures.isEmpty())
            throw new AssertionError("Ooze Clutch test failed: " + failures);
        LOGGER.info("Ooze Clutch test passed");
    }

    private void dose(TestServerContext server, int times) {
        server.runOnServer(s -> {
            for (int i = 0; i < times; i++)
                check(use(s, CLUTCH, player(s).getMainHandItem()).consumesAction(), "another dose");
        });
    }

    private static int doses(MinecraftServer s) {
        return s.overworld().getBlockState(CLUTCH).getValue(OozeClutchBlock.DOSES);
    }

    /** Waits for the clutch to re-attach, then checks the shaft after it. */
    private void expectSpeed(ClientGameTestContext context, TestServerContext server, float expected, String what) {
        context.waitTicks(5);
        float speed = server.computeOnServer(s -> kinetic(s, OUT).getSpeed());
        check(Math.abs(Math.abs(speed) - expected) < 0.01f, what + ": " + speed + " RPM, expected " + expected);
    }

    private static List<String> scene() {
        List<String> commands = new ArrayList<>(List.of(
            "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
            "gamemode creative @a",
            "fill -6 " + Y + " -16 10 " + Y + " 12 minecraft:smooth_stone",
            "fill -6 " + Y1 + " -16 10 " + (Y + 10) + " 12 minecraft:air",
            setblock(MOTOR, "create:creative_motor[facing=east]"),
            setblock(MOTOR.east(), "create:shaft[axis=x]"),
            setblock(CLUTCH, "create:clutch[axis=x]"),
            setblock(OUT, "create:shaft[axis=x]"),
            setblock(OUT.east(), "create:shaft[axis=x]")));
        for (int doses = 1; doses <= 5; doses++) {
            BlockPos motor = MOTOR.north(-SHOW_Z + 2 * (doses - 1));
            commands.add(setblock(motor, "create:creative_motor[facing=east]"));
            commands.add(setblock(motor.east(), "create:shaft[axis=x]"));
            commands.add(setblock(motor.east(2), "create_sticky:ooze_clutch[axis=x,doses=" + doses + "]"));
            commands.add(setblock(motor.east(3), "create:shaft[axis=x]"));
            commands.add(setblock(motor.east(4), "create:shaft[axis=x]"));
        }
        commands.add("tp @a 3 " + Y1 + " 4");
        return commands;
    }

    private static String setblock(BlockPos pos, String block) {
        return "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block;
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
        CraftingInput input = CraftingInput.of(width, height, List.of(ingredients));
        return s.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, s.overworld())
            .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    private static int found(MinecraftServer s, Item item) {
        int count = 0;
        for (ItemEntity entity : s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(CLUTCH).inflate(3)))
            if (entity.getItem().is(item))
                count += entity.getItem().getCount();
        return count;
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

    private void check(boolean ok, String what) {
        if (ok)
            LOGGER.info("ok: {}", what);
        else {
            LOGGER.error("FAILED: {}", what);
            failures.add(what);
        }
    }
}
