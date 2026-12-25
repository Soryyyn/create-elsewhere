package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import com.zurrtum.create.content.logistics.box.PackageItem;
import io.github.soryyyn.elsewhere.depths.CableItem;
import io.github.soryyyn.elsewhere.depths.Depth;
import io.github.soryyyn.elsewhere.depths.dome.Domes;
import io.github.soryyyn.elsewhere.depths.world.Ruins;
import io.github.soryyyn.elsewhere.depths.world.Underside;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Camera;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/** The void under the End generates as it should, and looks like it. */
public class DepthsClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        int distance = context.computeOnClient(mc -> mc.options.renderDistance().get());
        context.runOnClient(mc -> {
            mc.options.renderDistance().set(16);
            if (!mc.gui.hud.isHidden())
                mc.gui.hud.toggle();
        });
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule spawn_mobs false", "gamemode spectator @a"))
                server.runCommand(command);
            bricks(server);
            look(context, server);
        } finally {
            context.runOnClient(mc -> {
                mc.options.renderDistance().set(distance);
                if (mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
        }
        if (!failures.isEmpty())
            throw new AssertionError("Depths test failed: " + failures);
    }

    private void bricks(TestServerContext server) {
        for (Block[] pair : new Block[][] {{DepthsBlocks.DRIFTSTONE, DepthsBlocks.DRIFTSTONE_BRICKS},
            {DepthsBlocks.DARK_DRIFTSTONE, DepthsBlocks.DARK_DRIFTSTONE_BRICKS}, {DepthsBlocks.TIDESTONE, DepthsBlocks.TIDESTONE_BRICKS}}) {
            // Arrange
            ItemStack stone = new ItemStack(pair[0]);
            CraftingInput square = CraftingInput.of(2, 2, List.of(stone, stone, stone, stone));

            // Act
            ItemStack crafted = server.computeOnServer(s -> s.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, square, s.overworld())
                .map(recipe -> recipe.value().assemble(square)).orElse(ItemStack.EMPTY));
            ItemStack cut = server.computeOnServer(s -> s.getRecipeManager()
                .getRecipeFor(RecipeType.STONECUTTING, new SingleRecipeInput(stone), s.overworld())
                .map(recipe -> recipe.value().assemble(new SingleRecipeInput(stone))).orElse(ItemStack.EMPTY));

            // Assert
            check(crafted.is(pair[1].asItem()) && crafted.getCount() == 4, "4 " + stone + " make 4 bricks: " + crafted);
            check(cut.is(pair[1].asItem()) && cut.getCount() == 1, "a stonecutter makes bricks of " + stone + ": " + cut);
        }
    }

    private void look(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos ruins = server.computeOnServer(s -> underIsland(s.getLevel(Level.END)));
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.getLevel(Level.END),
            ruins.getX(), -200, ruins.getZ(), Set.of(), 0, 0, true));
        context.waitTicks(20);
        context.waitFor(mc -> mc.level != null && mc.levelRenderer.hasRenderedAllSections(), 2400);
        int low = server.computeOnServer(s -> underside(s.getLevel(Level.END), ruins));
        BlockPos rig = server.computeOnServer(s -> nearest(s.getLevel(Level.END), at(ruins, -190), DepthsBlocks.UMBRITE_LAMP));
        BlockPos edge = server.computeOnServer(s -> edge(s.getLevel(Level.END), ruins));
        LOGGER.info("Ruins at {}, rig at {}, underside at {}, edge at {}", ruins, rig, low, edge);

        // Act & Assert
        stand(context, server, edge.offset(-20, 0, 0), 20, 64, "0_from_above");
        stand(context, server, at(ruins, low - 4).offset(-70, 0, 30), -110, -14, "1_underside");
        stand(context, server, at(ruins, low - 12).offset(60, 0, 60), 150, -30, "1_underside_near");
        String seen = server.computeOnServer(s -> seenFromAbove(s.getLevel(Level.END), ruins));
        check(seen.isEmpty(), "the mist hides all that hangs under the islands, but not " + seen);
        BlockPos hut = server.computeOnServer(s -> nearest(s.getLevel(Level.END), at(ruins, -15), DepthsBlocks.PLUMBWOOD_PLANKS));
        check(!hut.equals(at(ruins, -15)), "huts hang under the island, at " + hut);
        stand(context, server, hut.offset(-26, -6, -26), -45, -6, "1_huts");
        stand(context, server, hut.offset(24, -16, -20), 50, -24, "1_huts_below");
        BlockPos strands = server.computeOnServer(s -> nearest(s.getLevel(Level.END), at(ruins, -15), DepthsBlocks.UNDERMOSS_STRANDS));
        check(server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(strands.above()).is(DepthsBlocks.UNDERMOSS)), "strands hang under the moss, at " + strands);
        stand(context, server, strands.offset(-6, -4, -6), -45, -22, "1_strands");
        server.runOnServer(s -> s.getLevel(Level.END).removeBlock(strands.above(), false));
        check(server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(strands).isAir()), "and go when the moss goes");
        BlockPos dome = machine(server, at(ruins, -15), PressureMachines.VOID_DOME);
        stand(context, server, dome.offset(-9, 5, -9), -45, 18, "1_still_dome");
        check(server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(dome.below()).is(AllBlocks.COGWHEEL)), "it stands on a cogwheel");
        server.runOnServer(s -> motor(s.getLevel(Level.END), dome.below(2), Direction.UP, 32));
        context.waitTicks(50);
        check(server.computeOnServer(s -> bubble(s.getLevel(Level.END), dome).radius()) == 4, "its bubble opens once somebody turns the cogwheel");
        stand(context, server, dome.offset(-9, 5, -9), -45, 18, "1_turned_dome");
        BlockPos digging = server.computeOnServer(s -> nearest(s.getLevel(Level.END), at(ruins, -220), Blocks.RAIL));
        check(!digging.equals(at(ruins, -220)), "somebody dug in the Lightless, at " + digging);
        stand(context, server, digging.offset(-24, 8, -24), -45, 12, "3_digging");
        stand(context, server, digging.offset(24, 2, 20), 130, 0, "3_digging_b");
        stand(context, server, at(ruins, -40).offset(-50, 0, 60), -140, 8, "2_shallows");
        stand(context, server, at(ruins, -70).offset(20, 0, 30), 160, 78, "2_shallows_down");
        stand(context, server, rig.offset(-34, 10, -28), -50, 10, "3_lightless_rig");
        stand(context, server, rig.offset(36, -14, 20), 120, -18, "3_lightless_rig_below");
        stand(context, server, at(ruins, -250).offset(40, 0, 60), 150, 30, "3_lightless_down");
        stand(context, server, ruins.offset(-52, 8, -52), -45, 8, "4_horizon_ruins");
        stand(context, server, ruins.offset(52, 22, -44), 50, 20, "4_horizon_ruins_above");
        stand(context, server, ruins.offset(44, -26, 50), 139, -20, "4_horizon_ruins_below");
        stand(context, server, ruins.offset(-40, 2, 46), -139, 0, "4_horizon_ruins_side");
        BlockPos lamp = server.computeOnServer(s -> nearest(s.getLevel(Level.END), ruins, DepthsBlocks.UMBRITE_LAMP));
        check(!lamp.equals(ruins), "the ruins are there, with a lamp that still burns at " + lamp);
        BlockPos lightless = at(ruins, -220), horizon = at(ruins, -420);
        check(!server.computeOnServer(s -> nearest(s.getLevel(Level.END), lightless, DepthsBlocks.DARK_DRIFTSTONE)).equals(lightless), "the Lightless is made of Dark Driftstone");
        BlockPos rock = server.computeOnServer(s -> nearest(s.getLevel(Level.END), horizon, DepthsBlocks.TIDESTONE));
        check(!rock.equals(horizon), "the Event Horizon is made of Tidestone, at " + rock);
        check(server.computeOnServer(s -> nearest(s.getLevel(Level.END), horizon, DepthsBlocks.DARK_DRIFTSTONE)).equals(horizon), "and no longer of Dark Driftstone");
        stand(context, server, rock.offset(-12, 5, -12), -45, 18, "4_horizon_tidestone");
        stand(context, server, lamp.offset(-13, 5, -13), -45, 12, "4_horizon_lamp");
        BlockPos drill = machine(server, digging, AllBlocks.MECHANICAL_DRILL);
        Direction rockwards = server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(drill).getValue(BlockStateProperties.FACING));
        stand(context, server, drill.relative(rockwards.getClockWise(), 6).relative(rockwards, 3).above(3), rockwards.getCounterClockWise().toYRot() - 27, 25,
            "3_digging_drill");
        BlockPos mirror = server.computeOnServer(s -> nearest(s.getLevel(Level.END), ruins.above(30), DepthsBlocks.DRIFTSILVER_BLOCK));
        stand(context, server, mirror.offset(12, 0, 0), 90, 0, "4_tower_lamp");
        stand(context, server, mirror.offset(17, -8, 15), 131, -14, "4_tower_lamp_b");
        loot(server, "a hut", hut, Blocks.BARREL);
        loot(server, "a Lost Rig", rig, Blocks.BARREL);
        loot(server, "a digging", digging, Blocks.BARREL);
        loot(server, "the ruins", ruins, Blocks.CHEST);
        behindTheMist(context, server, ruins);
        falls(context, server, ruins);
        packed(context, server, ruins);
        carried(context, server, ruins);
        for (Depth depth : Depth.values())
            check(server.computeOnServer(s -> s.getLevel(Level.END).getBiome(at(ruins, depth.top - 20))
                .is(depth.biome)), "the void has the biome " + depth);
    }

    private BlockPos machine(TestServerContext server, BlockPos near, Block machine) {
        BlockPos found = server.computeOnServer(s -> nearest(s.getLevel(Level.END), near, machine));
        check(!found.equals(near), "a machine was left there, " + machine + " at " + found);
        return found;
    }

    private void loot(TestServerContext server, String where, BlockPos near, Block in) {
        String found = server.computeOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            if (!(end.getBlockEntity(nearest(end, near, in)) instanceof RandomizableContainerBlockEntity container))
                return "";
            container.unpackLootTable(null);
            List<String> items = new ArrayList<>();
            for (int i = 0; i < container.getContainerSize(); i++)
                if (!container.getItem(i).isEmpty())
                    items.add(container.getItem(i).toString());
            return String.join(", ", items);
        });
        check(!found.isEmpty(), "there is loot in " + where + ": " + found);
    }

    /** What is past the next bank of mist isn't drawn, but it is again before one is through. */
    private void behindTheMist(ClientGameTestContext context, TestServerContext server, BlockPos ruins) {
        // Arrange
        BlockPos over = ruins.offset(80, 0, 80);

        // Act
        stand(context, server, over.atY(-84), 30, 60, "2_over_the_mist");
        int hidden = context.computeOnClient(mc -> mc.levelExtractor.countRenderedSections());
        boolean above = seesBelow(context, 24), below = seesBelow(context, 60);
        stand(context, server, over.atY(-100), 30, 60, "2_at_the_mist");
        int drawn = context.computeOnClient(mc -> mc.levelExtractor.countRenderedSections());

        // Assert
        check(above && !below, "the mist hides what is under it, but not what is over it: " + above + ", " + below);
        check(seesBelow(context, 60), "close to it all is there again");
        check(drawn > hidden * 1.5, "so fewer pieces of the world are drawn, " + hidden + " instead of " + drawn);
    }

    private static boolean seesBelow(ClientGameTestContext context, int blocks) {
        return context.computeOnClient(mc -> {
            Camera camera = mc.gameRenderer.mainCamera();
            Vec3 far = camera.position().add(new Vec3(camera.forwardVector()).scale(blocks / Math.sin(Math.toRadians(60))));
            return camera.getCullFrustum().isVisible(AABB.ofSize(far, 1, 1, 1));
        });
    }

    /** The void spares packages too: one on a block stays there, one that falls is gone only past the bottom. */
    private void packed(ClientGameTestContext context, TestServerContext server, BlockPos ruins) {
        // Arrange
        BlockPos block = at(ruins, -200).offset(-30, 0, 20);
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.getLevel(Level.END), block.getX(), -190, block.getZ(), Set.of(), 0, 0, true));
        context.waitTicks(20);

        // Act
        int[] ids = server.computeOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            end.setBlockAndUpdate(block, Blocks.END_STONE.defaultBlockState());
            for (int up = 1; up <= 3; up++)
                end.setBlockAndUpdate(block.above(up), Blocks.AIR.defaultBlockState());
            return new int[] {pack(end, Vec3.atBottomCenterOf(block.above())), pack(end, Vec3.atBottomCenterOf(block.atY(end.getMinY() - 40)))};
        });
        context.waitTicks(1200);

        // Assert
        check(server.computeOnServer(s -> s.getLevel(Level.END).getEntity(ids[0]) instanceof PackageEntity stands && stands.isAlive()
            && stands.blockPosition().equals(block.above())), "a package on a block at -200 is still there after a minute");
        check(server.computeOnServer(s -> s.getLevel(Level.END).getEntity(ids[1])) == null, "a package that falls past the bottom is gone");
    }

    private static int pack(ServerLevel level, Vec3 at) {
        PackageEntity box = PackageEntity.fromItemStack(level, at, PackageItem.containing(List.of(new ItemStack(Items.DIAMOND))));
        level.addFreshEntity(box);
        return box.getId();
    }

    private void falls(ClientGameTestContext context, TestServerContext server, BlockPos ruins) {
        // Arrange
        BlockPos air = at(ruins, -100).offset(-30, 0, 20);
        server.runOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            player.setGameMode(GameType.CREATIVE);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.teleportTo(s.getLevel(Level.END), air.getX(), -90, air.getZ(), Set.of(), 0, 0, true);
        });

        // Act
        int diamond = server.computeOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            EntityTypes.PIG.spawn(end, air, EntitySpawnReason.COMMAND);
            ItemEntity dropped = new ItemEntity(end, air.getX(), air.getY(), air.getZ(), new ItemStack(Items.DIAMOND));
            end.addFreshEntity(dropped);
            return dropped.getId();
        });
        context.waitTicks(40);
        boolean falling = server.computeOnServer(s -> s.getLevel(Level.END).getEntity(diamond) instanceof ItemEntity falls && falls.isAlive() && falls.getY() < air.getY());
        context.waitTicks(20);

        // Assert
        check(server.computeOnServer(s -> count(s.getLevel(Level.END), EntityTypes.PIG)) == 0, "the void kills a pig");
        check(falling, "a dropped item falls on through the void");
        check(server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getHealth()) == 20, "the void spares a creative player");
    }

    /** On a contraption a dome keeps the bubble it left with, and takes it along. */
    private void carried(ClientGameTestContext context, TestServerContext server, BlockPos ruins) {
        // Arrange
        BlockPos pulley = at(ruins, -80).offset(-20, 0, 20), dome = pulley.below();
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            for (BlockPos pos : BlockPos.betweenClosed(pulley.offset(-10, -24, -10), pulley.offset(10, 6, 10)))
                end.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            end.setBlockAndUpdate(dome, PressureMachines.VOID_DOME.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
            motor(end, dome.east(), Direction.WEST, 32);
            end.setBlockAndUpdate(pulley, AllBlocks.ROPE_PULLEY.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
            ((CableItem.Holder) end.getBlockEntity(pulley)).create_elsewhere$cable(new ItemStack(DepthsItems.UMBRITE_CABLE));
        });
        context.waitTicks(60);

        // Act
        server.runOnServer(s -> motor(s.getLevel(Level.END), pulley.east(), Direction.WEST, -64));
        context.waitTicks(60);
        Domes.Dome bubble = server.computeOnServer(s -> bubble(s.getLevel(Level.END), dome));
        double seen = context.computeOnClient(mc -> bubble(mc.level, dome).radius());
        boolean gone = server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(dome).isAir());

        // Assert
        check(gone && bubble.middle().y < dome.getY() - 3, "a Rope Pulley takes a dome down, from y " + dome.getY() + " to " + bubble.middle().y);
        check(bubble.radius() == 4 && seen == 4, "it keeps its bubble of 4 blocks without a shaft: " + bubble.radius() + ", the player sees " + seen);
        server.runOnServer(s -> motor(s.getLevel(Level.END), pulley.east(), Direction.WEST, -1));
        stand(context, server, dome.offset(-8, -4, -8), -45, 20, "5_carried_dome");
    }

    /** The bubble round a dome that was there, also after it swung a little on its rope. */
    private static Domes.Dome bubble(Level level, BlockPos dome) {
        Vec3 at = Vec3.atCenterOf(dome);
        return Domes.in(level).stream().filter(bubble -> bubble.middle().subtract(at).horizontalDistance() < 5).findFirst()
            .orElse(new Domes.Dome(at, at, 0, 0));
    }

    private static void motor(ServerLevel level, BlockPos at, Direction facing, int rpm) {
        level.setBlockAndUpdate(at, AllBlocks.CREATIVE_MOTOR.defaultBlockState().setValue(BlockStateProperties.FACING, facing));
        ((CreativeMotorBlockEntity) level.getBlockEntity(at)).generatedSpeed.setValue(rpm);
    }

    /** A block of the void that hangs higher than the mist round the islands hides, or has too little End stone over it, or "". */
    private static String seenFromAbove(ServerLevel end, BlockPos middle) {
        Set<Block> hanging = Set.of(DepthsBlocks.DRIFTSTONE, DepthsBlocks.UNDERMOSS, DepthsBlocks.DRIFTSILVER_ORE, DepthsBlocks.PLUMBVINE, DepthsBlocks.PLUMBWOOD_LEAVES);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int columns = 0;
        for (int x = middle.getX() - 60; x <= middle.getX() + 60; x += 2)
            for (int z = middle.getZ() - 60; z <= middle.getZ() + 60; z += 2)
                for (int y = 90; y > -20; y--) {
                    BlockState state = end.getBlockState(at.set(x, y, z));
                    if (!hanging.contains(state.getBlock()))
                        continue;
                    if (y > Underside.HIDDEN + 4)
                        return state + " at " + at;
                    columns++;
                    break;
                }
        return columns > 100 ? "" : "only " + columns + " columns have anything below";
    }

    private static int count(ServerLevel end, EntityType<?> type) {
        return end.getEntities(type, Entity::isAlive).size();
    }

    private void stand(ClientGameTestContext context, TestServerContext server, BlockPos at, float yaw, float pitch, String name) {
        server.runOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            player.teleportTo(s.getLevel(Level.END), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), yaw, pitch, true);
        });
        context.waitTicks(12);
        context.waitFor(mc -> mc.level != null && mc.levelRenderer.hasRenderedAllSections(), 2400);
        context.waitTicks(40);
        context.takeScreenshot(TestScreenshotOptions.of("depths_" + name).withSize(1600, 900).disableCounterPrefix());
    }

    private static BlockPos at(BlockPos place, int y) {
        return new BlockPos(place.getX(), y, place.getZ());
    }

    /** The ruins that have the most End stone over them. */
    private static BlockPos underIsland(ServerLevel end) {
        BlockPos best = BlockPos.ZERO;
        int most = -1;
        for (int i = 0; i < 100; i++) {
            BlockPos ruins = Ruins.nearest(end.getSeed(), 1500 + i % 10 * 384, (i / 10 - 5) * 384);
            int full = 0;
            for (int j = 0; j < 49; j++)
                if (end.getChunkSource().getGenerator().getBaseHeight(ruins.getX() + (j % 7 - 3) * 20, ruins.getZ() + (j / 7 - 3) * 20,
                    Heightmap.Types.WORLD_SURFACE_WG, end, end.getChunkSource().randomState()) > 40)
                    full++;
            if (full > most) {
                most = full;
                best = ruins;
            }
        }
        return best;
    }

    /** The lowest Driftstone of the island in some columns round a place. */
    private static int underside(ServerLevel end, BlockPos middle) {
        int low = 100;
        for (int i = 0; i < 25; i++)
            for (int y = -60; y < low; y++)
                if (end.getBlockState(new BlockPos(middle.getX() + (i % 5 - 2) * 6, y, middle.getZ() + (i / 5 - 2) * 6)).is(DepthsBlocks.DRIFTSTONE))
                    low = y;
        return low;
    }

    private static BlockPos nearest(ServerLevel end, BlockPos from, Block block) {
        return BlockPos.betweenClosedStream(from.offset(-140, -40, -140), from.offset(140, 40, 140)).filter(pos -> end.getBlockState(pos).is(block))
            .map(BlockPos::immutable).min(Comparator.comparingDouble(from::distSqr)).orElse(from);
    }

    /** Above the void, beside the island. */
    private static BlockPos edge(ServerLevel end, BlockPos middle) {
        BlockPos.MutableBlockPos at = at(middle, 60).mutable();
        while (end.getHeight(Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ()) > 0 && at.getX() > middle.getX() - 240)
            at.move(-2, 0, -2);
        return at.offset(-6, 24, -6);
    }

    private void check(boolean ok, String what) {
        if (!ok)
            failures.add(what);
        LOGGER.info("{} {}", ok ? "ok:" : "FAILED:", what);
    }
}
