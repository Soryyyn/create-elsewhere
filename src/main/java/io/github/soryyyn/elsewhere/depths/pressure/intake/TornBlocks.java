package io.github.soryyyn.elsewhere.depths.pressure.intake;

import io.github.soryyyn.elsewhere.depths.pressure.intake.Draught.Cell;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The leaves, sand and gravel an Intake tears loose: each shakes where it was, then flies to the mouth as a falling block. */
public final class TornBlocks {
    private static final int MOST = 48;
    /** It tears at one of the so many that are closest to the mouth. */
    private static final int CHOICE = 14;
    /** How many times as many come loose for each block a tick the mouth moves, as it has less time for each. */
    private static final double HURRIES = 6;
    private static final double SHAKES = 0.09, SPEED = 0.8, SWAYS = 0.35;
    /** On a block that is drawn, so one that was saved in the air falls when it is loaded again. */
    private static final String DRAWN = "create_elsewhere.drawn";

    /** Where it was torn loose, for how many ticks it still shakes there, the open block it was in last, and for how many ticks it rides at the bars. */
    private record Flight(Vec3 from, int shakes, BlockPos in, int atBars) {
        private Flight in(BlockPos pos) {
            return new Flight(from, shakes, pos, atBars);
        }
    }

    /** Takes a block in that has reached the mouth. */
    interface Taker {
        void swallow(BlockState state, Vec3 at);
    }

    private final Map<FallingBlockEntity, Flight> flying = new HashMap<>();
    /** Whether they go after the mouth once the beam has moved on. */
    private final boolean follow;

