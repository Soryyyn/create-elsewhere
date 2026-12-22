package io.github.soryyyn.elsewhere.lost;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.registry.LostMachines;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class ElsewhereBlockEntity extends SmartBlockEntity {
    private String place = "";
    private float radius;

    public ElsewhereBlockEntity(BlockPos pos, BlockState state) {
        super(LostMachines.ELSEWHERE_ENTITY, pos, state);
    }

    public void set(String biome, float radius) {
        place = biome;
        this.radius = radius;
        setChanged();
        sendData();
    }

    @Override
    public void tick() {
        super.tick();
        if (radius > 0)
            Domes.tell(level, worldPosition, Vec3.atCenterOf(worldPosition), radius, place);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.putString("Place", place);
        view.putFloat("Radius", radius);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        place = view.getStringOr("Place", "");
        radius = view.getFloatOr("Radius", 0);
    }
}
