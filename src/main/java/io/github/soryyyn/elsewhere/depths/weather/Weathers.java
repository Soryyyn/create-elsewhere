package io.github.soryyyn.elsewhere.depths.weather;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import io.github.soryyyn.elsewhere.depths.Swing;
import io.github.soryyyn.elsewhere.depths.dome.Domes;
import io.github.soryyyn.elsewhere.depths.weather.EndWeather.Kind;
import io.github.soryyyn.elsewhere.mixin.EnderDragonFightAccessor;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalEntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Changes the weather of the End, and does to those in it what it does. */
public final class Weathers {
    private static final int WARMS = 5, SHELTERS = 6;
    /** How hard a gust pushes each tick, and how fast it takes somebody along at most. */
    private static final double BLOWS = 0.07, FASTEST = 0.42;
    /** One that steers itself through the air sets its own speed every tick: a gust carries it so many blocks a tick instead. */
    private static final double CARRIES = 0.3;
    /** How much of its way into the wind a mob loses in a full gust, a tick: one that walks into it is carried back. */
    private static final double HOLDS_BACK = 0.5;
    /** The frost leaves everybody so much health. */
    private static final float SPARES = 6;
    /** Below this, one is in the void and not on an island. */
    private static final int UNDER = -20;
    /** Around each player, in the shower: one comet in so many ticks. */
    private static final int COMETS = 90;
    /** One of so many is meant for the player. */
    private static final int AIMED = 12;

    /** Comets come from this height. */
    private static final int HIGH = 300;
    private static final List<Kind> TERRORS = Arrays.stream(Kind.values()).filter(kind -> kind != Kind.CLEAR).toList();
    private static final Map<ServerPlayer, Boolean> WARM = new WeakHashMap<>();
    /** Whether the dragon was alive a tick ago. */
    private static boolean fought = true;

    private Weathers() {
    }

