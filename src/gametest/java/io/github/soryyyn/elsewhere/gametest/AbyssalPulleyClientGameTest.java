package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.api.stress.BlockStressValues;
import com.zurrtum.create.content.fluids.hosePulley.HosePulleyBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.abyssal.AbyssalPulleyBlock;
import io.github.soryyyn.elsewhere.abyssal.AbyssalPulleyBlockEntity;
import io.github.soryyyn.elsewhere.abyssal.AbyssalPulleyBlockEntity.Status;
import io.github.soryyyn.elsewhere.abyssal.AbyssalTank;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.gloam.GloamTank;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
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
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The Abyssal Pulley: in the End, over the void, its hose goes down to the bottom of the world and it draws Gloam at
 * 5 mB/s at 256 RPM and half that at 128, into a 1000 mB tank a pump empties from its pipe side. A block or water in
 * the column, the Overworld, and a plain Hose Pulley over the void draw nothing.
 */
public class AbyssalPulleyClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 60;
    /** Over the void between the main island and the outer islands. */
    private static final BlockPos PULLEY = new BlockPos(200, Y, 200);
    private static final BlockPos BLOCKED = PULLEY.east(5);
    private static final BlockPos WATER = PULLEY.east(10);
    private static final BlockPos HOSE_PULLEY = PULLEY.east(15);
    private static final BlockPos OVERWORLD = new BlockPos(0, 120, 0);
    /** Ticks measured for a rate: 10 seconds. */
    private static final int MEASURE = 200;

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            List<String> commands = new ArrayList<>(List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "gamemode creative @a",
                "execute in minecraft:the_end run forceload add 190 190 230 210",
                // a block in the blocked pulley's column, water at the bottom of the other's
                "execute in minecraft:the_end run " + setblock(BLOCKED.below(30), "minecraft:end_stone"),
                "execute in minecraft:the_end run " + setblock(new BlockPos(WATER.getX(), 0, WATER.getZ()),
                    "minecraft:water"),
                "fill -4 " + (OVERWORLD.getY() - 1) + " -4 4 " + (OVERWORLD.getY() + 4) + " 4 minecraft:air"));
            for (BlockPos pos : List.of(PULLEY, BLOCKED, WATER))
                commands.add("execute in minecraft:the_end run " + setblock(pos, "create_elsewhere:abyssal_pulley"));
            commands.add("execute in minecraft:the_end run " + setblock(HOSE_PULLEY, "create:hose_pulley"));
            commands.add(setblock(OVERWORLD, "create_elsewhere:abyssal_pulley"));
            for (String command : commands)
                server.runCommand(command);
            context.waitTicks(10);
            // a creative motor on each one's shaft side, at 256 RPM
            server.runOnServer(s -> {
                for (BlockPos pos : List.of(PULLEY, BLOCKED, WATER, HOSE_PULLEY))
                    motor(s.getLevel(Level.END), pos, 256);
                motor(s.overworld(), OVERWORLD, 256);
            });
            context.waitTicks(4);

            server.runOnServer(s -> {
                check(BlockStressValues.getImpact(ElsewhereBlocks.ABYSSAL_PULLEY) == 16.0,
                    "it takes 16 SU per RPM: " + BlockStressValues.getImpact(ElsewhereBlocks.ABYSSAL_PULLEY));
                check(s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,
                        Identifier.parse("create_elsewhere:mechanical_crafting/abyssal_pulley"))).isPresent(),
                    "it has a mechanical crafting recipe");
            });

            // down to the bottom of the world, then drawing
            waitUntil(context, server, s -> pulley(s, Level.END, PULLEY).status() == Status.DRAWING, 400,
                "the hose reaches the bottom of the End and it draws");
            server.runOnServer(s -> {
                AbyssalPulleyBlockEntity pulley = pulley(s, Level.END, PULLEY);
                check(PULLEY.getY() - pulley.hoseLength() == s.getLevel(Level.END).getMinY(),
                    "the hose ends at the bottom of the world: " + (PULLEY.getY() - pulley.hoseLength()));
            });
            measure(context, server, 256, 50);

            // half the speed, half the Gloam
            server.runOnServer(s -> motor(s.getLevel(Level.END), PULLEY, 128));
            context.waitTicks(20);
            measure(context, server, 128, 25);

            // turned backwards at the bottom it stops drawing at once and raises the hose
            int[] atReverse = new int[1];
            server.runOnServer(s -> {
                motor(s.getLevel(Level.END), PULLEY, -128);
                atReverse[0] = pulley(s, Level.END, PULLEY).tank().getFluid().getAmount();
            });
            context.waitTicks(10);
            server.runOnServer(s -> {
                AbyssalPulleyBlockEntity pulley = pulley(s, Level.END, PULLEY);
                check(pulley.status() == Status.RAISING, "turned backwards it raises the hose: " + pulley.status());
                check(pulley.tank().getFluid().getAmount() == atReverse[0],
                    "and draws nothing more: " + (pulley.tank().getFluid().getAmount() - atReverse[0]) + " droplets");
                motor(s.getLevel(Level.END), PULLEY, 128);
            });
            waitUntil(context, server, s -> pulley(s, Level.END, PULLEY).status() == Status.DRAWING, 200,
                "turned forwards again it lowers and draws");

            // a pump pulls it out of the pipe side only
            server.runOnServer(s -> {
                AbyssalPulleyBlockEntity pulley = pulley(s, Level.END, PULLEY);
                AbyssalPulleyBlock block = ElsewhereBlocks.ABYSSAL_PULLEY;
                Direction pipe = pulley.getBlockState().getValue(AbyssalPulleyBlock.HORIZONTAL_FACING)
                    .getCounterClockWise();
                FluidInventory out = block.getFluidInventory(s.getLevel(Level.END), PULLEY, pulley.getBlockState(),
                    pulley, pipe);
                check(out != null && out.getStack(0).getFluid().isSame(ElsewhereFluids.GLOAM),
                    "the pipe side gives Gloam");
                check(out instanceof com.zurrtum.create.infrastructure.fluids.SidedFluidInventory sided
                    && !sided.canInsert(0, new com.zurrtum.create.infrastructure.fluids.FluidStack(
                        ElsewhereFluids.GLOAM, 1000 * GloamTank.MB), pipe), "nothing can be put in");
                // Fabric Transfer users (other mods' pumps) get it out of the pipe side too
                var storage = net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(
                    s.getLevel(Level.END), PULLEY, pipe);
                long got = 0;
                if (storage != null) {
                    try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                        got = storage.extract(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(
                            ElsewhereFluids.GLOAM), 10 * GloamTank.MB, transaction);
                    }
                }
                check(got == 10 * GloamTank.MB, "Fabric Transfer pulls Gloam from the pipe side: " + got);
                long put = -1;
                if (storage != null) {
                    try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                        put = storage.insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(
                            ElsewhereFluids.GLOAM), 10 * GloamTank.MB, transaction);
                    }
                }
                check(put == 0, "Fabric Transfer can't put Gloam in: " + put);
                check(block.getFluidInventory(s.getLevel(Level.END), PULLEY, pulley.getBlockState(), pulley,
                    pipe.getOpposite()) == null && block.getFluidInventory(s.getLevel(Level.END), PULLEY,
                    pulley.getBlockState(), pulley, Direction.UP) == null, "no other side gives anything");
                // near full: it stops at 1000 mB
                pulley.tank().draw((ElsewhereConfig.ABYSSAL_PULLEY_TANK_MB - 2) * GloamTank.MB
                    - pulley.tank().getFluid().getAmount());
            });
            waitUntil(context, server, s -> pulley(s, Level.END, PULLEY).status() == Status.FULL, 100,
                "a full tank stops it");
            context.waitTicks(40);
            server.runOnServer(s -> check(pulley(s, Level.END, PULLEY).tank().millibuckets()
                == ElsewhereConfig.ABYSSAL_PULLEY_TANK_MB, "it holds 1000 mB at the most: "
                + pulley(s, Level.END, PULLEY).tank().millibuckets()));

            // the others draw nothing
            server.runOnServer(s -> {
                AbyssalPulleyBlockEntity blocked = pulley(s, Level.END, BLOCKED);
                check(blocked.status() == Status.BLOCKED && blocked.tank().millibuckets() == 0,
                    "a block in the column: nothing (" + blocked.status() + ", " + blocked.tank().millibuckets()
                        + " mB)");
                AbyssalPulleyBlockEntity water = pulley(s, Level.END, WATER);
                check(water.status() == Status.BLOCKED && water.tank().millibuckets() == 0,
                    "water at the bottom: nothing (" + water.status() + ", " + water.tank().millibuckets() + " mB)");
                AbyssalPulleyBlockEntity overworld = pulley(s, Level.OVERWORLD, OVERWORLD);
                check(overworld.status() == Status.NOT_END && overworld.tank().millibuckets() == 0,
                    "in the Overworld: nothing (" + overworld.status() + ")");
                HosePulleyBlockEntity hose = (HosePulleyBlockEntity) s.getLevel(Level.END).getBlockEntity(HOSE_PULLEY);
                check(hose != null && hose.getSpeed() > 0, "the Hose Pulley turns to lower its hose: "
                    + (hose == null ? "missing" : hose.getSpeed()));
                check(hose != null && hose.handler.getStack(0).isEmpty() && hose.handler.getStack(1).isEmpty(),
                    "a Hose Pulley over the void: nothing");
            });

            // to look at: the pulley drawing, the hose down into the void
            server.runOnServer(s -> {
                pulley(s, Level.END, PULLEY).tank().setFluid(com.zurrtum.create.infrastructure.fluids.FluidStack.EMPTY);
                motor(s.getLevel(Level.END), PULLEY, 256);
            });
            server.runCommand("execute in minecraft:the_end run tp @a 196 62 205");
            context.waitTicks(20);
            server.runOnServer(s -> look(player(s), new Vec3(196.5, Y + 1, 204.5),
                new Vec3(PULLEY.getX() + 0.5, Y - 8, PULLEY.getZ() + 0.5)));
            waitUntil(context, server, s -> pulley(s, Level.END, PULLEY).status() == Status.DRAWING, 100,
                "it draws again once emptied");
            context.waitTicks(60);
            context.takeScreenshot("abyssal_pulley");

            // stopped, then pumped out: the goggles (the client's copy) follow
            server.runOnServer(s -> {
                ServerLevel end = s.getLevel(Level.END);
                Direction shaft = end.getBlockState(PULLEY).getValue(AbyssalPulleyBlock.HORIZONTAL_FACING).getClockWise();
                end.removeBlock(PULLEY.relative(shaft), false);
            });
            context.waitTicks(20);
            server.runOnServer(s -> {
                AbyssalTank tank = pulley(s, Level.END, PULLEY).tank();
                tank.setFluid(com.zurrtum.create.infrastructure.fluids.FluidStack.EMPTY);
                tank.markDirty();
            });
            context.waitTicks(40);
            int seen = context.computeOnClient(mc -> mc.level.getBlockEntity(PULLEY)
                instanceof AbyssalPulleyBlockEntity pulley ? pulley.tank().millibuckets() : -1);
            check(seen == 0, "the client sees the tank emptied while it stands still: " + seen + " mB");
        }
        if (!failures.isEmpty())
            throw new AssertionError("Abyssal Pulley test failed: " + failures);
        LOGGER.info("Abyssal Pulley test passed");
    }

    /** Gloam drawn in {@link #MEASURE} ticks at {@code rpm}, against the rate it should draw. */
    private void measure(ClientGameTestContext context, TestServerContext server, int rpm, float expected) {
        int[] before = new int[1];
        server.runOnServer(s -> before[0] = pulley(s, Level.END, PULLEY).tank().getFluid().getAmount());
        context.waitTicks(MEASURE);
        server.runOnServer(s -> {
            AbyssalPulleyBlockEntity pulley = pulley(s, Level.END, PULLEY);
            float mb = (pulley.tank().getFluid().getAmount() - before[0]) / (float) GloamTank.MB;
            check(Math.abs(mb - expected) <= 1.5f, "at " + rpm + " RPM it draws " + expected + " mB in "
                + MEASURE + " ticks: " + mb);
            check(pulley.tank().getFluid().isEmpty() || pulley.tank().getFluid().getFluid().isSame(ElsewhereFluids.GLOAM),
                "what it draws is Gloam");
        });
    }

    private static void motor(ServerLevel level, BlockPos pulley, int rpm) {
        Direction shaft = level.getBlockState(pulley).getValue(AbyssalPulleyBlock.HORIZONTAL_FACING).getClockWise();
        BlockPos pos = pulley.relative(shaft);
        if (!(level.getBlockEntity(pos) instanceof CreativeMotorBlockEntity)) {
            level.setBlockAndUpdate(pos, net.minecraft.core.registries.BuiltInRegistries.BLOCK
                .getValue(Identifier.parse("create:creative_motor")).defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,
                    shaft.getOpposite()));
        }
        // a motor facing the pulley's shaft side turns it backwards at a positive speed: negative lowers the hose
        if (level.getBlockEntity(pos) instanceof CreativeMotorBlockEntity motor)
            motor.generatedSpeed.setValue(-rpm);
    }

    private static AbyssalPulleyBlockEntity pulley(MinecraftServer s, ResourceKey<Level> dimension, BlockPos pos) {
        return (AbyssalPulleyBlockEntity) s.getLevel(dimension).getBlockEntity(pos);
    }

    private static String setblock(BlockPos pos, String block) {
        return "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block;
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
}
