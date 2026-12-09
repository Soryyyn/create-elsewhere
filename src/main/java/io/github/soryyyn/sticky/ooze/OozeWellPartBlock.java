package io.github.soryyyn.sticky.ooze;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** The samson post and the space over the crank box and the wellhead, where the beam swings. */
public class OozeWellPartBlock extends OozeWellStructureBlock {
    public static final EnumProperty<OozeWellPart> PART = EnumProperty.create("part", OozeWellPart.class,
        OozeWellPart.STRUCTURE);

    public OozeWellPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(PART, OozeWellPart.POST));
    }

    @Override
    public OozeWellPart part(BlockState state) {
        return state.getValue(PART);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(PART));
    }
}
