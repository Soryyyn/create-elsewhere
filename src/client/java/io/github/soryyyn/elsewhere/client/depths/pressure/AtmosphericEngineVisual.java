package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.flywheel.api.instance.Instance;
import com.zurrtum.create.client.flywheel.api.visual.DynamicVisual;
import com.zurrtum.create.client.flywheel.api.visualization.VisualizationContext;
import com.zurrtum.create.client.flywheel.lib.instance.InstanceTypes;
import com.zurrtum.create.client.flywheel.lib.instance.TransformedInstance;
import com.zurrtum.create.client.flywheel.lib.model.Models;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.flywheel.lib.visual.AbstractBlockEntityVisual;
import com.zurrtum.create.client.flywheel.lib.visual.SimpleDynamicVisual;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlockEntity;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jspecify.annotations.Nullable;

/** The crank, rod and piston of an Atmospheric Engine where Flywheel draws them, set each frame as the renderer sets them. */
public class AtmosphericEngineVisual extends AbstractBlockEntityVisual<AtmosphericEngineBlockEntity> implements SimpleDynamicVisual {
    private final TransformedInstance crank;
    private final TransformedInstance rod;
    private final TransformedInstance piston;
    private final Direction facing;
    private final PoseStack stack = new PoseStack();
    private float lastAngle = Float.NaN;

    public AtmosphericEngineVisual(VisualizationContext context, AtmosphericEngineBlockEntity engine, float partialTick) {
        super(context, engine, partialTick);
        facing = blockState.getValue(BlockStateProperties.FACING);
        crank = instance(AtmosphericEngineRig.CRANK);
        rod = instance(AtmosphericEngineRig.ROD);
        piston = instance(AtmosphericEngineRig.PISTON);
        animate();
    }

    private TransformedInstance instance(PartialModel model) {
        return instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.chunkPartial(model)).createInstance();
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        animate();
    }

    private void animate() {
        float angle = AtmosphericEngineRig.angle(blockEntity);
        if (angle == lastAngle)
            return;
        lastAngle = angle;
        AtmosphericEngineRig.crank(origin(), facing, angle);
        crank.setTransform(stack).setChanged();
        AtmosphericEngineRig.rod(origin(), facing, angle);
        rod.setTransform(stack).setChanged();
        AtmosphericEngineRig.piston(origin(), facing, angle);
        piston.setTransform(stack).setChanged();
    }

    private PoseStack origin() {
        BlockPos at = getVisualPosition();
        stack.setIdentity();
        stack.translate(at.getX(), at.getY(), at.getZ());
        return stack;
    }

    @Override
    public void updateLight(float partialTick) {
        relight(crank, rod, piston);
    }

    @Override
    protected void _delete() {
        crank.delete();
        rod.delete();
        piston.delete();
    }

    @Override
    public void collectCrumblingInstances(Consumer<@Nullable Instance> consumer) {
        consumer.accept(crank);
        consumer.accept(rod);
        consumer.accept(piston);
    }
}
