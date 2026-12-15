package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper.FluidRenderState;
import com.zurrtum.create.client.content.fluids.spout.SpoutRenderer;
import com.zurrtum.create.client.content.fluids.tank.FluidTankRenderer;
import com.zurrtum.create.content.fluids.spout.SpoutBlockEntity;
import com.zurrtum.create.content.fluids.tank.FluidTankBlockEntity;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.client.droneport.DroneportRenderer;
import io.github.soryyyn.elsewhere.client.gloam.CloningChamberRenderer;
import io.github.soryyyn.elsewhere.droneport.DroneportBlockEntity;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.fluid.GloamFluid;
import io.github.soryyyn.elsewhere.gloam.CloningChamberBlockEntity;
import io.github.soryyyn.elsewhere.gloam.GloamTank;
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
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Gloam falls upward: poured under a ceiling it rises to it and spreads under it, in the Overworld and in the End,
 * while water next to it still falls; emptied from a bucket in the Nether it rises too; a pool stops at the edge of its
 * roof; under open sky it rises and is gone. A flowing block is drawn hanging from the top of its block. A half-full
 * 3-block Fluid Tank shows its Gloam in the upper half and its water in the lower, a Spout draws Gloam at the top, and
 * the Droneport's and the Cloning Chamber's Gloam hang from their tops.
 */
