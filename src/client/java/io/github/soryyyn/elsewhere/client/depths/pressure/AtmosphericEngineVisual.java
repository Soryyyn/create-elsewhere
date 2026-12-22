package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.flywheel.api.instance.Instance;
import com.zurrtum.create.client.flywheel.api.visual.DynamicVisual;
import com.zurrtum.create.client.flywheel.api.visualization.VisualizationContext;
import com.zurrtum.create.client.flywheel.lib.instance.InstanceTypes;
import com.zurrtum.create.client.flywheel.lib.instance.TransformedInstance;
import com.zurrtum.create.client.flywheel.lib.model.Models;
import com.zurrtum.create.client.flywheel.lib.visual.AbstractBlockEntityVisual;
import com.zurrtum.create.client.flywheel.lib.visual.SimpleDynamicVisual;
import io.github.soryyyn.elsewhere.client.depths.pressure.AtmosphericEngineRig.Part;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlockEntity;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jspecify.annotations.Nullable;

/** The moving parts of an Atmospheric Engine where Flywheel draws them, set each frame as the renderer sets them. */
public class AtmosphericEngineVisual extends AbstractBlockEntityVisual<AtmosphericEngineBlockEntity> implements SimpleDynamicVisual {
    private final List<Part> parts;
    private final TransformedInstance[] instances;
    private final Direction facing;
    private final PoseStack stack = new PoseStack();
    private float lastAngle = Float.NaN;
    private boolean lastRunning;

    public AtmosphericEngineVisual(VisualizationContext context, AtmosphericEngineBlockEntity engine, float partialTick) {
        super(context, engine, partialTick);
        facing = blockState.getValue(BlockStateProperties.FACING);
        parts = AtmosphericEngineRig.parts(blockState);
        instances = parts.stream().map(part -> instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.chunkPartial(part.model()))
            .createInstance()).toArray(TransformedInstance[]::new);
        animate();
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        animate();
    }

    private void animate() {
        float angle = AtmosphericEngineRig.angle(blockEntity);
        boolean running = blockEntity.strength() > 0;
        if (angle == lastAngle && running == lastRunning)
            return;
        lastAngle = angle;
        lastRunning = running;
        BlockPos at = getVisualPosition();
        for (int i = 0; i < instances.length; i++) {
            stack.setIdentity();
            stack.translate(at.getX(), at.getY(), at.getZ());
            parts.get(i).place(stack, facing, angle);
            instances[i].setTransform(stack).setChanged();
            instances[i].setVisible(running || !parts.get(i).running());
        }
    }

    @Override
    public void updateLight(float partialTick) {
        relight(instances);
    }

    @Override
    protected void _delete() {
        for (TransformedInstance instance : instances)
            instance.delete();
    }

    @Override
    public void collectCrumblingInstances(Consumer<@Nullable Instance> consumer) {
        for (TransformedInstance instance : instances)
            consumer.accept(instance);
    }
}
