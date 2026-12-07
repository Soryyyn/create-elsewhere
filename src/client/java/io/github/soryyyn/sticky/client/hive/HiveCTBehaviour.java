package io.github.soryyyn.sticky.client.hive;

import com.zurrtum.create.api.connectivity.ConnectivityHandler;
import com.zurrtum.create.client.foundation.block.connected.AllCTTypes;
import com.zurrtum.create.client.foundation.block.connected.CTSpriteShiftEntry;
import com.zurrtum.create.client.foundation.block.connected.CTSpriteShifter;
import com.zurrtum.create.client.foundation.block.connected.ConnectedTextureBehaviour;
import io.github.soryyyn.sticky.CreateSticky;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Hive blocks joined into one hive look like one big hive, like Create's fluid tanks: a frame around each whole face,
 * the comb running on inside it. Sides join in any rectangle, top and bottom as the hive's square. The tiles are
 * {@code textures/block/mechanical_hive_<face>_connected/<n>.png} (see tools/placeholder_textures.py).
 */
public class HiveCTBehaviour extends ConnectedTextureBehaviour.Base {
    public static final CTSpriteShiftEntry SIDE = shift(AllCTTypes.RECTANGLE, "side");
    public static final CTSpriteShiftEntry TOP = shift(AllCTTypes.RECTANGLE_WITHOUT_SINGLE, "top");
    public static final CTSpriteShiftEntry BOTTOM = shift(AllCTTypes.RECTANGLE_WITHOUT_SINGLE, "bottom");

    private static CTSpriteShiftEntry shift(com.zurrtum.create.client.foundation.block.connected.CTType type,
        String face) {
        return CTSpriteShifter.getCT(type, CreateSticky.asResource("block/mechanical_hive_" + face),
            CreateSticky.asResource("block/mechanical_hive_" + face + "_connected"));
    }

    @Override
    public @Nullable CTSpriteShiftEntry getShift(BlockState state, Direction direction,
        @Nullable TextureAtlasSprite sprite) {
        return switch (direction) {
            case UP -> TOP;
            case DOWN -> BOTTOM;
            default -> SIDE;
        };
    }

    @Override
    public boolean buildContextForOccludedDirections() {
        return true;
    }

    /** Only blocks of the same hive join up, not two hives standing side by side. */
    @Override
    public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter reader, BlockPos pos,
        BlockPos otherPos, Direction face) {
        return state.getBlock() == other.getBlock() && ConnectivityHandler.isConnected(reader, pos, otherPos);
    }
}
