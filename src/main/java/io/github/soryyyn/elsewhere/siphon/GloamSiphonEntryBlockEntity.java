package io.github.soryyyn.elsewhere.siphon;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.equipment.clipboard.ClipboardCloneable;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Passes pipes, clipboards and the filter slot at a Gloam Siphon's entry on to its {@link GloamSiphonBlockEntity}. */
public class GloamSiphonEntryBlockEntity extends SmartBlockEntity implements ClipboardCloneable {
    public GloamSiphonEntryBlockEntity(BlockPos pos, BlockState state) {
        super(ElsewhereBlockEntityTypes.GLOAM_SIPHON_ENTRY, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        behaviours.add(new SiphonFilterBehaviour(this));
    }

    /** What the entry leads to, or null on the sides without it and while the exit isn't loaded. */
    public @Nullable SiphonTank tank(@Nullable Direction side) {
        if (side != getBlockState().getValue(SiphonPartBlock.FACING).getOpposite())
            return null;
        GloamSiphonBlockEntity siphon = siphon();
        return siphon == null ? null : siphon.tank();
    }

    @Nullable GloamSiphonBlockEntity siphon() {
        return level == null || !level.isLoaded(SiphonPartBlock.other(worldPosition, getBlockState())) ? null
            : SiphonPartBlock.siphon(level, worldPosition, getBlockState());
    }

    @Override
    public String getClipboardKey() {
        return GloamSiphonBlockEntity.CLIPBOARD_KEY;
    }

    @Override
    public boolean writeToClipboard(ValueOutput view, Direction side) {
        GloamSiphonBlockEntity siphon = siphon();
        return siphon != null && siphon.writeToClipboard(view, side);
    }

    @Override
    public boolean readFromClipboard(ValueInput view, Player player, Direction side, boolean simulate) {
        GloamSiphonBlockEntity siphon = siphon();
        return siphon != null && siphon.readFromClipboard(view, player, side, simulate);
    }
}