    TornBlocks(boolean follow) {
        this.follow = follow;
    }

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof FallingBlockEntity block && block.entityTags().contains(DRAWN))
                letGo(block, BlockPos.containing(block.getBoundingBox().getCenter()));
        });
    }

    boolean has(Entity entity) {
        return entity instanceof FallingBlockEntity block && flying.containsKey(block);
    }

    boolean isEmpty() {
        return flying.isEmpty();
    }

    /** Tears something loose now and then. */
    void tear(ServerLevel level, Draught draught, float pulls, int mouths) {
        if (flying.size() >= MOST * Math.min(3, mouths))
            return;
        double hurry = 1 + HURRIES * draught.speed();
        if (Weight.SMALL.moves(pulls))
            loosen(level, draught, Weight.SMALL, Math.min(2.4, 0.35 + (pulls - Weight.SMALL.strength) * 0.4) * hurry);
        if (Weight.HEAVY.moves(pulls))
            loosen(level, draught, Weight.HEAVY, hurry / 3);
    }

    /** @param rate how many, on average */
    private void loosen(ServerLevel level, Draught draught, Weight weight, double rate) {
        for (double left = rate; left > 0; left--)
            if (level.getRandom().nextDouble() < left)
                loosen(level, draught, weight);
    }

    private void loosen(ServerLevel level, Draught draught, Weight weight) {
        List<BlockPos> loose = draught.loose(weight), near = new ArrayList<>();
        for (Iterator<BlockPos> each = loose.iterator(); each.hasNext() && near.size() < CHOICE;) {
            BlockPos pos = each.next();
            if (!level.isLoaded(pos) || Weight.of(level.getBlockState(pos)) != weight)
                each.remove();
            else
                near.add(pos);
        }
        if (near.isEmpty())
            return;
        BlockPos pos = near.get(level.getRandom().nextInt(near.size()));
        loose.remove(pos);
        loosen(level, pos, draught.speed());
    }

    /** @param speed of the mouth: the faster it moves on, the shorter a block shakes */
    private void loosen(ServerLevel level, BlockPos pos, double speed) {
        RandomSource random = level.getRandom();
        BlockState state = level.getBlockState(pos);
        FallingBlockEntity block = FallingBlockEntity.fall(level, pos, state);
        block.setNoGravity(true);
        block.addTag(DRAWN);
        flying.put(block, new Flight(block.position(), (int) ((12 + random.nextInt(16)) / (1 + 20 * speed)), pos, 0));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.05);
        level.playSound(null, pos, state.getSoundType().getBreakSound(), SoundSource.BLOCKS, 0.35F, 0.8F + random.nextFloat() * 0.3F);
    }

    void fly(ServerLevel level, Draught draught, Taker mouth) {
        for (Iterator<Map.Entry<FallingBlockEntity, Flight>> each = flying.entrySet().iterator(); each.hasNext();) {
            Map.Entry<FallingBlockEntity, Flight> entry = each.next();
            FallingBlockEntity block = entry.getKey();
            if (!block.isAlive() || !fly(level, draught, entry, mouth))
                each.remove();
        }
    }

    /** Says whether it goes on flying. */
    private boolean fly(ServerLevel level, Draught draught, Map.Entry<FallingBlockEntity, Flight> entry, Taker mouth) {
        FallingBlockEntity block = entry.getKey();
        RandomSource random = level.getRandom();
        block.needsSync = true;
        block.time = 1;
        // Else it would catch on the branches, and turn back into a block where it touches the ground
        block.noPhysics = true;
        Flight flight = entry.getValue();
        if (flight.shakes > 0) {
            entry.setValue(new Flight(flight.from, flight.shakes - 1, flight.in, 0));
            Vec3 to = flight.from.add((random.nextDouble() - 0.5) * 2 * SHAKES, (random.nextDouble() - 0.5) * SHAKES, (random.nextDouble() - 0.5) * 2 * SHAKES);
            block.setDeltaMovement(to.subtract(block.position()));
            return true;
        }
        Vec3 middle = block.getBoundingBox().getCenter();
        if (flight.atBars > 0)
            return rides(level, draught, entry, middle, mouth);
        BlockPos in = BlockPos.containing(middle);
        Cell cell = draught.at(in);
        if (cell != null)
            entry.setValue(flight.in(in));
        else if ((cell = draught.at(flight.in)) == null) {
            if (follow && goesAfter(level, draught, entry, middle))
                return true;
            letGo(block, flight.in);
            return false;
        }
        double togo = draught.togo(middle), speed = SPEED * (0.35 + 0.65 * Math.min(1, draught.pull(togo)));
        double sway = level.getGameTime() * 0.35 + block.getId() * 1.7;
        Vec3 swing = new Vec3(Math.cos(sway), Math.sin(sway * 1.3), Math.sin(sway)), to = draught.way(cell, middle);
        if (togo > 1.5 && draught.at(BlockPos.containing(middle.add(swing))) != null)
            to = to.add(swing.scale(SWAYS)).add(0, -0.12, 0);
        block.setDeltaMovement(block.getDeltaMovement().lerp(to.scale(speed), 0.16));
        if (togo >= 0.9)
            return true;
        if (follow)
            return rides(level, draught, entry, middle, mouth);
        goesIn(level, block, middle, mouth);
        return false;
    }

    private static void goesIn(ServerLevel level, FallingBlockEntity block, Vec3 middle, Taker mouth) {
        BlockState state = block.getBlockState();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), middle.x, middle.y, middle.z, 6, 0.25, 0.25, 0.25, 0.05);
        block.discard();
        mouth.swallow(state, middle);
    }

    /** At the bars of a mouth that moves, until players see it there too. */
    private static boolean rides(ServerLevel level, Draught draught, Map.Entry<FallingBlockEntity, Flight> entry, Vec3 middle, Taker mouth) {
        Flight flight = entry.getValue();
        if (flight.atBars >= Wind.AT_BARS) {
            goesIn(level, entry.getKey(), middle, mouth);
            return false;
        }
        entry.setValue(new Flight(flight.from, 0, flight.in, flight.atBars + 1));
        entry.getKey().setDeltaMovement(draught.nearest(middle).rides(middle));
        return true;
    }

    /** After a mouth that has moved on, unless that is too far away by now. */
    private static boolean goesAfter(ServerLevel level, Draught draught, Map.Entry<FallingBlockEntity, Flight> entry, Vec3 middle) {
        Draught.Opening mouth = draught.nearest(middle);
        double far = mouth.far(middle);
        if (far > draught.reach() + Wind.FOLLOWS)
            return false;
        FallingBlockEntity block = entry.getKey();
        BlockPos in = BlockPos.containing(middle);
        Flight flight = level.getBlockState(in).canBeReplaced() ? entry.getValue().in(in) : entry.getValue();
        entry.setValue(far < Wind.CATCHES ? new Flight(flight.from, 0, flight.in, 1) : flight);
        block.setDeltaMovement(block.getDeltaMovement().lerp(mouth.moves().add(mouth.middle().subtract(middle).normalize().scale(SPEED)), 0.3));
        return true;
    }

    /** Takes in what is at the bars already, and lets the rest go. */
    void letGo(ServerLevel level, Taker mouth) {
        flying.entrySet().removeIf(entry -> {
            boolean arrived = entry.getValue().atBars > 0 && entry.getKey().isAlive();
            if (arrived)
                goesIn(level, entry.getKey(), entry.getKey().getBoundingBox().getCenter(), mouth);
            return arrived;
        });
        letGo();
    }

    /** They fall, and are blocks again where they land. */
    void letGo() {
        flying.forEach((block, flight) -> letGo(block, flight.in));
        flying.clear();
    }

    private static void letGo(FallingBlockEntity block, BlockPos in) {
        block.removeTag(DRAWN);
        // Nothing stopped it so far, so it may stick in a wall, or in the ground and fall through it
        block.setPos(Vec3.atBottomCenterOf(in));
        block.setDeltaMovement(Vec3.ZERO);
        block.setNoGravity(false);
        block.noPhysics = false;
        block.needsSync = true;
    }
}
