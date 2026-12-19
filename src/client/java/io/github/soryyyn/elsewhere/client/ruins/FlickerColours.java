package io.github.soryyyn.elsewhere.client.ruins;

import io.github.soryyyn.elsewhere.ruins.FlickerturfBlock;
import io.github.soryyyn.elsewhere.ruins.RuinsNoise;
import java.util.function.ToIntFunction;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The colours of what grows in the Ruins (palettes/ruins.gpl). They depend on the place: wide stretches from indigo over
 * teal to green that run into each other in single blocks. Lines in the ground have the colour of the ruin they lead to.
 */
public final class FlickerColours {
    private static final int[] GROWTH = {0x3B2FB0, 0x2456C9, 0x1787A8, 0x1FA57C, 0x35C46B};
    private static final int PINK = 0xE0489E, VIOLET = 0x8C4DF0, CYAN = 0x46E2F5;
    private static final int OPAQUE = 0xFF000000;

    private FlickerColours() {
    }

    /** The colour of the growth itself at a place. */
    public static int growth(BlockPos pos) {
        double at = 0.7 * RuinsNoise.smooth(pos.getX() / 46.0, pos.getZ() / 46.0, 1)
            + 0.3 * RuinsNoise.smooth(pos.getX() / 15.0, pos.getZ() / 15.0, 2);
        double step = (at - 0.22) / 0.56 * GROWTH.length + (RuinsNoise.hash(pos.getX(), pos.getZ(), 3) - 0.5) * 0.9;
        return OPAQUE | GROWTH[Mth.clamp((int) step, 0, GROWTH.length - 1)];
    }

    /** The colour of its tips: mostly pink, violet or cyan in patches. */
    public static int tips(BlockPos pos) {
        double at = RuinsNoise.smooth(pos.getX() / 21.0, pos.getZ() / 21.0, 8) + (RuinsNoise.hash(pos.getX(), pos.getZ(), 9) - 0.5) * 0.25;
        return OPAQUE | (at < 0.4 ? VIOLET : at < 0.62 ? PINK : CYAN);
    }

    static BlockTintSource growthTint() {
        return tint(FlickerColours::growth, GROWTH[2]);
    }

    static BlockTintSource tipsTint() {
        return tint(FlickerColours::tips, PINK);
    }

    static BlockTintSource always(int colour) {
        return state -> OPAQUE | colour;
    }

    private static BlockTintSource tint(ToIntFunction<BlockPos> colour, int anywhere) {
        return new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return OPAQUE | anywhere;
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                return state.getOptionalValue(FlickerturfBlock.LINE).flatMap(FlickerturfBlock.Line::accent)
                    .map(accent -> OPAQUE | accent.colour).orElseGet(() -> colour.applyAsInt(pos));
            }
        };
    }
}
