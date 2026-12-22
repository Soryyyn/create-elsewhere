package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.AllSoundEvents;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Each time an Atmospheric Engine's piston hits the bottom: a thump and a gust out of its side, bigger the harder its holder pulls. */
public class EngineStroke extends AnimationBehaviour<AtmosphericEngineBlockEntity> {
    /** The strength from which on it blows out of two sides. */
    private static final int STRONG = 7;
    private float since;

    public EngineStroke(AtmosphericEngineBlockEntity engine) {
        super(engine);
    }

    @Override
    public void tickAnimation() {
        Level level = getLevel();
        if (level == null || blockEntity.strength() == 0 || blockEntity.getSpeed() == 0)
            return;
        float now = Mth.frac(AtmosphericEngineRig.stroke(blockEntity) - AtmosphericEngineRig.HITS);
        if (now < since)
            hit(level, blockEntity.strength());
        since = now;
    }

    private void hit(Level level, int strength) {
        BlockPos pos = getPos();
        Direction facing = blockEntity.getBlockState().getValue(BlockStateProperties.FACING);
        List<Direction> open = new ArrayList<>();
        for (Direction side : Direction.values())
            if (side.getAxis() != facing.getAxis() && !level.getBlockState(pos.relative(side)).isSolidRender())
                open.add(side);
        if (!open.isEmpty()) {
            Direction side = Util.getRandom(open, level.getRandom());
            blow(level, facing, side);
            if (strength >= STRONG && open.contains(side.getOpposite()))
                blow(level, facing, side.getOpposite());
        }
        Vec3 middle = Vec3.atCenterOf(pos);
        float loud = strength / 10F, pitch = level.getRandom().nextFloat() * 0.1F;
        AllSoundEvents.STEAM.playAt(level, middle, 0.03F + 0.09F * loud, 1.1F - 0.3F * loud + pitch, false);
        level.playLocalSound(middle.x, middle.y, middle.z, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.06F + 0.14F * loud,
            0.75F - 0.25F * loud + pitch, false);
    }

    private void blow(Level level, Direction facing, Direction side) {
        Vec3 out = side.getUnitVec3(), front = facing.getUnitVec3();
        Gusts.jet(level, Vec3.atCenterOf(getPos()).add(out.scale(0.45)).subtract(front.scale(0.15)), out.add(front.scale(0.35)));
    }
}
