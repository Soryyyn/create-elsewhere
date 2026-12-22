package io.github.soryyyn.elsewhere.lost;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.registry.LostMachines;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/** Comes back by itself once no Phaser holds it, but never round somebody or a contraption that is in it. */
public class PhasedBlockEntity extends SmartBlockEntity {
    private static final int LOOK_TICKS = 4, AFTER_LOADING_TICKS = 10;
    private BlockState was = Blocks.AIR.defaultBlockState();
    private int loaded;

    public PhasedBlockEntity(BlockPos pos, BlockState state) {
        super(LostMachines.PHASED_BLOCK_ENTITY, pos, state);
    }

    void remember(BlockState state) {
        was = state;
        setChanged();
        sendData();
    }

    public BlockState was() {
        return was;
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide() || ++loaded < AFTER_LOADING_TICKS || level.getGameTime() % LOOK_TICKS != 0)
            return;
        if (!Phasing.holds(level, worldPosition) && !occupied())
            level.setBlock(worldPosition, was, PhasedBlock.UNNOTICED);
    }

    private boolean occupied() {
        AABB box = new AABB(worldPosition);
        return !level.getEntitiesOfClass(LivingEntity.class, box, entity -> !entity.isSpectator()).isEmpty()
            || !level.getEntitiesOfClass(AbstractContraptionEntity.class, box.inflate(1)).isEmpty();
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.store("Was", BlockState.CODEC, was);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        was = view.read("Was", BlockState.CODEC).orElse(was);
    }
}
