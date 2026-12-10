package io.github.soryyyn.sticky.ooze;

import com.zurrtum.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Ooze Well ({@link OozeWellBlockEntity}): a gearbox with the shaft through it along its axis, and on top a glass
 * pump chamber in copper that strokes up and down over a fixed plunger, once a turn. Pipes take what it pumped from
 * the flanges on its two other sides ({@link #isOutlet}).
 */
public class OozeWellBlock extends HorizontalAxisKineticBlock implements IBE<OozeWellBlockEntity> {

    public OozeWellBlock(Properties properties) {
        super(properties);
    }

    /** Whether pipes take its fluid from {@code side}: the sides across its shaft, not the top, bottom or shaft ends. */
    public static boolean isOutlet(BlockState state, Direction side) {
        return side.getAxis().isHorizontal() && side.getAxis() != state.getValue(HORIZONTAL_AXIS);
    }

    @Override
    public Class<OozeWellBlockEntity> getBlockEntityClass() {
        return OozeWellBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends OozeWellBlockEntity> getBlockEntityType() {
        return StickyBlockEntityTypes.OOZE_WELL;
    }
}
