package io.github.soryyyn.elsewhere.gametest;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.weather.IceAround;
import io.github.soryyyn.elsewhere.client.weather.Meteors;
import io.github.soryyyn.elsewhere.client.particle.ChipParticle;
import io.github.soryyyn.elsewhere.weather.CometColour;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;
import io.github.soryyyn.elsewhere.weather.Comet;
import io.github.soryyyn.elsewhere.weather.EndWeather;
import io.github.soryyyn.elsewhere.weather.EndWeather.Kind;
import io.github.soryyyn.elsewhere.weather.FrozenMobs;
import io.github.soryyyn.elsewhere.weather.Weathers;
import io.github.soryyyn.elsewhere.gametest.mixin.ClientLevelAccessor;
import io.github.soryyyn.elsewhere.gametest.mixin.ParticleEngineAccessor;
import io.github.soryyyn.elsewhere.registry.ElsewhereEntityTypes;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EndFlashState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.EndSpikeFeature;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.slf4j.Logger;

/** Each weather of the End does what it should. */
public class EndWeatherClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** A floor of its own, high over the void. */
    private static final BlockPos FLOOR = new BlockPos(500, 90, 0);

    private static final ResourceKey<LootTable> LEAVES = ResourceKey.create(Registries.LOOT_TABLE, CreateElsewhere.asResource("gameplay/comet"));

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false", "gamemode creative @a"))
                server.runCommand(command);
            server.runOnServer(s -> {
                ServerLevel end = s.getLevel(Level.END);
                for (BlockPos pos : BlockPos.betweenClosed(FLOOR.offset(-24, 0, -24), FLOOR.offset(24, 0, 24)))
                    end.setBlockAndUpdate(pos, Blocks.END_STONE.defaultBlockState());
            });
            pillars(server);
            stand(context, server);
            ownAir(context);
            flashes(context, server);
            wind(context, server);
            frost(context, server);
            endermen(context, server);
            aimedComet(context, server);
            comets(context, server);
            seasons(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("End weather test failed: " + failures);
    }

    private void pillars(TestServerContext server) {
        // Act
        List<String> missing = server.computeOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            List<String> without = new ArrayList<>();
            for (EndSpikeFeature.EndSpike spike : EndSpikeFeature.getSpikesForLevel(end)) {
                BlockPos top = new BlockPos(spike.getCenterX(), spike.getHeight() - 2, spike.getCenterZ());
                end.getChunk(top);
                if (!end.getBlockState(top).is(Blocks.OBSIDIAN))
                    without.add(top.toShortString());
            }
            return without;
        });

        // Assert
        check(missing.isEmpty(), "every pillar of the End stands, missing at " + missing);
    }

    private void ownAir(ClientGameTestContext context) {
        // Arrange
        Vec3 inTheVoid = Vec3.atCenterOf(FLOOR.below(60));
        Vector3fc fog = context.computeOnClient(mc -> mc.level.environmentAttributes().getValue(EnvironmentAttributes.FOG_COLOR, inTheVoid));
        Vector3f daylight = new Vector3f(0.75f, 0.85f, 1);

        // Act
        Vector3fc after = context.computeOnClient(mc -> {
            ClientLevelAccessor level = (ClientLevelAccessor) mc.level;
            EnvironmentAttributeSystem own = level.create_elsewhere$attributes();
            level.create_elsewhere$swapAttributes(
                EnvironmentAttributeSystem.builder().addPositionalLayer(EnvironmentAttributes.FOG_COLOR, (color, pos, biomes) -> daylight).build());
            Vector3fc seen = mc.level.environmentAttributes().getValue(EnvironmentAttributes.FOG_COLOR, inTheVoid);
            level.create_elsewhere$swapAttributes(own);
            return seen;
        });

        // Assert
        check(!fog.equals(daylight) && after.equals(fog), "the End keeps its own fog when a mod swaps the settings of every level: " + fog + ", " + after);
    }

    private void flashes(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runCommand("elsewhere weather clear 900");
        context.waitFor(mc -> EndWeather.strength(mc.level, 0) == 0, 800);
        float clear = context.computeOnClient(mc -> flash());
        begin(context, server, Kind.COMET_SHOWER);

        // Act
        float shower = context.computeOnClient(mc -> flash());

        // Assert
        check(clear > 0.9f, "the clear End flashes: " + clear);
        check(shower == 0, "it doesn't while comets fall: " + shower);
    }

    /** The brightest the End gets in the time in which it always flashes once. */
    private static float flash() {
        EndFlashState state = new EndFlashState();
        float most = 0;
        for (int tick = 600; tick < 1200; tick++) {
            state.tick(tick);
            most = Math.max(most, state.getIntensity(1));
        }
        return most;
    }

    private void wind(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        begin(context, server, Kind.PRESSURE_WIND);

        // Act
        Vec3 moved = gust(context, server, "weather_wind"), wind = server.computeOnServer(s -> EndWeather.windward(s.getLevel(Level.END)));

        // Assert
        LOGGER.info("WEATHER a gust of {} pushed the player by {}", wind, moved);
        check(moved.horizontalDistance() > 3 && moved.normalize().dot(wind.normalize()) > 0.8, "a gust throws a player: " + moved.horizontalDistance());

        // Act
        context.getInput().holdKey(options -> options.keyShift);
        double crouched = gust(context, server, null).horizontalDistance();
        context.getInput().releaseKey(options -> options.keyShift);

        // Assert
        check(crouched < 0.05, "who crouches stays: " + crouched);

        // Act
        server.runOnServer(s -> walls(s.getLevel(Level.END), Blocks.GLASS));
        double sheltered = gust(context, server, null).horizontalDistance();

        // Assert
        check(sheltered < 0.05, "walls keep the wind off: " + sheltered);
        server.runOnServer(s -> walls(s.getLevel(Level.END), Blocks.AIR));

        // Arrange
        BlockPos meadow = FLOOR.offset(-6, 1, -6);
        Vec3 there = Vec3.atBottomCenterOf(meadow), upwind = there.subtract(wind.scale(12));
        context.waitFor(mc -> EndWeather.gust(mc.level, there, 0) == 0 && EndWeather.howl(mc.level, there, 0) < 0.3f, 1200);
        context.waitFor(mc -> EndWeather.howl(mc.level, there, 0) > 0.3f, 1200);
        int cow = server.computeOnServer(s -> {
            Mob walker = EntityTypes.COW.spawn(s.getLevel(Level.END), meadow, EntitySpawnReason.COMMAND);
            // now and then it would rather stroll somewhere else
            walker.removeAllGoals(goal -> true);
            return walker.getId();
        });
        context.waitTicks(5);
        boolean walks = server.computeOnServer(s -> ((Mob) s.getLevel(Level.END).getEntity(cow)).getNavigation().moveTo(upwind.x, upwind.y, upwind.z, 1));
        context.waitFor(mc -> mc.level.getEntity(cow) != null && EndWeather.gust(mc.level, mc.level.getEntity(cow).position(), 0) > 0, 100);
        Vec3 walked = server.computeOnServer(s -> s.getLevel(Level.END).getEntity(cow).position());

        // Act
        context.waitFor(mc -> EndWeather.gust(mc.level, mc.level.getEntity(cow).position(), 0) == 0, 1200);

        // Assert
        double blown = server.computeOnServer(s -> s.getLevel(Level.END).getEntity(cow).position()).subtract(walked).dot(wind);
        check(walks && walked.subtract(there).dot(wind) < 0 && blown > 1, "a gust throws mobs too, even one that walks into it: " + blown);
        server.runOnServer(s -> s.getLevel(Level.END).getEntity(cow).discard());

        // Arrange
        server.runOnServer(s -> {
            player(s).teleportTo(s.getLevel(Level.END), FLOOR.getX() + 60.5, FLOOR.getY() - 60, FLOOR.getZ() + 0.5, Set.of(), 0, 0, true);
            player(s).getAbilities().flying = true;
            player(s).onUpdateAbilities();
        });

        // Act
        // longer than any chip lives, so those from before the jump are gone
        context.waitTicks(60);

        // Assert
        int chips = context.computeOnClient(mc -> ChipParticle.alive());
        check(chips > 10, "chips fly past with the wind out over the void: " + chips);
        stand(context, server);
    }

    private static float blows(Minecraft minecraft) {
        return EndWeather.gust(minecraft.level, minecraft.player.position(), 0);
    }

    /** How far the next gust takes the player. */
    private static Vec3 gust(ClientGameTestContext context, TestServerContext server, String picture) {
        context.waitFor(mc -> blows(mc) == 0 && EndWeather.howl(mc.level, mc.player.position(), 0) > 0.5f, 1200);
        stand(context, server);
        context.waitFor(mc -> blows(mc) > 0, 1200);
        Vec3 before = context.computeOnClient(mc -> mc.player.position());
        context.waitTicks(20);
        if (picture != null)
            picture(context, picture);
        context.waitFor(mc -> blows(mc) == 0, 1200);
        return context.computeOnClient(mc -> mc.player.position()).subtract(before);
    }

    private void frost(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runCommand("elsewhere weather black_frost 900");

        // Act
        context.waitFor(mc -> EndWeather.strength(mc.level, Kind.BLACK_FROST, 0) > 0.4f, 800);

        // Assert
        check(context.computeOnClient(mc -> Weathers.friction(mc.level, 0.6f) == 0.6f),
            "while the frost comes in, before the mobs freeze, the ground is not slippery");

        // Arrange
        full(context, Kind.BLACK_FROST);
        stand(context, server);
        server.runCommand("gamerule natural_health_regeneration false");
        server.runCommand("gamemode survival @a");

        // Act
        context.waitTicks(330);

        // Assert
        float ice = context.computeOnClient(mc -> Weathers.friction(mc.level, 0.6f));
        check(ice == Blocks.ICE.getFriction(), "once the mobs are frozen, so is the ground: " + ice);
        float health = server.computeOnServer(s -> player(s).getHealth());
        int frozen = server.computeOnServer(s -> player(s).getTicksFrozen());
        check(frozen >= 140 && health < 20, "the frost freezes a player: " + frozen + ", " + health);

        // Arrange
        server.runOnServer(s -> player(s).setHealth(7));

        // Act
        context.waitTicks(200);

        // Assert
        float left = server.computeOnServer(s -> player(s).getHealth());
        check(left > 4.9f && left <= 6, "it stops at three hearts: " + left);

        // Act
        server.runOnServer(s -> s.getLevel(Level.END).setBlockAndUpdate(FLOOR.offset(2, 1, 0), Blocks.CAMPFIRE.defaultBlockState()));
        context.waitTicks(120);

        // Assert
        check(server.computeOnServer(s -> player(s).getTicksFrozen()) == 0, "a campfire thaws them");

        // Act
        double slid = slide(context, server);

        // Assert
        check(slid > 4, "in the frost an item slides over end stone as over ice: " + slid);
        server.runCommand("gamemode creative @a");
        server.runOnServer(s -> s.getLevel(Level.END).setBlockAndUpdate(FLOOR.offset(2, 1, 0), Blocks.AIR.defaultBlockState()));
    }

    private void endermen(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        stand(context, server);
        server.runOnServer(s -> {
            for (int aside : new int[] {-3, 0, 3})
                enderman(s.getLevel(Level.END), aside);
        });
        context.waitTicks(20);
        List<Vec3> before = server.computeOnServer(s -> endermen(s).stream().map(Entity::position).toList());

        // Act
        context.waitTicks(200);

        // Assert
        check(server.computeOnServer(s -> endermen(s).stream().map(Entity::position).toList()).equals(before), "endermen stand still in the frost");
        check(context.computeOnClient(mc -> {
            int count = 0;
            for (Entity entity : mc.level.entitiesForRendering())
                if (FrozenMobs.isFrozen(entity))
                    count++;
            return count;
        }) == 3, "the client knows that they are frozen");
        picture(context, "weather_frost");

        // Act
        Map<Integer, Integer> ages = ages(context);
        context.waitTicks(20);

        // Assert
        check(ages.size() == 3 && ages(context).equals(ages), "in the ice they grow no older, so no model moves: " + ages + ", " + ages(context));

        // Act
        int sparks = context.computeOnClient(mc -> sparks(mc, frozenMob(mc)));

        // Assert
        check(sparks == 0, "a frozen enderman makes no particles: " + sparks);

        // Act
        EntityRenderState state = context.computeOnClient(mc -> new OfAnotherMod(mc).createRenderState(frozenMob(mc), 0.5f));
        int drawn = context.computeOnClient(mc -> drawn(mc, state));

        // Assert
        check(IceAround.grown(state) == 1 && drawn == 1, "a mob that a mod draws with a renderer of its own stands in ice: " + IceAround.grown(state) + ", " + drawn);

        // Act
        server.runOnServer(s -> endermen(s).getFirst().hurtServer(s.getLevel(Level.END), s.getLevel(Level.END).damageSources().playerAttack(player(s)), 1));
        context.waitTicks(40);

        // Assert
        check(server.computeOnServer(s -> endermen(s).stream().filter(FrozenMobs::isFrozen).count()) == 2, "only the one that was hit wakes");

        // Act
        context.waitTicks(120);

        // Assert
        check(server.computeOnServer(s -> endermen(s).stream().allMatch(FrozenMobs::isFrozen)), "4 seconds after the hit it freezes again");

        // Act
        server.runCommand("elsewhere weather clear");
        context.waitTicks(20);

        // Assert
        check(server.computeOnServer(s -> endermen(s).stream().noneMatch(FrozenMobs::isFrozen)), "they all wake when it is over");
        Map<Integer, Integer> awake = ages(context);
        check(ages.keySet().stream().allMatch(id -> awake.get(id) > ages.get(id)), "and they grow older again: " + ages + ", " + awake);
        int again = context.computeOnClient(mc -> {
            for (Entity entity : mc.level.entitiesForRendering())
                if (entity instanceof Enderman)
                    return sparks(mc, entity);
            return 0;
        });
        check(again > 0, "awake they make particles again: " + again);

        // Act
        server.runCommand("elsewhere weather black_frost 900");
        Map<Integer, Boolean> growing = new HashMap<>();
        boolean clientSees = false;
        for (int waited = 0; waited < 700 && !server.computeOnServer(s -> endermen(s).stream().allMatch(FrozenMobs::isFrozen)); waited += 5) {
            context.waitTicks(5);
            server.computeOnServer(s -> endermen(s).stream().filter(e -> FrozenMobs.ice(e, 0) > 0 && FrozenMobs.ice(e, 0) < 1).map(Entity::getId).toList())
                .forEach(id -> growing.put(id, true));
            clientSees |= context.computeOnClient(mc -> {
                for (Entity entity : mc.level.entitiesForRendering())
                    if (FrozenMobs.ice(entity, 0) > 0 && FrozenMobs.ice(entity, 0) < 1)
                        return true;
                return false;
            });
        }

        // Assert
        check(growing.size() == 3, "the ice grows over each enderman, it doesn't come at once: " + growing.size());
        check(clientSees, "the client sees the ice grow");
        check(server.computeOnServer(s -> endermen(s).stream().allMatch(FrozenMobs::isFrozen)), "then they all stand frozen");
        server.runOnServer(s -> endermen(s).forEach(Entity::discard));

        // Arrange
        List<Integer> others = server.computeOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            return List.of(EntityTypes.COW.spawn(end, FLOOR.offset(-4, 1, 6), EntitySpawnReason.COMMAND).getId(),
                EntityTypes.ALLAY.spawn(end, FLOOR.offset(4, 6, 8), EntitySpawnReason.COMMAND).getId());
        });
        for (int waited = 0; waited < 240 && !server.computeOnServer(s -> others.stream().allMatch(id -> FrozenMobs.isFrozen(s.getLevel(Level.END).getEntity(id)))); waited += 5)
            context.waitTicks(5);
        List<Vec3> placed = server.computeOnServer(s -> others.stream().map(id -> s.getLevel(Level.END).getEntity(id).position()).toList());

        // Act
        context.waitTicks(60);

        // Assert
        check(server.computeOnServer(s -> others.stream().allMatch(id -> FrozenMobs.isFrozen(s.getLevel(Level.END).getEntity(id)))), "every mob freezes, a cow and an allay too");
        List<Vec3> after = server.computeOnServer(s -> others.stream().map(id -> s.getLevel(Level.END).getEntity(id).position()).toList());
        double moved = Math.max(after.get(0).distanceTo(placed.get(0)), after.get(1).distanceTo(placed.get(1)));
        check(moved < 0.001, "they don't move, not even in the air: " + moved);
        check(server.computeOnServer(s -> FrozenMobs.ice(EntityTypes.ENDER_DRAGON.create(s.getLevel(Level.END), EntitySpawnReason.COMMAND), 0)) == 0, "a boss never freezes");
        server.runOnServer(s -> others.forEach(id -> s.getLevel(Level.END).getEntity(id).discard()));
    }

    /** How far an item slides over the end stone when it is thrown along the ground. */
    private static double slide(ClientGameTestContext context, TestServerContext server) {
        int id = server.computeOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            ItemEntity item = new ItemEntity(end, FLOOR.getX() - 12.5, FLOOR.getY() + 1, FLOOR.getZ() - 6.5, new ItemStack(Items.STONE), 0.3, 0, 0);
            item.setNeverPickUp();
            end.addFreshEntity(item);
            return item.getId();
        });
        context.waitTicks(80);
        return server.computeOnServer(s -> {
            Entity item = s.getLevel(Level.END).getEntity(id);
            double slid = item.getX() - (FLOOR.getX() - 12.5);
            item.discard();
            return slid;
        });
    }

    private void aimedComet(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runCommand("elsewhere weather clear");
        server.runCommand("gamemode survival @a");
        stand(context, server);
        server.runOnServer(s -> player(s).setHealth(20));

        // Act
        boolean warned = aim(context, server, "weather_comet_aimed");

        // Assert
        float health = server.computeOnServer(s -> player(s).getHealth());
        LOGGER.info("WEATHER a comet that was meant for the player left them {} health", health);
        check(warned, "it can be seen coming");
        check(health < 14 && health > 4, "it takes about half the hearts of who stays: " + health);
        check(server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(FLOOR).is(Blocks.END_STONE)), "it takes no blocks");
        check(server.computeOnServer(s -> BlockPos.betweenClosedStream(FLOOR.offset(-3, 1, -3), FLOOR.offset(3, 3, 3)).allMatch(pos -> s.getLevel(Level.END).isEmptyBlock(pos))),
            "nothing of it stays");

        // Arrange
        server.runOnServer(s -> {
            player(s).setHealth(20);
            roof(s.getLevel(Level.END), Blocks.OAK_PLANKS);
        });
        stand(context, server);

        // Act
        aim(context, server, "weather_comet_roof");

        // Assert
        check(server.computeOnServer(s -> player(s).getHealth()) == 20, "under a roof one is safe");
        check(server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(FLOOR.above(4)).is(Blocks.OAK_PLANKS)), "the roof holds");
        server.runOnServer(s -> roof(s.getLevel(Level.END), Blocks.AIR));
        server.runCommand("gamemode creative @a");
    }

    /** Lets one fall at the player, and whether the client saw it coming for at least two seconds. */
    private static boolean aim(ClientGameTestContext context, TestServerContext server, String picture) {
        server.runOnServer(s -> Weathers.aim(s.getLevel(Level.END), player(s)));
        int seen = 0;
        for (int waited = 0; waited < 400; waited++) {
            context.waitTick();
            double left = context.computeOnClient(mc -> {
                for (Entity entity : mc.level.entitiesForRendering())
                    if (entity instanceof Comet comet && comet.isAimed())
                        return comet.ticksLeft();
                return -1.0;
            });
            if (left >= 0 && left <= Comet.WARNS)
                seen++;
            if (left >= 0 && left < 12 && picture != null) {
                picture(context, picture);
                picture = null;
            }
            if (left < 0 && seen > 0)
                break;
        }
        context.waitTicks(3);
        return seen >= 40;
    }

    private void comets(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        begin(context, server, Kind.COMET_SHOWER);
        stand(context, server);
        context.runOnClient(mc -> mc.player.setXRot(-20));

        // Act
        int most = 0;
        boolean alike = true;
        for (int waited = 0; waited < 1200; waited += 10) {
            context.waitTicks(10);
            Map<Integer, Integer> real = server.computeOnServer(s -> colours(s.getLevel(Level.END).getEntities(ElsewhereEntityTypes.COMET, comet -> true)));
            if (real.size() > 0 && most == 0)
                picture(context, "weather_comets");
            most = Math.max(most, real.size());
            Map<Integer, Integer> shown = context.computeOnClient(mc -> colours(mc.level.getEntities(ElsewhereEntityTypes.COMET, mc.player.getBoundingBox().inflate(400), comet -> true)));
            alike &= shown.entrySet().stream().allMatch(comet -> real.getOrDefault(comet.getKey(), comet.getValue()).equals(comet.getValue()));
        }

        // Assert
        LOGGER.info("WEATHER comets: up to {} at once", most);
        check(most > 0, "comets fall");
        int meteors = context.computeOnClient(mc -> Meteors.count());
        check(meteors > 5, "small comets come down all round: " + meteors);
        int motes = context.computeOnClient(mc -> ChipParticle.alive());
        check(motes > 20, "ice dust drifts down: " + motes);
        check(alike, "the client sees their colours");
        // One of the shower's own could land beside the player first, and be taken for the one that is measured
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            Weathers.begin(end, Kind.CLEAR, 0);
            end.getEntities(ElsewhereEntityTypes.COMET, comet -> true).forEach(Entity::discard);
        });
        context.waitTicks(10);
        float small = shakes(context, server, Comet.SMALLEST), large = shakes(context, server, Comet.LARGEST);
        check(small > 0 && large > small * 2, "a larger one shakes more: " + small + ", " + large);
        Map<Item, Integer> left = server.computeOnServer(s -> leaves(s.getLevel(Level.END), player(s), 2000));
        check(left.keySet().equals(Set.of(Items.PACKED_ICE)) && left.get(Items.PACKED_ICE) > 50 && left.get(Items.PACKED_ICE) < 160,
            "a few of 2000 comets leave Packed Ice: " + left);
    }

    /** How hard one of this size hits next to the player, as the client feels it. */
    private static float shakes(ClientGameTestContext context, TestServerContext server, float size) {
        AtomicReference<Float> felt = new AtomicReference<>(0f);
        BiConsumer<Vec3, Float> shows = Comet.onImpact;
        Vec3 beside = Vec3.atBottomCenterOf(FLOOR.offset(9, 1, 0));
        Comet.onImpact = (at, hard) -> {
            if (at.distanceTo(beside) < 4)
                felt.set(hard);
            shows.accept(at, hard);
        };
        server.runOnServer(s -> Comet.fall(s.getLevel(Level.END), CometColour.BLUE, size, beside, 60, null));
        for (int waited = 0; waited < 200 && felt.get() == 0; waited++)
            context.waitTick();
        Comet.onImpact = shows;
        return felt.get();
    }

    private static Map<Integer, Integer> colours(List<? extends Comet> comets) {
        return comets.stream().collect(Collectors.toMap(Comet::getId, Comet::colour));
    }

    private static Map<Item, Integer> leaves(ServerLevel end, ServerPlayer player, int times) {
        LootParams found = new LootParams.Builder(end).withParameter(LootContextParams.ORIGIN, player.position()).withParameter(LootContextParams.THIS_ENTITY, player)
            .create(LootContextParamSets.GIFT);
        Map<Item, Integer> all = new HashMap<>();
        for (int i = 0; i < times; i++)
            end.getServer().reloadableRegistries().getLootTable(LEAVES).getRandomItems(found, stack -> all.merge(stack.getItem(), stack.getCount(), Integer::sum));
        return all;
    }

    private void seasons(ClientGameTestContext context, TestServerContext server) {
        // Act
        Set<Kind> withDragon = after(context, server, 40);

        // Assert
        check(withDragon.equals(EnumSet.of(Kind.CLEAR)), "only clear skies while the dragon lives: " + withDragon);

        // Arrange
        server.runOnServer(s -> player(s).teleportTo(s.getLevel(Level.END), 0.5, 120, 0.5, Set.of(), 0, 90, true));
        context.runOnClient(mc -> mc.player.getAbilities().flying = true);
        context.waitTicks(100);
        server.runOnServer(s -> s.getLevel(Level.END).getDragons().forEach(dragon -> dragon.kill(s.getLevel(Level.END))));
        context.waitTicks(300);

        // Act
        Set<Kind> without = after(context, server, 80);

        // Assert
        check(without.equals(EnumSet.complementOf(EnumSet.of(Kind.CLEAR))), "every weather comes once it is dead: " + without);
        picture(context, "weather_pillars");
    }

    /** What came after so many clear skies. */
    private static Set<Kind> after(ClientGameTestContext context, TestServerContext server, int skies) {
        Set<Kind> came = EnumSet.noneOf(Kind.class);
        server.runCommand("gamerule advance_weather true");
        for (int i = 0; i < skies; i++) {
            server.runOnServer(s -> Weathers.begin(s.getLevel(Level.END), Kind.CLEAR, 0));
            context.waitTicks(2);
            came.add(server.computeOnServer(s -> EndWeather.kind(s.getLevel(Level.END))));
        }
        server.runCommand("gamerule advance_weather false");
        return came;
    }

    /** Through the command, and over at once what it takes to come. */
    private void begin(ClientGameTestContext context, TestServerContext server, Kind kind) {
        server.runCommand("elsewhere weather " + kind.getSerializedName() + " 900");
        full(context, kind);
    }

    private void full(ClientGameTestContext context, Kind kind) {
        for (int waited = 0; waited < 800 && context.computeOnClient(mc -> EndWeather.strength(mc.level, kind, 0)) < 1; waited += 10)
            context.waitTicks(10);
        check(context.computeOnClient(mc -> EndWeather.strength(mc.level, kind, 0)) == 1, "the client knows of the weather " + kind);
    }

    private static void stand(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> player(s).teleportTo(s.getLevel(Level.END), FLOOR.getX() + 0.5, FLOOR.getY() + 1, FLOOR.getZ() + 0.5, Set.of(), 0, 0, true));
        context.runOnClient(mc -> mc.player.getAbilities().flying = false);
        context.waitTicks(8);
        context.waitFor(mc -> mc.levelRenderer.hasRenderedAllSections(), 2400);
    }

    /** The age of every enderman the client knows, by its id. */
    private static Map<Integer, Integer> ages(ClientGameTestContext context) {
        return context.computeOnClient(mc -> {
            Map<Integer, Integer> ages = new HashMap<>();
            for (Entity entity : mc.level.entitiesForRendering())
                if (entity instanceof Enderman)
                    ages.put(entity.getId(), entity.tickCount);
            return ages;
        });
    }

    private static Entity frozenMob(Minecraft minecraft) {
        for (Entity entity : minecraft.level.entitiesForRendering())
            if (FrozenMobs.isFrozen(entity))
                return entity;
        throw new AssertionError("no frozen mob");
    }

    private static int sparks(Minecraft minecraft, Entity of) {
        Queue<?> added = ((ParticleEngineAccessor) minecraft.particleEngine).create_elsewhere$added();
        int before = added.size();
        minecraft.level.tickNonPassenger(of);
        return added.size() - before;
    }

    /** How often a state is drawn on the way every mob takes, by a renderer that draws nothing itself. */
    private static int drawn(Minecraft minecraft, EntityRenderState state) {
        AtomicInteger drawn = new AtomicInteger();
        SubmitNodeCollector collector = (SubmitNodeCollector) Proxy.newProxyInstance(SubmitNodeCollector.class.getClassLoader(), new Class<?>[] {SubmitNodeCollector.class},
            (proxy, method, arguments) -> {
                if (method.getName().equals("submitCustomGeometry"))
                    drawn.incrementAndGet();
                return null;
            });
        state.entityType = EntityTypes.AREA_EFFECT_CLOUD;
        minecraft.getEntityRenderDispatcher().submit(state, new CameraRenderState(), 0, 0, 0, new PoseStack(), collector);
        return drawn.get();
    }

    /** Not a renderer of living things, like those of GeckoLib. */
    private static class OfAnotherMod extends EntityRenderer<Entity, EntityRenderState> {
        OfAnotherMod(Minecraft minecraft) {
            super(new EntityRendererProvider.Context(minecraft.getEntityRenderDispatcher(), null, null, null, minecraft.getResourceManager(), null, null, null, minecraft.font, null,
                null));
        }

        @Override
        public EntityRenderState createRenderState() {
            return new EntityRenderState();
        }
    }

    private static void enderman(ServerLevel end, int aside) {
        EntityTypes.ENDERMAN.spawn(end, FLOOR.offset(aside, 1, 6), EntitySpawnReason.COMMAND);
    }

    private static List<? extends Enderman> endermen(MinecraftServer server) {
        return server.getLevel(Level.END).getEntities(EntityTypes.ENDERMAN, player(server).getBoundingBox().inflate(80), enderman -> true);
    }

    private static void walls(ServerLevel end, Block of) {
        for (BlockPos pos : BlockPos.betweenClosed(FLOOR.offset(-3, 1, -3), FLOOR.offset(3, 3, 3)))
            if (Math.abs(pos.getX() - FLOOR.getX()) == 3 || Math.abs(pos.getZ() - FLOOR.getZ()) == 3)
                end.setBlockAndUpdate(pos, of.defaultBlockState());
    }

    private static void roof(ServerLevel end, Block of) {
        for (BlockPos pos : BlockPos.betweenClosed(FLOOR.offset(-5, 4, -5), FLOOR.offset(5, 4, 5)))
            end.setBlockAndUpdate(pos, of.defaultBlockState());
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static void picture(ClientGameTestContext context, String name) {
        context.takeScreenshot(TestScreenshotOptions.of(name).withSize(1280, 720).disableCounterPrefix());
    }

    private void check(boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
