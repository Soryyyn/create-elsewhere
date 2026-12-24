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
    private static final double SHAKES = 0.09, SPEED = 0.8, SWAYS = 0.35;
    /** On a block that is drawn, so one that was saved in the air falls when it is loaded again. */
    private static final String DRAWN = "create_elsewhere.drawn";

    /** Where it was torn loose, for how many ticks it still shakes there, and the open block it was in last. */
    private record Flight(Vec3 from, int shakes, BlockPos in) {
    }

    /** Takes a block in that has reached the mouth. */
    interface Mouth {
        void swallow(BlockState state, Vec3 at);
    }

    private final Map<FallingBlockEntity, Flight> flying = new HashMap<>();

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

    /** Tears something loose now and then, and says whether that opens the way for more. */
    boolean tear(ServerLevel level, Draught draught, float pulls, int mouths) {
        if (flying.size() >= MOST * Math.min(3, mouths))
            return false;
        RandomSource random = level.getRandom();
        if (Weight.SMALL.moves(pulls)) {
            float rate = Math.min(2.4F, 0.35F + (pulls - Weight.SMALL.atm) * 0.4F);
            for (float left = rate; left > 0; left--)
                if (random.nextFloat() < left)
                    loosen(level, draught, Weight.SMALL);
        }
        return Weight.HEAVY.moves(pulls) && random.nextInt(3) == 0 && loosen(level, draught, Weight.HEAVY);
    }

    private boolean loosen(ServerLevel level, Draught draught, Weight weight) {
        List<BlockPos> loose = draught.loose(weight), near = new ArrayList<>();
        for (Iterator<BlockPos> each = loose.iterator(); each.hasNext() && near.size() < CHOICE;) {
            BlockPos pos = each.next();
            if (!level.isLoaded(pos) || Weight.of(level.getBlockState(pos)) != weight)
                each.remove();
            else if (weight == Weight.SMALL || level.getBlockState(pos.above()).isAir())
                near.add(pos);
        }
        if (near.isEmpty())
            return false;
        BlockPos pos = near.get(level.getRandom().nextInt(near.size()));
        loose.remove(pos);
        loosen(level, pos);
        return true;
    }

    private void loosen(ServerLevel level, BlockPos pos) {
        RandomSource random = level.getRandom();
        BlockState state = level.getBlockState(pos);
        FallingBlockEntity block = FallingBlockEntity.fall(level, pos, state);
        block.setNoGravity(true);
        block.addTag(DRAWN);
        flying.put(block, new Flight(block.position(), 12 + random.nextInt(16), pos));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.05);
        level.playSound(null, pos, state.getSoundType().getBreakSound(), SoundSource.BLOCKS, 0.35F, 0.8F + random.nextFloat() * 0.3F);
    }

    void fly(ServerLevel level, Draught draught, Mouth mouth) {
        for (Iterator<Map.Entry<FallingBlockEntity, Flight>> each = flying.entrySet().iterator(); each.hasNext();) {
            Map.Entry<FallingBlockEntity, Flight> entry = each.next();
            FallingBlockEntity block = entry.getKey();
            if (!block.isAlive() || !fly(level, draught, entry, mouth))
                each.remove();
        }
    }

    /** Says whether it goes on flying. */
    private static boolean fly(ServerLevel level, Draught draught, Map.Entry<FallingBlockEntity, Flight> entry, Mouth mouth) {
        FallingBlockEntity block = entry.getKey();
        RandomSource random = level.getRandom();
        block.needsSync = true;
        block.time = 1;
        // Else it would catch on the branches, and turn back into a block where it touches the ground
        block.noPhysics = true;
        Flight flight = entry.getValue();
        if (flight.shakes > 0) {
            entry.setValue(new Flight(flight.from, flight.shakes - 1, flight.in));
            Vec3 to = flight.from.add((random.nextDouble() - 0.5) * 2 * SHAKES, (random.nextDouble() - 0.5) * SHAKES, (random.nextDouble() - 0.5) * 2 * SHAKES);
            block.setDeltaMovement(to.subtract(block.position()));
            return true;
        }
        Vec3 middle = block.getBoundingBox().getCenter();
        BlockPos in = BlockPos.containing(middle);
        Cell cell = draught.at(in);
        if (cell != null)
            entry.setValue(new Flight(flight.from, 0, in));
        else if ((cell = draught.at(flight.in)) == null) {
            letGo(block, flight.in);
            return false;
        }
        double togo = draught.togo(cell, middle), speed = SPEED * (0.35 + 0.65 * Math.min(1, draught.pull(togo)));
        double sway = level.getGameTime() * 0.35 + block.getId() * 1.7;
        Vec3 swing = new Vec3(Math.cos(sway), Math.sin(sway * 1.3), Math.sin(sway)), to = draught.way(cell, middle);
        if (togo > 1.5 && draught.at(BlockPos.containing(middle.add(swing))) != null)
            to = to.add(swing.scale(SWAYS)).add(0, -0.12, 0);
        block.setDeltaMovement(block.getDeltaMovement().lerp(to.scale(speed), 0.16));
        if (!cell.atMouth() || togo >= 0.9)
            return true;
        BlockState state = block.getBlockState();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), middle.x, middle.y, middle.z, 6, 0.25, 0.25, 0.25, 0.05);
        block.discard();
        mouth.swallow(state, middle);
        return false;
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
