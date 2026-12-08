package io.github.soryyyn.sticky.tracks;

import com.zurrtum.create.content.trains.entity.Carriage;
import com.zurrtum.create.content.trains.entity.CarriageBogey;
import com.zurrtum.create.content.trains.entity.Train;
import com.zurrtum.create.content.trains.entity.TravellingPoint;
import com.zurrtum.create.content.trains.track.ITrackBlock;
import io.github.soryyyn.sticky.registry.StickyAttachments;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Honey poured on a train track (a honey bottle on a track block) makes a slow zone: a train with a bogey on it brakes
 * down to a quarter of its top speed. Water (a water bottle or bucket on it, or the track getting waterlogged) washes the
 * honey off. Kept per chunk (a synced attachment), so clients can draw the honey.
 */
public final class HoneyedTracks {
    /** How fast a train may go over honey, of its top speed. */
    public static final float SPEED_FACTOR = 0.25f;

    private HoneyedTracks() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register(HoneyedTracks::use);
    }

    /** The honeyed track positions in {@code chunk}. */
    public static List<BlockPos> in(LevelChunk chunk) {
        return chunk.getAttachedOrElse(StickyAttachments.HONEYED_TRACKS, List.of());
    }

    /**
     * Whether the track at {@code pos} is honeyed. On the server, honey whose track is gone or under water is dropped
     * here.
     */
    public static boolean honeyed(Level level, BlockPos pos) {
        if (!level.hasChunkAt(pos))
            return false;
        LevelChunk chunk = level.getChunkAt(pos);
        if (!in(chunk).contains(pos))
            return false;
        BlockState state = level.getBlockState(pos);
        boolean still = state.getBlock() instanceof ITrackBlock
            && !(state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED));
        if (!still && !level.isClientSide())
            remove(level, pos);
        return still;
    }

    public static boolean add(Level level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        List<BlockPos> honey = in(chunk);
        if (honey.contains(pos))
            return false;
        List<BlockPos> more = new ArrayList<>(honey);
        more.add(pos.immutable());
        chunk.setAttached(StickyAttachments.HONEYED_TRACKS, List.copyOf(more));
        chunk.markUnsaved();
        return true;
    }

    public static boolean remove(Level level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        List<BlockPos> honey = in(chunk);
        if (!honey.contains(pos))
            return false;
        List<BlockPos> less = new ArrayList<>(honey);
        less.remove(pos);
        if (less.isEmpty())
            chunk.removeAttached(StickyAttachments.HONEYED_TRACKS);
        else
            chunk.setAttached(StickyAttachments.HONEYED_TRACKS, List.copyOf(less));
        chunk.markUnsaved();
        return true;
    }

    private static InteractionResult use(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        if (!(level.getBlockState(pos).getBlock() instanceof ITrackBlock) || player.isSpectator())
            return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.HONEY_BOTTLE)) {
            if (honeyed(level, pos))
                return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                add(level, pos);
                player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, new ItemStack(Items.GLASS_BOTTLE)));
                level.playSound(null, pos, SoundEvents.HONEY_BLOCK_PLACE, SoundSource.BLOCKS, 1, 1);
            }
            return InteractionResult.SUCCESS;
        }
        if (isWater(held) && honeyed(level, pos)) {
            if (!level.isClientSide()) {
                remove(level, pos);
                if (held.is(Items.POTION))
                    player.setItemInHand(hand,
                        ItemUtils.createFilledResult(held, player, new ItemStack(Items.GLASS_BOTTLE)));
                level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.6f, 1.2f);
                ((ServerLevel) level).sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.2,
                    pos.getZ() + 0.5, 12, 0.3, 0.05, 0.3, 0.1);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    private static boolean isWater(ItemStack stack) {
        if (stack.is(Items.WATER_BUCKET))
            return true;
        PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
        return stack.is(Items.POTION) && potion != null && potion.is(Potions.WATER);
    }

    /** Whether a bogey of {@code train} stands on honey. */
    public static boolean onHoney(Train train, MinecraftServer server) {
        if (train.graph == null || train.derailed)
            return false;
        for (Carriage carriage : train.carriages)
            for (CarriageBogey bogey : List.of(carriage.leadingBogey(), carriage.trailingBogey())) {
                TravellingPoint point = bogey.leading();
                if (point == null || point.edge == null)
                    continue;
                ServerLevel level = server.getLevel(bogey.getDimension());
                if (level == null)
                    continue;
                BlockPos pos = BlockPos.containing(point.getPosition(train.graph));
                if (honeyed(level, pos) || honeyed(level, pos.below()))
                    return true;
            }
        return false;
    }

    /** Brakes {@code train} towards a quarter of its top speed, sticky but not all at once. */
    public static void brake(Train train) {
        train.speed = brakedSpeed(train.speed, train.maxSpeed(), train.acceleration());
    }

    /**
     * The speed a train going {@code speed} has after a tick on honey: if faster than a quarter of {@code maxSpeed}, it
     * loses a fifth of the difference, at least twice its {@code acceleration}, but never drops under that quarter.
     */
    public static double brakedSpeed(double speed, double maxSpeed, double acceleration) {
        double cap = maxSpeed * SPEED_FACTOR;
        double abs = Math.abs(speed);
        if (abs <= cap)
            return speed;
        return Math.copySign(Math.max(cap, abs - Math.max(acceleration * 2, (abs - cap) * 0.2)), speed);
    }

    /** Where on a honeyed track the client puts a blob of honey. */
    public static Vec3 blobAt(BlockPos pos, double u, double v) {
        return new Vec3(pos.getX() + 0.15 + u * 0.7, pos.getY() + 0.13, pos.getZ() + 0.15 + v * 0.7);
    }
}
