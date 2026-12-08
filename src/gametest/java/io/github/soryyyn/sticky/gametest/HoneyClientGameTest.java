package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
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
import org.slf4j.Logger;

/**
 * The honey features: Bulk Waxing (an encased fan blowing through a honeycomb block waxes copper, also Create's, and
 * turns string into candles; mobs in the stream get slow).
 */
public class HoneyClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final BlockPos FAN = new BlockPos(0, Y1, 0);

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

            // a fast creative motor turns the fan; the honeycomb block goes on the side the air comes out of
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
                level.setBlockAndUpdate(FAN.relative(d), Blocks.HONEYCOMB_BLOCK.defaultBlockState());
                level.setBlockAndUpdate(FAN.relative(d, 5), Blocks.GLASS.defaultBlockState());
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
        }
        if (!failures.isEmpty())
            throw new AssertionError("Honey test failed: " + failures);
        LOGGER.info("Honey test passed");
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
            "tp @a 0 " + Y1 + " 6");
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
