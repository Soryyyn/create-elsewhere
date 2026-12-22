package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.elsewhere.client.depths.life.Shoal;
import io.github.soryyyn.elsewhere.client.depths.life.SmallLife;
import io.github.soryyyn.elsewhere.depths.Depth;
import io.github.soryyyn.elsewhere.depths.life.DepthsLife;
import io.github.soryyyn.elsewhere.depths.life.Driftbell;
import io.github.soryyyn.elsewhere.depths.life.FalseLight;
import io.github.soryyyn.elsewhere.depths.life.Knell;
import io.github.soryyyn.elsewhere.depths.world.Ruins;
import io.github.soryyyn.elsewhere.depths.world.Underside;
import io.github.soryyyn.elsewhere.lost.Domes;
import io.github.soryyyn.elsewhere.lost.HeartBlockEntity;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import io.github.soryyyn.elsewhere.registry.LostMachines;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
        BlockPos dome = machine(server, at(ruins, -15), LostMachines.VOID_DOME);
        stand(context, server, dome.offset(-9, 5, -9), -45, 18, "1_dead_dome");
        server.runOnServer(s -> {
            HeartBlockEntity heart = (HeartBlockEntity) s.getLevel(Level.END).getBlockEntity(dome.below());
            heart.stomach().setItem(0, new ItemStack(Items.BREAD, 4));
        });
        context.waitTicks(40);
        check(server.computeOnServer(s -> Domes.in(s.getLevel(Level.END)).stream().anyMatch(bubble -> bubble.radius() >= 3)), "its bubble opens once the Heart is fed");
        stand(context, server, dome.offset(-9, 5, -9), -45, 18, "1_fed_dome");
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
        stand(context, server, machine(server, digging, LostMachines.RESONATOR).offset(-6, 3, -6), -45, 20, "3_digging_resonator");
        stand(context, server, machine(server, rig, LostMachines.GRAVITY_INVERTER).offset(-7, 3, -7), -45, 14, "3_rig_inverters");
        machine(server, ruins.above(30), LostMachines.SINGULARITY);
        BlockPos mirror = server.computeOnServer(s -> nearest(s.getLevel(Level.END), ruins.above(30), DepthsBlocks.DRIFTSILVER_BLOCK));
        stand(context, server, mirror.offset(-15, 3, -15), -45, 6, "4_dead_singularity");
        stand(context, server, mirror.offset(17, -8, 15), 131, -14, "4_dead_singularity_b");
        loot(server, "a hut", hut, Blocks.BARREL);
        loot(server, "a Lost Rig", rig, Blocks.BARREL);
        loot(server, "a digging", digging, Blocks.BARREL);
        loot(server, "the ruins", ruins, Blocks.CHEST);
        behindTheMist(context, server, ruins);
        life(context, server, ruins, rig);
        bells(context, server, ruins);
        shoal(context, server, ruins);
        hunt(context, server, rig);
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

    private void bells(ClientGameTestContext context, TestServerContext server, BlockPos ruins) {
        // Arrange
        server.runCommand("gamerule spawn_mobs false");
        for (String type : List.of("driftbell", "knell", "driftray"))
            server.runCommand("kill @e[type=create_elsewhere:" + type + "]");
        BlockPos lone = at(ruins, -60).offset(-30, 0, 20), large = lone.offset(40, 10, 40);
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.getLevel(Level.END), lone.getX(), lone.getY(), lone.getZ() - 12, Set.of(), 0, 0, true));
        context.waitTicks(20);

        // Act
        Driftbell bell = server.computeOnServer(s -> DepthsLife.DRIFTBELL.spawn(s.getLevel(Level.END), lone, EntitySpawnReason.COMMAND));
        Mob stung = server.computeOnServer(s -> still(s.getLevel(Level.END), lone));
        context.waitTicks(5);

        // Assert
        check(server.computeOnServer(s -> stung.hasEffect(MobEffects.SLOWNESS)), "a driftbell stings what touches it");
        context.waitTicks(200);
        check(server.computeOnServer(s -> bell.isAlive() && Math.abs(bell.getY() - lone.getY()) < 14), "and stays up in the air, at " + server.computeOnServer(s -> bell.getY()));

        // Act
        Knell knell = server.computeOnServer(s -> DepthsLife.KNELL.spawn(s.getLevel(Level.END), large, EntitySpawnReason.COMMAND));
        long swarm = server.computeOnServer(s -> count(s.getLevel(Level.END), DepthsLife.DRIFTBELL));
        Mob under = server.computeOnServer(s -> still(s.getLevel(Level.END), knell.blockPosition().below(6)));
        context.waitTicks(10);

        // Assert
        check(swarm > 3, "a knell comes with a swarm of " + swarm);
        check(server.computeOnServer(s -> under.hasEffect(MobEffects.SLOWNESS)), "and stings with the arms far under it");
        stand(context, server, large.offset(-14, -4, -14), -45, -6, "5_knell");
        server.runCommand("gamerule spawn_mobs true");
    }

    private void shoal(ClientGameTestContext context, TestServerContext server, BlockPos ruins) {
        // Arrange
        BlockPos place = at(ruins, -60).offset(-30, 0, 20);
        put(server, place, 0);
        context.waitTicks(20);
        Shoal shoal = context.computeOnClient(mc -> new Shoal(mc.gameRenderer.mainCamera().position().add(0, 0, 16), new Vec3(1, 0, 0)));
        context.runOnClient(mc -> SmallLife.gather(shoal, 12, mc.level.getRandom()));
        context.waitTicks(10);

        // Act
        Vec3 calm = shoal.middle();
        put(server, BlockPos.containing(calm).offset(0, -1, -5), 0);
        context.waitTicks(30);

        // Assert
        double flight = shoal.middle().distanceTo(calm);
        check(flight > 2 * 30 * Shoal.SPEED, "a shoal bolts from who comes near, much farther than it would swim: " + flight + " blocks");
    }

    private static void put(TestServerContext server, BlockPos at, float yaw) {
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.getLevel(Level.END), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), yaw, 0, true));
    }

    private static Mob still(ServerLevel end, BlockPos at) {
        Mob mob = EntityTypes.PIG.spawn(end, at, EntitySpawnReason.COMMAND);
        mob.setNoAi(true);
        mob.setNoGravity(true);
        return mob;
    }

    private void life(ClientGameTestContext context, TestServerContext server, BlockPos ruins, BlockPos rig) {
        // Arrange
        BlockPos shallows = at(ruins, -52).offset(-30, 0, 20), light = rig.offset(-14, 2, 12);
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            for (int i = 0; i < 5; i++)
                DepthsLife.DRIFTRAY.spawn(end, shallows.offset(i * 5 - 8, i % 3 * 3 - 2, 14 + i % 2 * 7), EntitySpawnReason.COMMAND);
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            player.setGameMode(GameType.CREATIVE);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
        });

        // Act & Assert
        stand(context, server, shallows, 0, 2, "5_driftrays");
        check(server.computeOnServer(s -> count(s.getLevel(Level.END), DepthsLife.DRIFTRAY)) == 5, "the driftrays stay in the air");
        stand(context, server, light.offset(-13, 1, 14), -137, 4, "5_no_false_light");
        server.runOnServer(s -> DepthsLife.FALSE_LIGHT.spawn(s.getLevel(Level.END), light, EntitySpawnReason.COMMAND));
        stand(context, server, light.offset(-13, 1, 14), -137, 4, "5_false_light");
        check(server.computeOnServer(s -> jaw(s.getLevel(Level.END))) < 0.05, "a false light far away keeps its mouth shut");
        stand(context, server, light.offset(-4, -1, 4), -135, 0, "5_false_light_near");
        check(server.computeOnServer(s -> jaw(s.getLevel(Level.END))) > 0.9, "a false light opens its mouth when someone is near");
        server.runCommand("kill @e[type=create_elsewhere:driftray]");
        check(server.computeOnServer(s -> count(s.getLevel(Level.END), DepthsLife.DRIFTRAY)) == 0, "no driftrays are left");
        server.runCommand("gamerule spawn_mobs true");
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst()
            .teleportTo(s.getLevel(Level.END), ruins.getX() - 30, -90, ruins.getZ() + 20, Set.of(), 0, 0, true));
        server.runCommand("execute in minecraft:the_end run summon minecraft:pig " + (ruins.getX() - 30) + " -100 " + (ruins.getZ() + 20));
        context.waitTicks(60);
        check(server.computeOnServer(s -> count(s.getLevel(Level.END), EntityTypes.PIG)) == 0, "the void kills a pig");
        int diamond = server.computeOnServer(s -> {
            ItemEntity dropped = new ItemEntity(s.getLevel(Level.END), ruins.getX() - 30, -100, ruins.getZ() + 20, new ItemStack(Items.DIAMOND));
            s.getLevel(Level.END).addFreshEntity(dropped);
            return dropped.getId();
        });
        context.waitTicks(40);
        check(server.computeOnServer(s -> s.getLevel(Level.END).getEntity(diamond) instanceof ItemEntity falls && falls.isAlive() && falls.getY() < -100),
            "a dropped item falls on through the void");
        check(server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getHealth()) == 20, "the void spares a creative player");
        int waited = 0;
        while (waited < 600 && server.computeOnServer(s -> alive(s.getLevel(Level.END))) == 0) {
            context.waitTicks(20);
            waited += 20;
        }
        check(server.computeOnServer(s -> alive(s.getLevel(Level.END))) > 0, "driftrays and driftbells come on their own, after " + waited + " ticks");
    }

    private static long alive(ServerLevel end) {
        return count(end, DepthsLife.DRIFTRAY) + count(end, DepthsLife.DRIFTBELL);
    }

    private void hunt(ClientGameTestContext context, TestServerContext server, BlockPos rig) {
        // Arrange
        BlockPos dome = rig.offset(-30, 2, -30);
        server.runCommand("kill @e[type=create_elsewhere:false_light]");
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            for (BlockPos pos : BlockPos.betweenClosed(dome.offset(-12, -8, -12), dome.offset(12, 8, 12)))
                end.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            end.setBlockAndUpdate(dome.below(), BuiltInRegistries.BLOCK.getValue(Identifier.parse("create:creative_motor")).defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.UP));
            ((CreativeMotorBlockEntity) end.getBlockEntity(dome.below())).generatedSpeed.setValue(32);
            end.setBlockAndUpdate(dome, LostMachines.VOID_DOME.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        });
        stand(context, server, dome.offset(0, 1, 2), 0, 0, "6_bubble");
        FalseLight light = server.computeOnServer(s -> DepthsLife.FALSE_LIGHT.spawn(s.getLevel(Level.END), dome.offset(0, 1, 24), EntitySpawnReason.COMMAND));
        check(server.computeOnServer(s -> light.isLit()), "its lamp burns while it lures");
        double full = server.computeOnServer(s -> bubble(s.getLevel(Level.END), dome));

        // Act
        server.runOnServer(s -> light.become(FalseLight.Mood.COMES));
        context.waitTicks(30);
        boolean dark = server.computeOnServer(s -> !light.isLit());
        context.takeScreenshot(TestScreenshotOptions.of("depths_6_lamp_out").withSize(1600, 900).disableCounterPrefix());
        double closest = Double.MAX_VALUE;
        boolean roared = false;
        for (int i = 0; i < 160 && server.computeOnServer(s -> light.mood()) != FalseLight.Mood.LEAVES; i++) {
            context.waitTicks(1);
            closest = Math.min(closest, server.computeOnServer(s -> Domes.gap(s.getLevel(Level.END), light.position())));
            if (!roared && server.computeOnServer(s -> light.mood()) == FalseLight.Mood.BITES) {
                roared = true;
                context.waitTicks(6);
                context.takeScreenshot(TestScreenshotOptions.of("depths_6_mouth").withSize(1600, 900).disableCounterPrefix());
            }
        }
        context.waitTicks(3);
        double smallest = server.computeOnServer(s -> bubble(s.getLevel(Level.END), dome));
        double smallestSeen = context.computeOnClient(mc -> bubble(mc.level, dome));
        context.takeScreenshot(TestScreenshotOptions.of("depths_6_bitten").withSize(1600, 900).disableCounterPrefix());
        context.waitTicks(60);

        // Assert
        check(dark, "its lamp goes out when it comes");
        check(roared, "its lamp burns again when it bites");
        check(full == 4 && smallest < 2.2, "a bite makes the bubble smaller, from " + full + " to " + smallest);
        check(Math.abs(smallest - smallestSeen) < 0.1, "the player sees the same bubble, " + smallestSeen);
        check(closest > 0, "it never gets into the bubble, only as close as " + closest);
        double healed = server.computeOnServer(s -> bubble(s.getLevel(Level.END), dome));
        check(healed > smallest + 0.5, "the bubble grows back, to " + healed);
        server.runOnServer(s -> light.become(FalseLight.Mood.COMES));
        server.runOnServer(s -> light.hurtServer(s.getLevel(Level.END), s.getLevel(Level.END).damageSources().generic(), 2));
        check(server.computeOnServer(s -> light.mood()) == FalseLight.Mood.LEAVES, "it leaves when it is hit");
    }

    private static double bubble(Level level, BlockPos dome) {
        return Domes.in(level).stream().filter(bubble -> bubble.middle().distanceTo(Vec3.atCenterOf(dome)) < 1).mapToDouble(Domes.Dome::radius).max().orElse(0);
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

    private static float jaw(ServerLevel end) {
        return end.getEntities(DepthsLife.FALSE_LIGHT, Entity::isAlive).getFirst().jaw(1);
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