public class GloamFallsUpClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Each pour starts 4 under a stone ceiling. */
    private static final int Y = 106, CEILING = 110;
    private static final BlockPos CAVE = new BlockPos(0, Y, 0);
    private static final BlockPos WATER = new BlockPos(8, Y, 0);
    private static final BlockPos OPEN = new BlockPos(16, Y, 0);
    private static final BlockPos END_CAVE = new BlockPos(200, Y, 200);
    private static final BlockPos GLOAM_TANK = new BlockPos(-6, 100, 8);
    private static final BlockPos WATER_TANK = GLOAM_TANK.east(2);
    private static final BlockPos GLOAM_SPOUT = GLOAM_TANK.east(4);
    private static final BlockPos WATER_SPOUT = GLOAM_TANK.east(5);
    private static final BlockPos DRONEPORT = new BlockPos(2, 100, 10);
    private static final BlockPos CHAMBER = new BlockPos(4, 100, 10);
    /** Poured under a 3x3 roof at y 125: Gloam spreads 3 blocks, past the roof's edge. */
    private static final BlockPos SMALL_ROOF = new BlockPos(5, 121, 9);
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
                // ceilings over the Gloam and the water, none over the open-sky pour
                "fill -4 " + CEILING + " -4 12 " + CEILING + " 4 minecraft:stone",
                "fill -4 " + (Y - 4) + " -4 12 " + (Y - 4) + " 4 minecraft:stone",
                "execute in minecraft:the_end run forceload add 190 190 210 210",
                "execute in minecraft:the_end run fill 194 " + (Y - 4) + " 194 206 " + (CEILING + 2)
                    + " 206 minecraft:air",
                "execute in minecraft:the_end run fill 196 " + CEILING + " 196 204 " + CEILING
                    + " 204 minecraft:end_stone",
                // the tanks: 3 high, and the spouts on a floor
                "fill -6 100 8 -6 102 8 create:fluid_tank", "fill -4 100 8 -4 102 8 create:fluid_tank",
                "fill -6 99 6 0 99 10 minecraft:stone",
                "fill 4 125 8 6 125 10 minecraft:stone",
                setblock(DRONEPORT, "create_elsewhere:droneport"), setblock(CHAMBER, "create_elsewhere:cloning_chamber"),
                "execute in minecraft:the_nether run forceload add -8 -8 8 8",
                "execute in minecraft:the_nether run fill -3 95 -3 3 105 3 minecraft:air",
                "execute in minecraft:the_nether run fill -3 106 -3 3 106 3 minecraft:netherrack",
                setblock(GLOAM_SPOUT, "create:spout"), setblock(WATER_SPOUT, "create:spout")))
                server.runCommand(command);
            context.waitTicks(10);
            server.runOnServer(s -> check(!GloamFluid.openSky(s.overworld(), CAVE)
                && GloamFluid.openSky(s.overworld(), OPEN), "the cave has a roof and the open pour has the sky"));

            // poured: Gloam rises, water falls
            server.runOnServer(s -> {
                place(s.overworld(), CAVE, ElsewhereFluids.GLOAM);
                place(s.overworld(), WATER, Fluids.WATER);
                place(s.getLevel(Level.END), END_CAVE, ElsewhereFluids.GLOAM);
                place(s.overworld(), SMALL_ROOF, ElsewhereFluids.GLOAM);
                check(((BucketItem) ElsewhereFluids.GLOAM_BUCKET).emptyContents(null, s.getLevel(Level.NETHER), NETHER,
                    null) && isGloam(s.getLevel(Level.NETHER), NETHER), "a Gloam bucket empties in the Nether: "
                    + s.getLevel(Level.NETHER).getFluidState(NETHER));
            });
            waitUntil(context, server, s -> isGloam(s.overworld(), CAVE.atY(CEILING - 1)), 300,
                "Overworld: Gloam rises to the ceiling");
            waitUntil(context, server, s -> isGloam(s.overworld(), CAVE.atY(CEILING - 1).east(2)), 300,
                "Overworld: and spreads out under it");
            waitUntil(context, server, s -> isGloam(s.getLevel(Level.END), END_CAVE.atY(CEILING - 1).east(2)), 300,
                "End: Gloam rises to the ceiling and spreads out under it too");
            waitUntil(context, server, s -> isGloam(s.getLevel(Level.NETHER), NETHER.above(5)), 300,
                "Nether: Gloam rises to the ceiling");
            server.runOnServer(s -> {
                for (ResourceKey<Level> dimension : List.of(Level.OVERWORLD, Level.END)) {
                    ServerLevel level = s.getLevel(dimension);
                    BlockPos pour = dimension == Level.END ? END_CAVE : CAVE;
                    check(!isGloam(level, pour.below()), dimension.identifier().getPath()
                        + ": nothing went down from the source: " + level.getFluidState(pour.below()));
                }
                check(s.overworld().getFluidState(WATER.below()).is(Fluids.FLOWING_WATER)
                    && s.overworld().getFluidState(WATER.above()).isEmpty(), "water still falls: below "
                    + s.overworld().getFluidState(WATER.below()) + ", above " + s.overworld().getFluidState(WATER.above()));
            });

            // the pool stops at the edge of its roof: nothing appears (and vanishes) out under open sky beside it
            waitUntil(context, server, s -> isGloam(s.overworld(), SMALL_ROOF.above(3).east()), 300,
                "Gloam pools under a small roof");
            List<BlockPos> outside = new ArrayList<>();
            server.runOnServer(s -> {
                for (BlockPos pos : BlockPos.betweenClosed(1, 124, 5, 9, 124, 12))
                    if (GloamFluid.openSky(s.overworld(), pos))
                        outside.add(pos.immutable());
            });
            List<BlockPos> leaked = new ArrayList<>();
            for (int tick = 0; tick < 120; tick += 2) {
                server.runOnServer(s -> outside.stream().filter(pos -> isGloam(s.overworld(), pos))
                    .forEach(leaked::add));
                context.waitTicks(2);
            }
            check(!outside.isEmpty() && leaked.isEmpty(),
                "the pool stays under its roof (" + outside.size() + " open spots beside it): " + leaked);

            // under open sky it rises, then it is gone
            server.runOnServer(s -> place(s.overworld(), OPEN, ElsewhereFluids.GLOAM));
            boolean[] rose = new boolean[1];
            waitUntil(context, server, s -> {
                rose[0] |= isGloam(s.overworld(), OPEN.above());
                return rose[0] && !isGloam(s.overworld(), OPEN) && !isGloam(s.overworld(), OPEN.above());
            }, 1200, "under open sky it rises and is gone");

            // drawn in the world: a lone flowing Gloam block hangs from the top of its block, a lone flowing water block
            // sits on its floor (looked at before their first tick, when they would change)
            BlockPos gloamProbe = new BlockPos(18, 118, -4), waterProbe = new BlockPos(21, 118, -4);
            BlockPos besideSlab = new BlockPos(18, 118, 0);
            server.runOnServer(s -> {
                s.overworld().setBlock(besideSlab, ((net.minecraft.world.level.material.FlowingFluid)
                    ElsewhereFluids.FLOWING_GLOAM).getFlowing(4, false).createLegacyBlock(), 2);
                s.overworld().setBlock(besideSlab.east(), net.minecraft.world.level.block.Blocks.SMOOTH_STONE_SLAB
                    .defaultBlockState(), 2);
                s.overworld().setBlock(gloamProbe, ((net.minecraft.world.level.material.FlowingFluid)
                    ElsewhereFluids.FLOWING_GLOAM).getFlowing(4, false).createLegacyBlock(), 2);
                s.overworld().setBlock(waterProbe, Fluids.FLOWING_WATER.getFlowing(4, false).createLegacyBlock(), 2);
            });
            context.waitTicks(3);
            context.runOnClient(mc -> {
                float[] gloam = drawnY(mc, gloamProbe);
                float[] water = drawnY(mc, waterProbe);
                check(gloam[1] > 0.99f && gloam[0] > 0.5f,
                    "a flowing Gloam block is drawn from the top of its block down: " + gloam[0] + " to " + gloam[1]);
                check(water[0] < 0.01f && water[1] < 0.5f,
                    "a flowing water block is drawn from its floor up: " + water[0] + " to " + water[1]);
                float[] beside = drawnY(mc, besideSlab);
                check(beside[2] > 0, "hanging Gloam beside a bottom slab still draws its side there: "
                    + (int) beside[2] + " vertices");
            });

            // half full: Gloam in the upper half of the tank, water in the lower
            server.runOnServer(s -> {
                fillTank(s.overworld(), GLOAM_TANK, ElsewhereFluids.GLOAM);
                fillTank(s.overworld(), WATER_TANK, Fluids.WATER);
                fillSpout(s.overworld(), GLOAM_SPOUT, ElsewhereFluids.GLOAM);
                fillSpout(s.overworld(), WATER_SPOUT, Fluids.WATER);
                if (s.overworld().getBlockEntity(DRONEPORT) instanceof DroneportBlockEntity port)
                    port.gloam().fill(port.gloam().capacityMillibuckets() / 2);
                if (s.overworld().getBlockEntity(CHAMBER) instanceof CloningChamberBlockEntity chamber)
                    chamber.tank().fill(CloningChamberBlockEntity.CAPACITY_MB / 2);
            });
            context.waitTicks(60);
            context.runOnClient(mc -> {
                FluidTankRenderer.FluidTankRenderState gloam = renderState(mc, GLOAM_TANK);
                FluidTankRenderer.FluidTankRenderState water = renderState(mc, WATER_TANK);
                if (gloam == null || gloam.fluid == null || water == null || water.fluid == null) {
                    check(false, "both tanks draw their fluid");
                    return;
                }
                float gloamBottom = gloam.fluid.yMin() + gloam.translate, gloamTop = gloam.fluid.yMax() + gloam.translate;
                float waterBottom = water.fluid.yMin() + water.translate, waterTop = water.fluid.yMax() + water.translate;
                check(Math.abs(gloamTop - 2.75f) < 0.05f && gloamBottom > 1.4f,
                    "the Gloam hangs from the tank's lid, in its upper half: " + gloamBottom + " to " + gloamTop);
                check(gloam.fluid.renderBottom(), "its underside (its surface) is drawn");
                check(Math.abs(waterBottom - 0.3125f) < 0.05f && waterTop < 1.6f,
                    "the water sits on the tank's floor, in its lower half: " + waterBottom + " to " + waterTop);
                DroneportRenderer.State port = extract(mc, mc.level.getBlockEntity(DRONEPORT));
                check(port != null && port.fluid != null && Math.abs(port.fluid.yMax() - 14 / 16f) < 0.02f
                        && Math.abs(port.fluid.yMin() - 0.5f) < 0.05f,
                    "a half-full Droneport's Gloam hangs from its rim: " + (port == null || port.fluid == null ? "-"
                        : port.fluid.yMin() + " to " + port.fluid.yMax()));
                CloningChamberRenderer.State chamber = extract(mc, mc.level.getBlockEntity(CHAMBER));
                check(chamber != null && chamber.gloam != null && Math.abs(chamber.gloam.yMax() - 15 / 16f) < 0.02f
                        && Math.abs(chamber.gloam.yMin() - 0.5f) < 0.05f,
                    "a half-full Cloning Chamber's Gloam hangs from its top: " + (chamber == null || chamber.gloam == null
                        ? "-" : chamber.gloam.yMin() + " to " + chamber.gloam.yMax()));
                SpoutRenderer.SpoutRenderState gloamSpout = spoutState(mc, GLOAM_SPOUT);
                SpoutRenderer.SpoutRenderState waterSpout = spoutState(mc, WATER_SPOUT);
                check(gloamSpout != null && waterSpout != null && gloamSpout.offset > waterSpout.offset + 0.2f,
                    "a half-full Spout draws Gloam at the top and water lower: "
                        + (gloamSpout == null ? "-" : gloamSpout.offset) + " vs "
                        + (waterSpout == null ? "-" : waterSpout.offset));
            });

            // to look at: the tanks and spouts, and the Gloam under the ceiling
            server.runOnServer(s -> look(player(s), new Vec3(-2.5, 100, 15.5), new Vec3(-3, 101.2, 8.5)));
            context.waitTicks(30);
            context.takeScreenshot("gloam_tanks");
            server.runOnServer(s -> look(player(s), new Vec3(2.5, Y - 3, 6.5), new Vec3(1, CEILING - 1, 0)));
            context.waitTicks(30);
            context.takeScreenshot("gloam_under_ceiling");
        }
        if (!failures.isEmpty())
            throw new AssertionError("Gloam falls up test failed: " + failures);
        LOGGER.info("Gloam falls up test passed");
    }

    /**
     * The lowest and highest y the fluid renderer draws the fluid at {@code pos} at, within its block (0 to 1), and how
     * many vertices it puts on the block's east face.
     */
    private static float[] drawnY(Minecraft mc, BlockPos pos) {
        float[] range = {Float.MAX_VALUE, -Float.MAX_VALUE, 0};
        int base = pos.getY() & 15;
        // the east side face, which the renderer sets 0.001 in (the surface reaches the edge itself)
        float east = (pos.getX() & 15) + 1 - 0.001F;
        com.mojang.blaze3d.vertex.VertexConsumer capture = new CapturingConsumer((x, y) -> {
            range[0] = Math.min(range[0], y - base);
            range[1] = Math.max(range[1], y - base);
            if (Math.abs(x - east) < 0.0005f)
                range[2]++;
        });
        new net.minecraft.client.renderer.block.FluidRenderer(mc.getModelManager().getFluidStateModelSet())
            .tesselate(mc.level, pos, layer -> capture, mc.level.getBlockState(pos), mc.level.getFluidState(pos));
        return range;
    }

    /** Takes the vertices the fluid renderer adds (all through the one {@code addVertex}) and passes on x and y. */
    private record CapturingConsumer(java.util.function.BiConsumer<Float, Float> xy)
        implements com.mojang.blaze3d.vertex.VertexConsumer {
        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx,
            float ny, float nz) {
            xy.accept(x, y);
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

    private static boolean isGloam(ServerLevel level, BlockPos pos) {
        FluidState state = level.getFluidState(pos);
        return state.getType().isSame(ElsewhereFluids.GLOAM);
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
            spout.tank.getPrimaryHandler().setFluid(new FluidStack(fluid, 500 * GloamTank.MB));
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
