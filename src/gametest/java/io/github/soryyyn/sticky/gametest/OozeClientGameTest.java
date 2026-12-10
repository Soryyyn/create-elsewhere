package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.sticky.honey.StickyFluids;
import io.github.soryyyn.sticky.honey.ThickFluids;
import io.github.soryyyn.sticky.ooze.OozeSource;
import io.github.soryyyn.sticky.ooze.OozeTank;
import io.github.soryyyn.sticky.ooze.OozeWellBlockEntity;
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
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The Ooze Well pumps Liquid Slime on a slime chunk and Liquid Magma in the basalt deltas, nothing elsewhere; the
 * Dowsing Rod tells which. The test finds a real slime chunk near spawn from the world seed.
 */
public class OozeClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;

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
            // a slime chunk with a chunk east of it that isn't one
            ChunkPos[] chunks = new ChunkPos[2];
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                for (int r = 0; r < 24 && chunks[0] == null; r++)
                    for (int x = -r; x <= r && chunks[0] == null; x++)
                        for (int z = -r; z <= r && chunks[0] == null; z++) {
                            ChunkPos slime = new ChunkPos(x, z);
                            ChunkPos plain = new ChunkPos(x + 1, z);
                            if (OozeSource.isSlimeChunk(level, slime) && !OozeSource.isSlimeChunk(level, plain)) {
                                chunks[0] = slime;
                                chunks[1] = plain;
                            }
                        }
            });
            if (chunks[0] == null)
                throw new AssertionError("no slime chunk near spawn");
            int x0 = chunks[0].getMinBlockX(), z0 = chunks[0].getMinBlockZ();
            // the wells' shafts run north-south, turned by creative motors north of them
            BlockPos slimeWell = new BlockPos(x0 + 8, Y1, z0 + 8);
            BlockPos plainWell = new BlockPos(x0 + 19, Y1, z0 + 8);
            BlockPos magmaWell = new BlockPos(x0 + 28, Y1, z0 + 8);
            for (String command : List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
                "gamemode creative @a",
                "tp @a " + (x0 + 16) + " " + (Y + 3) + " " + (z0 + 16)))
                server.runCommand(command);
            context.waitTicks(20);
            for (String command : List.of(
                "fill " + x0 + " " + (Y - 1) + " " + z0 + " " + (x0 + 31) + " " + Y + " " + (z0 + 15) + " minecraft:smooth_stone",
                "fill " + x0 + " " + Y1 + " " + z0 + " " + (x0 + 31) + " " + (Y + 6) + " " + (z0 + 15) + " minecraft:air",
                "fillbiome " + (magmaWell.getX() - 2) + " " + (Y - 4) + " " + (magmaWell.getZ() - 2) + " "
                    + (magmaWell.getX() + 2) + " " + (Y + 4) + " " + (magmaWell.getZ() + 2) + " minecraft:basalt_deltas"))
                server.runCommand(command);
            for (BlockPos well : List.of(slimeWell, plainWell, magmaWell)) {
                server.runCommand(setblock(well, "create_sticky:ooze_well[axis=z]"));
                server.runCommand(setblock(well.north(), "create:creative_motor[facing=south]"));
            }
            // a pool of Liquid Slime to look at
            server.runCommand("fill " + (x0 + 11) + " " + Y + " " + (z0 + 11) + " " + (x0 + 12) + " " + Y + " "
                + (z0 + 12) + " create_sticky:liquid_slime");
            context.waitTicks(5);

            server.runOnServer(s -> {
                check(well(s, slimeWell).source() == OozeSource.SLIME, "on a slime chunk: slime below");
                check(well(s, plainWell).source() == OozeSource.NONE, "next door: nothing below");
                check(well(s, magmaWell).source() == OozeSource.MAGMA, "in the basalt deltas: magma below");
                check(well(s, slimeWell).getSpeed() != 0, "the motor turns the well: " + well(s, slimeWell).getSpeed());
                check(StickyFluids.LIQUID_SLIME.defaultFluidState().is(FluidTags.WATER)
                    && StickyFluids.LIQUID_SLIME.defaultFluidState().is(ThickFluids.THICK),
                    "Liquid Slime is water, and thick");
                for (String id : List.of("crafting/ooze_well", "crafting/dowsing_rod", "compacting/slime_ball",
                    "mixing/liquid_magma_from_slime"))
                    check(s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,
                        Identifier.parse("create_sticky:" + id))).isPresent(), "recipe " + id + " is there");
            });
            context.waitTicks(100);
            server.runOnServer(s -> {
                OozeWellBlockEntity slime = well(s, slimeWell);
                float expected = Math.abs(slime.getSpeed()) * OozeWellBlockEntity.MB_PER_RPM_TICK * 100;
                check(holds(slime, StickyFluids.LIQUID_SLIME) >= expected * 0.8f, "it pumps Liquid Slime, "
                    + expected + " mB in 5 s: " + holds(slime, StickyFluids.LIQUID_SLIME));
                check(well(s, plainWell).tank.isEmpty(), "where there is nothing it pumps nothing");
                check(holds(well(s, magmaWell), StickyFluids.LIQUID_MAGMA) > 0, "in the basalt deltas it pumps "
                    + "Liquid Magma: " + holds(well(s, magmaWell), StickyFluids.LIQUID_MAGMA));
                check(slime.tank.canExtract(0, slime.tank.getFluid(), Direction.UP)
                    && !slime.tank.canInsert(0, slime.tank.getFluid(), Direction.UP), "pumps take from it, none put in");
                check(fluidAt(s, slimeWell, Direction.EAST) && fluidAt(s, slimeWell, Direction.WEST)
                    && !fluidAt(s, slimeWell, Direction.UP) && !fluidAt(s, slimeWell, Direction.NORTH)
                    && !fluidAt(s, slimeWell, Direction.DOWN), "pipes take it at the flanges across the shaft only");
                var taken = com.zurrtum.create.foundation.fluid.FluidHelper.getFluidInventory(s.overworld(), slimeWell,
                    Direction.EAST);
                int before = slime.tank.getFluid().getAmount();
                check(taken != null && taken.extract(slime.tank.getFluid().copyWithAmount(OozeTank.MB * 10)) > 0
                    && slime.tank.getFluid().getAmount() < before, "and draining it there empties the tank");
            });

            // a chunk gives its wells 4 mB a tick in all: a second well at 256 RPM next to the first makes them share
            BlockPos fastWell = slimeWell.west(4);
            server.runCommand(setblock(fastWell, "create_sticky:ooze_well[axis=z]"));
            server.runCommand(setblock(fastWell.north(), "create:creative_motor[facing=south]"));
            context.waitTicks(2);
            server.runOnServer(s -> ((com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity) s.overworld()
                .getBlockEntity(fastWell.north())).generatedSpeed.setValue(256));
            context.waitTicks(30);
            int[] start = new int[2];
            server.runOnServer(s -> {
                float shared = OozeWellBlockEntity.CHUNK_MB_PER_TICK / (1 + 16);
                check(Math.abs(well(s, slimeWell).share() - shared) < 0.02f && Math.abs(well(s, fastWell).share()
                    - shared) < 0.02f, "both pump at " + shared + " of their pace: " + well(s, slimeWell).share()
                    + ", " + well(s, fastWell).share());
                start[0] = holds(well(s, slimeWell), StickyFluids.LIQUID_SLIME);
                start[1] = holds(well(s, fastWell), StickyFluids.LIQUID_SLIME);
            });
            context.waitTicks(100);
            server.runOnServer(s -> {
                int pumped = holds(well(s, slimeWell), StickyFluids.LIQUID_SLIME) - start[0]
                    + holds(well(s, fastWell), StickyFluids.LIQUID_SLIME) - start[1];
                check(pumped >= 340 && pumped <= 420, "together they pump the chunk's 400 mB in 5 s: " + pumped);
            });

            // the Dowsing Rod on the slime chunk, then next door
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                player.teleportTo(s.overworld(), x0 + 4.5, Y1, z0 + 4.5, Set.of(), 0, 0, true);
                check(OozeSource.at(s.overworld(), player.blockPosition()) == OozeSource.SLIME, "the rod's spot is slime");
                ItemStack rod = new ItemStack(StickyItems.DOWSING_ROD);
                player.setItemInHand(InteractionHand.MAIN_HAND, rod);
                check(player.gameMode.useItem(player, s.overworld(), rod, InteractionHand.MAIN_HAND).consumesAction()
                    && player.getCooldowns().isOnCooldown(rod), "the rod is used, then rests a second");
                player.teleportTo(s.overworld(), x0 + 20.5, Y1, z0 + 4.5, Set.of(), 0, 0, true);
                check(OozeSource.at(s.overworld(), player.blockPosition()) == OozeSource.NONE, "next door: nothing");
                look(player, new Vec3(x0 + 18.5, Y + 4.5, z0 + 20.5), new Vec3(x0 + 18.5, Y1, z0 + 8.5));
            });
            context.waitTicks(20);
            context.takeScreenshot("ooze_wells");

            // goggles on the turning slime well: what it pumps, its stress, its tank
            List<String> goggles = context.computeOnClient(mc -> {
                List<net.minecraft.network.chat.Component> lines = new ArrayList<>();
                if (com.zurrtum.create.api.behaviour.BlockEntityBehaviour.get(mc.level, slimeWell,
                    com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour.TYPE)
                    instanceof com.zurrtum.create.client.api.goggles.IHaveGoggleInformation info)
                    info.addToGoggleTooltip(lines, false);
                return lines.stream().map(net.minecraft.network.chat.Component::getString).toList();
            });
            check(goggles.stream().anyMatch(l -> l.contains("Pumping 5 mB/s of Liquid Slime"))
                && goggles.stream().anyMatch(l -> l.contains("tapped out: 24%")), "goggles on the well " + goggles);
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,
                    new ItemStack(com.zurrtum.create.AllItems.GOGGLES));
                look(player, new Vec3(slimeWell.getX() + 2.8, Y1 + 0.9, slimeWell.getZ() + 2.6),
                    Vec3.atCenterOf(slimeWell));
            });
            context.runOnClient(mc -> {
                if (mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
            context.waitTicks(20);
            context.takeScreenshot("ooze_well_goggles");
            // the chamber stroking: three frames a sixth of a turn apart (a turn is 75 ticks at 16 RPM)
            context.runOnClient(mc -> {
                if (!mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
            server.runOnServer(s -> look(player(s), new Vec3(slimeWell.getX() + 2.6, Y1 + 0.4, slimeWell.getZ() + 0.5),
                Vec3.atCenterOf(slimeWell)));
            context.waitTicks(10);
            for (int frame = 0; frame < 3; frame++) {
                context.takeScreenshot("ooze_well_stroke_" + frame);
                context.waitTicks(12);
            }
        }
        if (!failures.isEmpty())
            throw new AssertionError("Ooze test failed: " + failures);
        LOGGER.info("Ooze test done");
    }

    private static String setblock(BlockPos pos, String block) {
        return "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block;
    }

    private static OozeWellBlockEntity well(MinecraftServer s, BlockPos pos) {
        return (OozeWellBlockEntity) s.overworld().getBlockEntity(pos);
    }

    /** Millibuckets of {@code fluid} in the well's tank. */
    private static int holds(OozeWellBlockEntity well, Fluid fluid) {
        return well.tank.getFluid().getFluid().isSame(fluid) ? well.tank.getFluid().getAmount() / OozeTank.MB : 0;
    }

    /** Whether pipes find a fluid inventory at the well from {@code side}. */
    private static boolean fluidAt(MinecraftServer s, BlockPos well, Direction side) {
        return com.zurrtum.create.foundation.fluid.FluidHelper.getFluidInventory(s.overworld(), well, side) != null;
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static void look(ServerPlayer player, Vec3 feet, Vec3 target) {
        Vec3 eye = feet.add(0, player.getEyeHeight(), 0);
        Vec3 d = target.subtract(eye);
        float yaw = (float) (Math.atan2(-d.x, d.z) * 180 / Math.PI);
        float pitch = (float) (-Math.atan2(d.y, d.horizontalDistance()) * 180 / Math.PI);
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
