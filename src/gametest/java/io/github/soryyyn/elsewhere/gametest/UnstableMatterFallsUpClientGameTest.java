package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllFluids;
import com.zurrtum.create.catnip.math.BlockFace;
import com.zurrtum.create.client.content.fluids.spout.SpoutRenderer;
import com.zurrtum.create.client.content.fluids.tank.FluidTankRenderer;
import com.zurrtum.create.content.fluids.OpenEndedPipe;
import com.zurrtum.create.content.fluids.spout.SpoutBlockEntity;
import com.zurrtum.create.content.fluids.tank.FluidTankBlockEntity;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.client.unstablematter.CloningChamberRenderer;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.fluid.UnstableMatterBlock;
import io.github.soryyyn.elsewhere.fluid.UnstableMatterFluid;
import io.github.soryyyn.elsewhere.unstablematter.CloningChamberBlockEntity;
import io.github.soryyyn.elsewhere.unstablematter.UnstableMatterTank;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Unstable Matter falls upward: poured under a ceiling it rises to it and spreads under it, in the Overworld and in the End,
 * while water next to it still falls; emptied from a bucket in the Nether it rises too; a pool stops at the edge of its
 * roof; under open sky it flows up too, but each block is gone after 4 seconds. Entities go through it as through air. A flowing block is drawn hanging from the top of its block. A half-full
 * 3-block Fluid Tank shows its Unstable Matter in the upper half and its water in the lower, a Spout draws Unstable Matter at the top, and
 * the Cloning Chamber's Unstable Matter hangs from its top.
 */
public class UnstableMatterFallsUpClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Each pour starts 4 under a stone ceiling. */
    private static final int Y = 106, CEILING = 110;
    private static final BlockPos CAVE = new BlockPos(0, Y, 0);
    private static final BlockPos WATER = new BlockPos(8, Y, 0);
    private static final BlockPos OPEN = new BlockPos(20, Y, 8);
    private static final BlockPos END_CAVE = new BlockPos(200, Y, 200);
    private static final BlockPos UNSTABLE_MATTER_TANK = new BlockPos(-6, 100, 8);
    private static final BlockPos WATER_TANK = UNSTABLE_MATTER_TANK.east(2);
    private static final BlockPos UNSTABLE_MATTER_SPOUT = UNSTABLE_MATTER_TANK.east(4);
    private static final BlockPos WATER_SPOUT = UNSTABLE_MATTER_TANK.east(5);
    private static final BlockPos CHAMBER = new BlockPos(4, 100, 10);
    /** Poured under a 3x3 roof at y 125: Unstable Matter spreads 3 blocks, past the roof's edge. */
    private static final BlockPos SMALL_ROOF = new BlockPos(5, 121, 9);
    /** At the bottom of a tub of water 2 deep, with nothing over it. */
    private static final BlockPos UNDER_WATER = new BlockPos(15, 113, 9);
    /** Two blocks under the build limit. */
    private static final BlockPos SKY_TOP = new BlockPos(20, 317, -4);
    /** Emptied from a bucket in the Nether, under a roof at 106. */
    private static final BlockPos NETHER = new BlockPos(0, 100, 0);

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "gamemode creative @a",
                "time set noon",
                "fill -10 96 -6 22 140 12 minecraft:air",
                // ceilings over the Unstable Matter and the water, none over the open-sky pour
                "fill -4 " + CEILING + " -4 12 " + CEILING + " 4 minecraft:stone",
                "fill -4 " + (Y - 4) + " -4 12 " + (Y - 4) + " 4 minecraft:stone",
                "execute in minecraft:the_end run forceload add 190 190 210 210",
                "execute in minecraft:the_end run fill 194 " + (Y - 4) + " 194 206 " + (CEILING + 2)
                    + " 206 minecraft:air",
                "execute in minecraft:the_end run fill 196 " + CEILING + " 196 204 " + CEILING
                    + " 204 minecraft:end_stone",
                "fill -6 100 8 -6 102 8 create:fluid_tank", "fill -4 100 8 -4 102 8 create:fluid_tank",
                "fill -6 99 6 0 99 10 minecraft:stone",
                "fill 4 125 8 6 125 10 minecraft:stone",
                "fill 14 112 8 16 115 10 minecraft:stone", "fill 15 113 9 15 115 9 minecraft:water",
                setblock(CHAMBER, "create_elsewhere:cloning_chamber"),
                "execute in minecraft:the_nether run forceload add -8 -8 8 8",
                "execute in minecraft:the_nether run fill -3 95 -3 3 105 3 minecraft:air",
                "execute in minecraft:the_nether run fill -3 106 -3 3 106 3 minecraft:netherrack",
                setblock(UNSTABLE_MATTER_SPOUT, "create:spout"), setblock(WATER_SPOUT, "create:spout")))
                server.runCommand(command);
            context.waitTicks(10);
            server.runOnServer(s -> check(!UnstableMatterFluid.openSky(s.overworld(), CAVE)
                && UnstableMatterFluid.openSky(s.overworld(), OPEN), "the cave has a roof and the open pour has the sky"));

            server.runOnServer(s -> {
                place(s.overworld(), CAVE, ElsewhereFluids.UNSTABLE_MATTER);
                place(s.overworld(), WATER, Fluids.WATER);
                place(s.getLevel(Level.END), END_CAVE, ElsewhereFluids.UNSTABLE_MATTER);
                place(s.overworld(), SMALL_ROOF, ElsewhereFluids.UNSTABLE_MATTER);
                check(((BucketItem) ElsewhereFluids.BUCKET_OF_UNSTABLE_MATTER).emptyContents(null, s.getLevel(Level.NETHER), NETHER,
                    null) && isUnstableMatter(s.getLevel(Level.NETHER), NETHER), "a Bucket of Unstable Matter empties in the Nether: "
                    + s.getLevel(Level.NETHER).getFluidState(NETHER));
            });
            waitUntil(context, server, s -> isUnstableMatter(s.overworld(), CAVE.atY(CEILING - 1)), 300,
                "Overworld: Unstable Matter rises to the ceiling");
            waitUntil(context, server, s -> isUnstableMatter(s.overworld(), CAVE.atY(CEILING - 1).east(2)), 300,
                "Overworld: and spreads out under it");
            waitUntil(context, server, s -> isUnstableMatter(s.getLevel(Level.END), END_CAVE.atY(CEILING - 1).east(2)), 300,
                "End: Unstable Matter rises to the ceiling and spreads out under it too");
            waitUntil(context, server, s -> isUnstableMatter(s.getLevel(Level.NETHER), NETHER.above(5)), 300,
                "Nether: Unstable Matter rises to the ceiling");
            server.runOnServer(s -> {
                for (ResourceKey<Level> dimension : List.of(Level.OVERWORLD, Level.END)) {
                    ServerLevel level = s.getLevel(dimension);
                    BlockPos pour = dimension == Level.END ? END_CAVE : CAVE;
                    check(!isUnstableMatter(level, pour.below()), dimension.identifier().getPath()
                        + ": nothing went down from the source: " + level.getFluidState(pour.below()));
                }
                check(s.overworld().getFluidState(WATER.below()).is(Fluids.FLOWING_WATER)
                    && s.overworld().getFluidState(WATER.above()).isEmpty(), "water still falls: below "
                    + s.overworld().getFluidState(WATER.below()) + ", above " + s.overworld().getFluidState(WATER.above()));
            });

            // the pool stops at the edge of its roof: nothing appears (and vanishes) out under open sky beside it
            waitUntil(context, server, s -> isUnstableMatter(s.overworld(), SMALL_ROOF.above(3).east()), 300,
                "Unstable Matter pools under a small roof");
            List<BlockPos> outside = new ArrayList<>();
            server.runOnServer(s -> {
                for (BlockPos pos : BlockPos.betweenClosed(1, 124, 5, 9, 124, 12))
                    if (UnstableMatterFluid.openSky(s.overworld(), pos))
                        outside.add(pos.immutable());
            });
            List<BlockPos> leaked = new ArrayList<>();
            for (int tick = 0; tick < 120; tick += 2) {
                server.runOnServer(s -> outside.stream().filter(pos -> isUnstableMatter(s.overworld(), pos))
                    .forEach(leaked::add));
                context.waitTicks(2);
            }
            check(!outside.isEmpty() && leaked.isEmpty(),
                "the pool stays under its roof (" + outside.size() + " open spots beside it): " + leaked);

            server.runOnServer(s -> {
                look(player(s), new Vec3(20.5, Y + 1, 15.5), new Vec3(20.5, Y + 4, 8.5));
                place(s.overworld(), OPEN, ElsewhereFluids.UNSTABLE_MATTER);
            });
            List<BlockPos> segments = new ArrayList<>();
            for (int up = 0; up <= 6; up++)
                segments.add(OPEN.above(up));
            segments.add(OPEN.east());
            int[] appeared = new int[segments.size()], vanished = new int[segments.size()];
            java.util.Arrays.fill(appeared, -1);
            java.util.Arrays.fill(vanished, -1);
            for (int tick = 0; tick < 260; tick++) {
                int now = tick;
                server.runOnServer(s -> {
                    for (int i = 0; i < segments.size(); i++) {
                        boolean there = isUnstableMatter(s.overworld(), segments.get(i));
                        if (there && appeared[i] < 0)
                            appeared[i] = now;
                        if (!there && appeared[i] >= 0 && vanished[i] < 0)
                            vanished[i] = now;
                        if (there && vanished[i] >= 0)
                            vanished[i] = Integer.MAX_VALUE;
                    }
                });
                if (tick == 70)
                    context.takeScreenshot("unstable_matter_open_sky_early");
                if (tick == 140)
                    context.takeScreenshot("unstable_matter_open_sky_late");
                context.waitTick();
            }
            String times = java.util.Arrays.toString(appeared) + " to " + java.util.Arrays.toString(vanished);
            boolean climbs = true, lasts = true;
            for (int i = 0; i < segments.size(); i++) {
                lasts &= appeared[i] >= 0 && Math.abs(vanished[i] - appeared[i] - UnstableMatterBlock.LIFETIME) <= 2;
                if (i > 0 && i <= 6)
                    climbs &= Math.abs(appeared[i] - appeared[i - 1] - 25) <= 2;
            }
            check(climbs, "under open sky it flows up a block every 25 ticks: " + times);
            check(lasts, "and each block, source or flowing, is gone for good after 80 ticks: " + times);

            server.runOnServer(s -> {
                place(s.overworld(), UNDER_WATER, ElsewhereFluids.UNSTABLE_MATTER);
                place(s.overworld(), SKY_TOP, ElsewhereFluids.UNSTABLE_MATTER);
            });
            context.waitTicks(40);
            server.runOnServer(s -> check(isUnstableMatter(s.overworld(), UNDER_WATER) && isUnstableMatter(s.overworld(), SKY_TOP.above()),
                "it is there under water and at the top of the world"));
            context.waitTicks(200);
            server.runOnServer(s -> {
                check(!isUnstableMatter(s.overworld(), UNDER_WATER), "under water it is gone too");
                boolean left = false;
                for (BlockPos pos : BlockPos.betweenClosed(SKY_TOP.offset(-3, -1, -3), SKY_TOP.offset(3, 3, 3)))
                    left |= isUnstableMatter(s.overworld(), pos);
                check(!left, "at the top of the world nothing of it stays");
            });

            server.runCommand("fill 4 125 8 6 125 10 minecraft:air");
            waitUntil(context, server, s -> {
                for (BlockPos pos : BlockPos.betweenClosed(1, SMALL_ROOF.getY(), 5, 9, 126, 12))
                    if (isUnstableMatter(s.overworld(), pos))
                        return false;
                return true;
            }, 1200, "a pool whose roof is taken off flows away and is gone");

            BlockPos again = new BlockPos(-8, 130, -4), over = new BlockPos(-8, 130, 2);
            BlockState thin = ((FlowingFluid) ElsewhereFluids.FLOWING_UNSTABLE_MATTER).getFlowing(4, false).createLegacyBlock();
            server.runOnServer(s -> {
                place(s.overworld(), again, ElsewhereFluids.UNSTABLE_MATTER);
                s.overworld().setBlockAndUpdate(over, thin);
            });
            context.waitTicks(60);
            // as Create's Hose Pulley takes a block away: without telling the block
            server.runOnServer(s -> s.overworld().setBlock(again, Blocks.AIR.defaultBlockState(), 2 | 16));
            context.waitTicks(5);
            server.runOnServer(s -> {
                place(s.overworld(), again, ElsewhereFluids.UNSTABLE_MATTER);
                place(s.overworld(), over, ElsewhereFluids.UNSTABLE_MATTER);
            });
            context.waitTicks(60);
            server.runOnServer(s -> check(s.overworld().getFluidState(again).isSource()
                && s.overworld().getFluidState(over).isSource(), "Unstable Matter poured again gets its full time: "
                + s.overworld().getFluidState(again) + ", " + s.overworld().getFluidState(over)));
            context.waitTicks(30);
            server.runOnServer(s -> check(!isUnstableMatter(s.overworld(), again) && !isUnstableMatter(s.overworld(), over),
                "and is gone after it"));

            BlockPos tall = new BlockPos(14, 122, -3);
            server.runCommand("fill 13 132 -4 15 132 -2 minecraft:stone");
            server.runOnServer(s -> place(s.overworld(), tall, ElsewhereFluids.UNSTABLE_MATTER));
            waitUntil(context, server, s -> isUnstableMatter(s.overworld(), tall.above(9)), 400, "a tall column under a roof");
            context.waitTicks(60);
            server.runCommand("fill 13 132 -4 15 132 -2 minecraft:air");
            waitUntil(context, server, s -> {
                for (int up = 0; up <= 9; up++)
                    if (isUnstableMatter(s.overworld(), tall.above(up)))
                        return false;
                return true;
            }, 140, "without it the whole column is gone");

            // a roof far above tells the Unstable Matter under water nothing when it goes: a random tick finds out
            BlockPos farRoof = UNDER_WATER.atY(122);
            server.runOnServer(s -> {
                s.overworld().setBlockAndUpdate(farRoof, Blocks.STONE.defaultBlockState());
                place(s.overworld(), UNDER_WATER, ElsewhereFluids.UNSTABLE_MATTER);
            });
            context.waitTicks(120);
            server.runOnServer(s -> {
                check(isUnstableMatter(s.overworld(), UNDER_WATER), "under water and a far roof it stays");
                s.overworld().setBlockAndUpdate(farRoof, Blocks.AIR.defaultBlockState());
            });
            server.runCommand("gamerule random_tick_speed 400");
            waitUntil(context, server, s -> !isUnstableMatter(s.overworld(), UNDER_WATER), 300, "without that roof it is gone");
            server.runCommand("gamerule random_tick_speed 3");

            BlockPos orphan = new BlockPos(-8, 122, 8);
            server.runOnServer(s -> s.overworld().setBlockAndUpdate(orphan, thin));
            context.waitTicks(60);
            server.runOnServer(s -> {
                check(isUnstableMatter(s.overworld(), orphan), "flowing Unstable Matter in the open");
                s.overworld().setBlockAndUpdate(orphan.above(5), Blocks.STONE.defaultBlockState());
            });
            waitUntil(context, server, s -> {
                for (int up = 0; up < 5; up++)
                    if (isUnstableMatter(s.overworld(), orphan.above(up)))
                        return false;
                return true;
            }, 400, "roofed over, unfed Unstable Matter drains away");

            Entity[] stands = new Entity[2];
            server.runOnServer(s -> {
                check(isUnstableMatter(s.overworld(), CAVE.above()), "a column of Unstable Matter to fall through");
                BlockPos[] spots = {CAVE.above(), new BlockPos(3, CAVE.getY() + 1, 3)};
                for (int i = 0; i < 2; i++) {
                    stands[i] = new ArmorStand(s.overworld(), spots[i].getX() + 0.5, spots[i].getY(), spots[i].getZ() + 0.5);
                    stands[i].setRemainingFireTicks(400);
                    s.overworld().addFreshEntity(stands[i]);
                }
            });
            double startY = CAVE.getY() + 1;
            context.waitTicks(8);
            server.runOnServer(s -> {
                check(stands[0].getY() < startY - 0.5 && Math.abs(stands[0].getY() - stands[1].getY()) < 1e-6,
                    "it falls through Unstable Matter as fast as through air: " + stands[0].getY() + " and " + stands[1].getY());
                check(stands[0].getX() == CAVE.getX() + 0.5 && stands[0].getZ() == CAVE.getZ() + 0.5,
                    "Unstable Matter doesn't push it: " + stands[0].position());
                check(!stands[0].isInLiquid() && stands[0].isOnFire() && stands[1].isOnFire(),
                    "Unstable Matter isn't water to it, and doesn't put it out");
                for (Entity stand : stands)
                    stand.discard();
            });

            server.runOnServer(s -> {
                ServerLevel nether = s.getLevel(Level.NETHER);
                BlockPos out = NETHER.offset(2, 0, 2);
                OpenEndedPipe pipe = new OpenEndedPipe(new BlockFace(out.below(), Direction.UP));
                pipe.manageSource(nether, null);
                FluidInventory handler = pipe.provideHandler();
                handler.setStack(0, new FluidStack(ElsewhereFluids.UNSTABLE_MATTER, 1000 * UnstableMatterTank.MB));
                handler.markDirty();
                check(isUnstableMatter(nether, out), "an open pipe pours Unstable Matter out in the Nether: " + nether.getFluidState(out));
            });

            // drawn in the world: a lone flowing Unstable Matter block hangs from the top of its block, a lone flowing water block
            // sits on its floor (looked at before their first tick, when they would change)
            BlockPos unstableMatterProbe = new BlockPos(18, 118, -4), waterProbe = new BlockPos(21, 118, -4);
            BlockPos amongSlabs = new BlockPos(18, 118, 0), stillProbe = new BlockPos(18, 118, 4);
            BlockPos flowProbe = new BlockPos(18, 118, 7);
            server.runOnServer(s -> {
                for (BlockPos pos : BlockPos.betweenClosed(amongSlabs.offset(-1, 0, -1), amongSlabs.offset(1, 0, 1)))
                    s.overworld().setBlock(pos, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 2);
                BlockState flowing = ((FlowingFluid) ElsewhereFluids.FLOWING_UNSTABLE_MATTER).getFlowing(4, false).createLegacyBlock();
                s.overworld().setBlock(amongSlabs, flowing, 2);
                s.overworld().setBlock(unstableMatterProbe, flowing, 2);
                for (BlockPos pos : List.of(flowProbe, flowProbe.east()))
                    s.overworld().setBlock(pos, flowing, 2);
                for (BlockPos pos : List.of(stillProbe, stillProbe.east()))
                    s.overworld().setBlock(pos, ElsewhereFluids.UNSTABLE_MATTER.defaultFluidState().createLegacyBlock(), 2);
                s.overworld().setBlock(waterProbe, Fluids.FLOWING_WATER.getFlowing(4, false).createLegacyBlock(), 2);
            });
            context.waitTicks(3);
            context.runOnClient(mc -> {
                Drawn unstableMatter = drawn(mc, unstableMatterProbe), water = drawn(mc, waterProbe), slabs = drawn(mc, amongSlabs);
                check(unstableMatter.maxY() > 0.99f && unstableMatter.minY() > 0.5f,
                    "a flowing Unstable Matter block is drawn from the top of its block down: " + unstableMatter);
                check(water.minY() < 0.01f && water.maxY() < 0.5f,
                    "a flowing water block is drawn from its floor up: " + water);
                check(unstableMatter.surfaceShade() > 0 && unstableMatter.surfaceShade() < 0.52f && unstableMatter.eastShade() > 0.55f,
                    "its surface is shaded as an underside, its sides as sides: " + unstableMatter);
                for (BlockPos pos : List.of(stillProbe, flowProbe)) {
                    Set<List<Float>> one = texturePatches(mc, pos), next = texturePatches(mc, pos.east());
                    check(!one.isEmpty() && !next.isEmpty() && java.util.Collections.disjoint(one, next),
                        (pos == stillProbe ? "still" : "flowing") + " blocks side by side show other specks: " + one
                            + " and " + next);
                }
                check(slabs.eastVertices() > 0, "among bottom slabs its sides are still drawn: " + slabs);
                check(Math.abs(slabs.minY() - (1 - 4 / 9f)) < 0.01f,
                    "and its surface meets them flat, not tapered: " + slabs);
            });

            server.runOnServer(s -> {
                fillTank(s.overworld(), UNSTABLE_MATTER_TANK, ElsewhereFluids.UNSTABLE_MATTER);
                fillTank(s.overworld(), WATER_TANK, Fluids.WATER);
                fillSpout(s.overworld(), UNSTABLE_MATTER_SPOUT, ElsewhereFluids.UNSTABLE_MATTER);
                fillSpout(s.overworld(), WATER_SPOUT, Fluids.WATER);
                if (s.overworld().getBlockEntity(CHAMBER) instanceof CloningChamberBlockEntity chamber)
                    chamber.tank().fill(CloningChamberBlockEntity.CAPACITY_MB / 2);
            });
            context.waitTicks(60);
            context.runOnClient(mc -> {
                FluidTankRenderer.FluidTankRenderState unstableMatter = renderState(mc, UNSTABLE_MATTER_TANK);
                FluidTankRenderer.FluidTankRenderState water = renderState(mc, WATER_TANK);
                if (unstableMatter == null || unstableMatter.fluid == null || water == null || water.fluid == null) {
                    check(false, "both tanks draw their fluid");
                    return;
                }
                float unstableMatterBottom = unstableMatter.fluid.yMin() + unstableMatter.translate, unstableMatterTop = unstableMatter.fluid.yMax() + unstableMatter.translate;
                float waterBottom = water.fluid.yMin() + water.translate, waterTop = water.fluid.yMax() + water.translate;
                check(Math.abs(unstableMatterTop - 2.75f) < 0.05f && unstableMatterBottom > 1.4f,
                    "the Unstable Matter hangs from the tank's lid, in its upper half: " + unstableMatterBottom + " to " + unstableMatterTop);
                check(unstableMatter.fluid.renderBottom(), "its underside (its surface) is drawn");
                check(Math.abs(waterBottom - 0.3125f) < 0.05f && waterTop < 1.6f,
                    "the water sits on the tank's floor, in its lower half: " + waterBottom + " to " + waterTop);
                CloningChamberRenderer.State chamber = extract(mc, mc.level.getBlockEntity(CHAMBER));
                check(chamber != null && chamber.unstableMatter != null && Math.abs(chamber.unstableMatter.yMax() - CloningChamberBlockEntity.UNSTABLE_MATTER_TOP) < 0.02f
                        && Math.abs(chamber.unstableMatter.yMin() - CloningChamberBlockEntity.UNSTABLE_MATTER_TOP + CloningChamberBlockEntity.UNSTABLE_MATTER_DEPTH / 2) < 0.05f,
                    "a half-full Cloning Chamber's Unstable Matter hangs from its top: " + (chamber == null || chamber.unstableMatter == null
                        ? "-" : chamber.unstableMatter.yMin() + " to " + chamber.unstableMatter.yMax()));
                SpoutRenderer.SpoutRenderState unstableMatterSpout = spoutState(mc, UNSTABLE_MATTER_SPOUT);
                SpoutRenderer.SpoutRenderState waterSpout = spoutState(mc, WATER_SPOUT);
                check(unstableMatterSpout != null && waterSpout != null && unstableMatterSpout.offset > waterSpout.offset + 0.2f,
                    "a half-full Spout draws Unstable Matter at the top and water lower: "
                        + (unstableMatterSpout == null ? "-" : unstableMatterSpout.offset) + " vs "
                        + (waterSpout == null ? "-" : waterSpout.offset));
            });

            for (Fluid fluid : List.of(Fluids.LAVA, AllFluids.HONEY, AllFluids.CHOCOLATE)) {
                server.runOnServer(s -> fillTank(s.overworld(), WATER_TANK, fluid));
                context.waitTicks(10);
                context.runOnClient(mc -> {
                    FluidTankRenderer.FluidTankRenderState tank = renderState(mc, WATER_TANK);
                    float bottom = tank.fluid == null ? -1 : tank.fluid.yMin() + tank.translate;
                    check(tank.fluid != null && Math.abs(bottom - 0.3125f) < 0.05f,
                        fluid + " sits on the tank's floor: " + bottom);
                });
            }
            server.runOnServer(s -> fillTank(s.overworld(), WATER_TANK, Fluids.WATER));

            server.runOnServer(s -> look(player(s), new Vec3(-2.5, 100, 15.5), new Vec3(-3, 101.2, 8.5)));
            context.waitTicks(30);
            context.takeScreenshot("unstable_matter_tanks");
            server.runOnServer(s -> look(player(s), new Vec3(2.5, Y - 3, 6.5), new Vec3(1, CEILING - 1, 0)));
            context.waitTicks(30);
            context.takeScreenshot("unstable_matter_under_ceiling");
            context.runOnClient(mc -> {
                RandomSource random = RandomSource.create(1);
                BlockPos pool = CAVE.atY(CEILING - 1).east(2);
                Vec3 from = new Vec3(pool.getX() + 0.5, pool.getY() + UnstableMatterFluid.surface(mc.level, pool,
                    mc.level.getFluidState(pool)), pool.getZ() + 0.5);
                Vec3 across = UnstableMatterFluid.arcAcross(mc.level, from, random);
                check(across != null && UnstableMatterFluid.floats(mc.level.getFluidState(BlockPos.containing(from.add(across)
                    .add(0, 0.01, 0))).getType()), "an arc comes down in the pool it left: " + across);
                check(UnstableMatterFluid.arcAcross(mc.level, from.add(0, -2, 0), random) == null, "no arc without a pool");
                mc.level.addParticle(ElsewhereParticleTypes.UNSTABLE_MATTER_DRIP, from.x, from.y, from.z, 0, 0, 0);
                if (across != null)
                    mc.level.addParticle(ElsewhereParticleTypes.UNSTABLE_MATTER_ARC, from.x, from.y, from.z, across.x, -0.8, across.z);
            });
            context.waitTicks(26);
            context.takeScreenshot("unstable_matter_drip_and_arc");
            context.waitTicks(60);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Unstable Matter falls up test failed: " + failures);
        LOGGER.info("Unstable Matter falls up test passed");
    }

    private record Vertex(float x, float y, float z, int color, float u, float v) {
    }

    /**
     * What the fluid renderer draws in one block: the lowest and highest y (0 to 1), the vertices on its east face, and
     * how bright its surface and that face are shaded (0 to 1).
     */
    private record Drawn(float minY, float maxY, int eastVertices, float surfaceShade, float eastShade) {
    }

    private static List<Vertex> vertices(Minecraft mc, BlockPos pos) {
        List<Vertex> vertices = new ArrayList<>();
        new net.minecraft.client.renderer.block.FluidRenderer(mc.getModelManager().getFluidStateModelSet())
            .tesselate(mc.level, pos, layer -> new CapturingConsumer(vertices), mc.level.getBlockState(pos),
                mc.level.getFluidState(pos));
        return vertices;
    }

    /** Where on the atlas each quad drawn in one block takes its texture from: its u and v, from and to. */
    private static Set<List<Float>> texturePatches(Minecraft mc, BlockPos pos) {
        List<Vertex> vertices = vertices(mc, pos);
        Set<List<Float>> patches = new java.util.HashSet<>();
        for (int quad = 0; quad < vertices.size(); quad += 4) {
            var u = vertices.subList(quad, quad + 4).stream().mapToDouble(Vertex::u).summaryStatistics();
            var v = vertices.subList(quad, quad + 4).stream().mapToDouble(Vertex::v).summaryStatistics();
            patches.add(List.of((float) u.getMin(), (float) u.getMax(), (float) v.getMin(), (float) v.getMax()));
        }
        return patches;
    }

    private static Drawn drawn(Minecraft mc, BlockPos pos) {
        List<Vertex> vertices = vertices(mc, pos);
        int base = pos.getY() & 15;
        // the east side face, which the renderer sets 0.001 in (the surface reaches the edge itself)
        float east = (pos.getX() & 15) + 1 - 0.001F;
        float minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE, surfaceShade = -1, eastShade = -1;
        int eastVertices = 0;
        for (int quad = 0; quad < vertices.size(); quad += 4) {
            Vertex a = vertices.get(quad), c = vertices.get(quad + 2);
            float shade = (a.color() >> 16 & 255) / 255f;
            for (Vertex vertex : vertices.subList(quad, quad + 4)) {
                minY = Math.min(minY, vertex.y() - base);
                maxY = Math.max(maxY, vertex.y() - base);
            }
            boolean flat = Math.abs(a.x() - c.x()) > 0.5f && Math.abs(a.z() - c.z()) > 0.5f;
            if (flat && a.y() - base > 0.01f && a.y() - base < 0.99f)
                surfaceShade = shade;
            if (Math.abs(a.x() - east) < 0.0005f && Math.abs(c.x() - east) < 0.0005f) {
                eastVertices += 4;
                eastShade = shade;
            }
        }
        return new Drawn(minY, maxY, eastVertices, surfaceShade, eastShade);
    }

    /** Takes the vertices the fluid renderer adds (all through the one {@code addVertex}) and keeps them. */
    private record CapturingConsumer(List<Vertex> vertices)
        implements com.mojang.blaze3d.vertex.VertexConsumer {
        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx,
            float ny, float nz) {
            vertices.add(new Vertex(x, y, z, color, u, v));
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer addVertex(float x, float y, float z) {
            throw new UnsupportedOperationException();
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer setColor(int r, int g, int b, int a) {
            throw new UnsupportedOperationException();
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer setColor(int color) {
            throw new UnsupportedOperationException();
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer setUv(float u, float v) {
            throw new UnsupportedOperationException();
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer setUv1(int u, int v) {
            throw new UnsupportedOperationException();
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer setUv2(int u, int v) {
            throw new UnsupportedOperationException();
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer setUv3(float u, float v) {
            throw new UnsupportedOperationException();
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer setNormal(float x, float y, float z) {
            throw new UnsupportedOperationException();
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer setLineWidth(float width) {
            throw new UnsupportedOperationException();
        }
    }

    private static void place(ServerLevel level, BlockPos pos, Fluid fluid) {
        level.setBlockAndUpdate(pos, fluid.defaultFluidState().createLegacyBlock());
    }

    private static boolean isUnstableMatter(ServerLevel level, BlockPos pos) {
        FluidState state = level.getFluidState(pos);
        return state.getType().isSame(ElsewhereFluids.UNSTABLE_MATTER);
    }

    private static void fillTank(ServerLevel level, BlockPos pos, Fluid fluid) {
        if (!(level.getBlockEntity(pos) instanceof FluidTankBlockEntity tank)) {
            return;
        }
        FluidTankBlockEntity controller = tank.getControllerBE();
        int capacity = controller.getTankInventory().getMaxAmountPerStack();
        controller.getTankInventory().setFluid(new FluidStack(fluid, capacity / 2));
        controller.notifyUpdate();
    }

    private static void fillSpout(ServerLevel level, BlockPos pos, Fluid fluid) {
        if (level.getBlockEntity(pos) instanceof SpoutBlockEntity spout) {
            spout.tank.getPrimaryHandler().setFluid(new FluidStack(fluid, 500 * UnstableMatterTank.MB));
            spout.tank.getPrimaryHandler().markDirty();
            spout.notifyUpdate();
        }
    }

    private static FluidTankRenderer.FluidTankRenderState renderState(Minecraft mc, BlockPos pos) {
        return mc.level.getBlockEntity(pos) instanceof FluidTankBlockEntity tank
            ? extract(mc, tank.getControllerBE()) : null;
    }

    private static SpoutRenderer.SpoutRenderState spoutState(Minecraft mc, BlockPos pos) {
        return extract(mc, mc.level.getBlockEntity(pos));
    }

    /** What the block entity's renderer would draw this frame. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <S extends BlockEntityRenderState> S extract(Minecraft mc, BlockEntity be) {
        if (be == null)
            return null;
        BlockEntityRenderer renderer = mc.getBlockEntityRenderDispatcher().getRenderer(be);
        if (renderer == null)
            return null;
        BlockEntityRenderState state = renderer.createRenderState();
        renderer.extractRenderState(be, state, 1, mc.player.getEyePosition(), null);
        return (S) state;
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
