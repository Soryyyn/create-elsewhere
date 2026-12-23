package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.api.contraption.transformable.TransformableBlockEntity;
import com.zurrtum.create.content.contraptions.StructureTransform;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereTriggers;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A placed Void Lung. Mined, its item keeps its pressure and its strain. */
public class VoidLungBlockEntity extends SmartBlockEntity implements PressureHolder, TransformableBlockEntity {
    private final Lung lung = new Lung();

    public VoidLungBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.VOID_LUNG_ENTITY, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    @Override
    public Held held() {
        return lung.held;
    }

    @Override
    public float size() {
        return 1;
    }

    /** Only its output, at the end its block faces. */
    @Override
    public boolean opensAt(Direction side) {
        return side == getBlockState().getValue(VoidLungBlock.FACING);
    }

    public float strain() {
        return lung.strain;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel server))
            return;
        Vec3 at = Vec3.atCenterOf(worldPosition);
        if (lung.tick(server, at)) {
            Lung.implode(server, at, getBlockState());
            server.removeBlock(worldPosition, false);
            return;
        }
        BlockState state = getBlockState(), shown = lung.shown(state);
        if (shown != state)
            server.setBlockAndUpdate(worldPosition, shown);
        setChanged();
        if (server.getGameTime() % 10 == 0)
            sendData();
    }

    /** Create calls this once a contraption has set it down here. */
    @Override
    public void transform(BlockEntity blockEntity, StructureTransform transform) {
        broughtUp();
    }

    /** Set down or placed here: whether it was brought back up from the bottom, still pulling -10 atm, to y 0 or higher in the End. */
    void broughtUp() {
        if (level instanceof ServerLevel server && lung.fromBottom && server.dimension() == Level.END && !Pressure.inVoid(server, worldPosition.getY())
            && PressureHolder.needle(atm()) == (int) Pressure.DEEPEST)
            ElsewhereTriggers.LUNG_BROUGHT_UP.triggerNear(server, Vec3.atCenterOf(worldPosition), 32);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        lung.write(view);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        lung.read(view);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        lung.held.read(components, ElsewhereDataComponents.LUNG_PRESSURE, Held.BOTTOM);
        lung.strain = components.getOrDefault(ElsewhereDataComponents.LUNG_STRAIN, 0F);
        lung.fromBottom = components.getOrDefault(ElsewhereDataComponents.LUNG_FROM_BOTTOM, false);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        lung.held.write(components, ElsewhereDataComponents.LUNG_PRESSURE);
        if (lung.pressure() > 0 && lung.fromBottom)
            components.set(ElsewhereDataComponents.LUNG_FROM_BOTTOM, true);
        if (lung.strain > 0)
            components.set(ElsewhereDataComponents.LUNG_STRAIN, lung.strain);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        Held.discard(output, "Pressure");
        output.discard("Strain");
        output.discard("Filling");
        output.discard("FromBottom");
    }
}