    public static void register() {
        EndWeather.init();
        FrozenMobs.init();
        Swing.init();
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            if (level.dimension() == Level.END)
                tick(level);
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
            LiteralArgumentBuilder<CommandSourceStack> weather = Commands.literal("weather");
            for (Kind kind : Kind.values())
                weather.then(Commands.literal(kind.getSerializedName())
                    .executes(command -> start(command.getSource(), kind, kind == Kind.CLEAR ? 10 * 60 : 3 * 60))
                    .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 3600))
                        .executes(command -> start(command.getSource(), kind, IntegerArgumentType.getInteger(command, "seconds")))));
            dispatcher.register(Commands.literal("elsewhere").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).then(weather));
        });
    }

    private static int start(CommandSourceStack source, Kind kind, int seconds) {
        ServerLevel end = source.getServer().getLevel(Level.END);
        if (end == null)
            return 0;
        begin(end, kind, seconds * 20);
        source.sendSuccess(() -> Component.translatable("commands.create_elsewhere.weather",
            Component.translatable("create_elsewhere.weather." + kind.getSerializedName())), true);
        return 1;
    }

    public static void begin(ServerLevel end, Kind kind, int ticks) {
        long now = end.getGameTime();
        end.setAttached(EndWeather.WEATHER, new EndWeather(kind, now, now + ticks, end.getRandom().nextInt(Integer.MAX_VALUE)));
    }

    /** As often as it rains in the Overworld, and as long as it thunders. None while a dragon lives. */
    private static void next(ServerLevel level, EndWeather now, boolean fights, RandomSource random) {
        if (now == null || now.kind() != Kind.CLEAR || fights)
            begin(level, Kind.CLEAR, ServerLevel.RAIN_DELAY.sample(random));
        else
            begin(level, TERRORS.get(random.nextInt(TERRORS.size())), ServerLevel.THUNDER_DURATION.sample(random));
    }

    private static void end(ServerLevel level, EndWeather now) {
        long fades = level.getGameTime() + now.kind().fade;
        if (now.until() > fades)
            level.setAttached(EndWeather.WEATHER, new EndWeather(now.kind(), now.from(), fades, now.seed()));
    }

    private static boolean isDragonAlive(ServerLevel level) {
        return level.getDragonFight() != null && !((EnderDragonFightAccessor) level.getDragonFight()).create_elsewhere$isDragonKilled();
    }

    private static void tick(ServerLevel level) {
        RandomSource random = level.getRandom();
        EndWeather now = level.getAttached(EndWeather.WEATHER);
        boolean advances = level.getGameRules().get(GameRules.ADVANCE_WEATHER), fights = isDragonAlive(level);
        if (now != null && fights && !fought && now.kind() != Kind.CLEAR && advances)
            end(level, now);
        fought = fights;
        if (now == null || level.getGameTime() >= now.until() && advances) {
            next(level, now, fights, random);
            return;
        }
        float strength = EndWeather.strength(level, now.kind(), 0);
        if (strength == 0)
            return;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator())
                continue;
            switch (now.kind()) {
                case COMET_SHOWER -> {
                    if (strength > 0.4f && random.nextInt(COMETS) == 0)
                        comet(level, player, random);
                }
                case BLACK_FROST -> {
                    freeze(level, player, strength);
                    if (strength > 0.6f && level.getGameTime() % 4 == 0)
                        freezeWater(level, player.blockPosition(), random);
                }
                default -> {
                }
            }
        }
        if (now.kind() == Kind.PRESSURE_WIND)
            for (Entity entity : level.getAllEntities())
                if (entity instanceof Mob mob)
                    blow(level, mob);
    }

    /** A gust throws mobs as it throws players, but no boss. */
    private static void blow(ServerLevel level, Mob mob) {
        float gust = EndWeather.gust(level, mob.position(), 0);
        if (gust == 0 || !mob.isAlive() || mob.isPassenger() || mob.isLeashed() || mob.is(ConventionalEntityTypeTags.BOSSES))
            return;
        Vec3 way = EndWeather.windward(level);
        if (mob.getDeltaMovement().dot(way) > FASTEST || !isInTheOpen(level, mob, way))
            return;
        if (mob.isNoGravity()) {
            mob.move(MoverType.SELF, way.scale(gust * CARRIES));
            return;
        }
        Vec3 moves = mob.getDeltaMovement();
        double upwind = Math.min(0, moves.x * way.x + moves.z * way.z) * HOLDS_BACK * gust;
        mob.setDeltaMovement(moves.x - way.x * upwind + way.x * gust * BLOWS, moves.y, moves.z - way.z * upwind + way.z * gust * BLOWS);
    }

    /** Most fall past the islands and burst in the void, some hit the ground, and now and then one is meant for the player. */
    private static void comet(ServerLevel level, ServerPlayer player, RandomSource random) {
        if (player.getY() < UNDER) {
            nearMiss(level, player, random);
            return;
        }
        int under = level.getHeight(Heightmap.Types.MOTION_BLOCKING, player.getBlockX(), player.getBlockZ());
        if (random.nextInt(AIMED) == 0 && under > 0) {
            aim(level, player);
            return;
        }
        boolean strikes = random.nextInt(3) == 0;
        for (int tries = 0; tries < 24; tries++) {
            Vec3 beside = beside(player, random, strikes ? 12 : 20, strikes ? 44 : 70);
            int x = Mth.floor(beside.x), z = Mth.floor(beside.z);
            if (!level.isLoaded(new BlockPos(x, 0, z)))
                continue;
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            if (strikes != ground > 0)
                continue;
            int y = strikes ? ground : Mth.nextInt(random, -300, -80);
            Comet.fall(level, new Vec3(x + 0.5, y, z + 0.5), HIGH - y, null, false);
            return;
        }
    }

    public static void aim(ServerLevel level, ServerPlayer player) {
        boolean inTheVoid = player.getY() < UNDER;
        double y = inTheVoid ? player.getY() : level.getHeight(Heightmap.Types.MOTION_BLOCKING, player.getBlockX(), player.getBlockZ());
        Comet.fall(level, new Vec3(player.getX(), y, player.getZ()), inTheVoid ? 150 : HIGH - y, player, inTheVoid);
    }

    /** Down in the void they tear past close by, on their way to the bottom. Some hit what hangs there. */
    private static void nearMiss(ServerLevel level, ServerPlayer player, RandomSource random) {
        if (random.nextInt(6) == 0) {
            aim(level, player);
            return;
        }
        for (int tries = 0; tries < 12; tries++) {
            Vec3 past = beside(player, random, 6, 18);
            Vec3 from = past.subtract(EndWeather.fall(level).scale(60));
            if (level.clip(new ClipContext(from, past, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS)
                continue;
            Comet.fall(level, past, 110, null, true);
            return;
        }
    }

    private static Vec3 beside(Player player, RandomSource random, int least, int most) {
        float turned = random.nextFloat() * Mth.TWO_PI;
        int away = Mth.nextInt(random, least, most);
        return player.position().add(Mth.cos(turned) * away, 0, Mth.sin(turned) * away);
    }

    /** What the wind does to this player. Players move themselves, so their own client asks. */
    public static Vec3 push(Player player) {
        float gust = EndWeather.gust(player.level(), player.position(), 0);
        if (gust == 0 || player.isSpectator() || player.getAbilities().flying || player.isPassenger() || player.isShiftKeyDown() && player.onGround())
            return Vec3.ZERO;
        Vec3 way = EndWeather.windward(player.level());
        if (player.getDeltaMovement().dot(way) > FASTEST || !isInTheOpen(player.level(), player, way))
            return Vec3.ZERO;
        return way.scale(gust * BLOWS);
    }

    /** Whether nothing stands between it and the wind. */
    public static boolean isInTheOpen(Level level, Entity entity, Vec3 wind) {
        Vec3 eye = entity.getEyePosition();
        return !Domes.shelters(entity) && level.clip(new ClipContext(eye, eye.subtract(wind.normalize().scale(SHELTERS)),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity)).getType() == HitResult.Type.MISS;
    }

    private static void freeze(ServerLevel level, ServerPlayer player, float strength) {
        if (strength < 0.6f || player.isCreative() || !player.canFreeze())
            return;
        if (player.tickCount % 20 == 0 || !WARM.containsKey(player))
            WARM.put(player, Domes.shelters(player) || isWarm(level, player.blockPosition()));
        // Minecraft itself takes two off again each tick, and hurts who is frozen through
        int most = player.getTicksRequiredToFreeze() + (player.getHealth() > SPARES ? 4 : 1);
        if (!WARM.get(player))
            player.setTicksFrozen(Math.min(most, player.getTicksFrozen() + 2 + (player.tickCount & 1)));
    }

    /** Water under the open sky turns to ice, as it does in a cold biome, only much faster. */
    private static void freezeWater(ServerLevel level, BlockPos middle, RandomSource random) {
        BlockPos above = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, middle.offset(random.nextInt(33) - 16, 0, random.nextInt(33) - 16));
        BlockPos pos = above.below();
        BlockState state = level.getBlockState(pos);
        if (level.isLoaded(pos) && state.is(Blocks.WATER) && state.getFluidState().isSource() && !isWarm(level, pos))
            level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
    }

    /** In a Black Frost every block is as slippery as ice. */
    public static float friction(Level level, float friction) {
        float frost = FrozenMobs.ground(level, 0);
        return frost == 0 ? friction : Math.max(friction, Mth.lerp(frost, friction, Blocks.ICE.getFriction()));
    }

    /** On frozen ground every step also rings of ice and crunches of frost. */
    public static void stepOnIce(Entity entity) {
        float frost = FrozenMobs.ground(entity.level(), 0);
        if (frost <= 0)
            return;
        entity.playSound(SoundType.GLASS.getStepSound(), 0.25f * frost, SoundType.GLASS.getPitch());
        entity.playSound(SoundType.POWDER_SNOW.getStepSound(), 0.15f * frost, 1.2f);
    }

    public static boolean isWarm(Level level, BlockPos middle) {
        return BlockPos.betweenClosedStream(middle.offset(-WARMS, -2, -WARMS), middle.offset(WARMS, 3, WARMS))
            .anyMatch(pos -> warms(level.getBlockState(pos)));
    }

    private static boolean warms(BlockState state) {
        return state.is(BlockTags.FIRE) || CampfireBlock.isLitCampfire(state) || state.is(Blocks.MAGMA_BLOCK)
            || state.getFluidState().is(FluidTags.LAVA) || BlazeBurnerBlock.getHeatLevelOf(state).isAtLeast(HeatLevel.FADING);
    }

}
