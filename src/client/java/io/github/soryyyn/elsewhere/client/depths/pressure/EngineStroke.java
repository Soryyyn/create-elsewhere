package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.AllSoundEvents;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Each time an Atmospheric Engine's piston hits the bottom: a thump and a gust out of its side, bigger the harder its holder pulls.
 * All engines strike at almost the same time, so only the nearest to the player is heard, not a sum of them all.
 */
public class EngineStroke extends AnimationBehaviour<AtmosphericEngineBlockEntity> {
    /** Ticks in which the strokes of all engines are one. */
    private static final int TOGETHER = 4;
    private static @Nullable EngineStroke nearest;
    private static double away;
    private static long heard;
    private float since;

    public EngineStroke(AtmosphericEngineBlockEntity engine) {
        super(engine);
    }

    static void register() {
        ClientTickEvents.END_LEVEL_TICK.register(level -> {
            EngineStroke stroke = nearest;
            nearest = null;
            if (stroke == null || Math.abs(level.getGameTime() - heard) < TOGETHER)
                return;
            heard = level.getGameTime();
            if (stroke.getLevel() == level)
                stroke.thump(level);
        });
    }

    @Override
    public void tickAnimation() {
        Level level = getLevel();
        if (level == null || blockEntity.strength() == 0 || blockEntity.getSpeed() == 0)
            return;
        float now = Mth.frac(AtmosphericEngineRig.stroke(blockEntity) - AtmosphericEngineRig.HITS);
        if (now < since)
            hit(level);
        since = now;
    }

    private void hit(Level level) {
        BlockPos pos = getPos();
        Direction facing = blockEntity.getBlockState().getValue(BlockStateProperties.FACING);
        List<Direction> open = new ArrayList<>();
        for (Direction side : Direction.values())
            if (side.getAxis() != facing.getAxis() && !level.getBlockState(pos.relative(side)).isSolidRender())
                open.add(side);
        if (!open.isEmpty()) {
            blow(level, facing, Util.getRandom(open, level.getRandom()));
        }
        double here = Minecraft.getInstance().gameRenderer.mainCamera().position().distanceToSqr(Vec3.atCenterOf(pos));
        if (nearest == null || here < away) {
            nearest = this;
            away = here;
        }
    }

    private void thump(Level level) {
        Vec3 middle = Vec3.atCenterOf(getPos());
        float loud = blockEntity.strength() / 10F, pitch = level.getRandom().nextFloat() * 0.1F;
        AllSoundEvents.STEAM.playAt(level, middle, 0.01F + 0.03F * loud, 1.1F - 0.3F * loud + pitch, false);
        level.playLocalSound(middle.x, middle.y, middle.z, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.02F + 0.05F * loud,
            0.75F - 0.25F * loud + pitch, false);
    }

    private void blow(Level level, Direction facing, Direction side) {
        Vec3 out = side.getUnitVec3(), front = facing.getUnitVec3();
        Gusts.jet(level, Vec3.atCenterOf(getPos()).add(out.scale(0.45)).subtract(front.scale(0.15)), out.add(front.scale(0.35)));
    }
}
