package io.github.soryyyn.elsewhere.ruins;

import java.util.Optional;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** The ground of the Ruins. Lines of it shine in the colour of the big ruin they lead to. */
public class FlickerturfBlock extends Block {
    public static final EnumProperty<Line> LINE = EnumProperty.create("line", Line.class);

    /** Which ruin's line it is in, if any. */
    public enum Line implements StringRepresentable {
        NONE(null), CYAN(Accent.CYAN), RED(Accent.RED), VIOLET(Accent.VIOLET), LIME(Accent.LIME);

        private final Accent accent;

        Line(Accent accent) {
            this.accent = accent;
        }

        public Optional<Accent> accent() {
            return Optional.ofNullable(accent);
        }

        @Override
        public String getSerializedName() {
            return accent == null ? "none" : accent.getSerializedName();
        }
    }

    public FlickerturfBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LINE, Line.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LINE);
    }

    public BlockState leadingTo(Accent accent) {
        for (Line line : Line.values())
            if (line.accent == accent)
                return defaultBlockState().setValue(LINE, line);
        return defaultBlockState();
    }
}
