package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer;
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
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jspecify.annotations.Nullable;

/** The moving parts of an Atmospheric Engine where Flywheel draws them, set each frame as the renderer sets them. */
public class AtmosphericEngineVisual extends AbstractBlockEntityVisual<AtmosphericEngineBlockEntity> implements SimpleDynamicVisual {
    private final TransformedInstance[] instances;
    private final Direction facing;
    private final PoseStack stack = new PoseStack();
    private float lastAngle = Float.NaN;
    private boolean lastRunning;
    private int lastTint;

    public AtmosphericEngineVisual(VisualizationContext context, AtmosphericEngineBlockEntity engine, float partialTick) {
        super(context, engine, partialTick);
        facing = blockState.getValue(BlockStateProperties.FACING);
        instances = AtmosphericEngineRig.PARTS.stream().map(part -> instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.chunkPartial(part.model()))
            .createInstance()).toArray(TransformedInstance[]::new);
        animate();
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        if (blockEntity.strength() > 0)
            AtmosphericEngineRig.STREAKS.shows();
        animate();
    }

    private void animate() {
        float angle = AtmosphericEngineRig.angle(blockEntity);
        boolean running = blockEntity.strength() > 0;
        int tint = KineticBlockEntityRenderer.getTintColor(blockEntity);
        if (angle == lastAngle && running == lastRunning && tint == lastTint)
            return;
        lastAngle = angle;
        lastRunning = running;
        lastTint = tint;
        float pressed = AtmosphericEngineRig.pressed(blockEntity);
        BlockPos at = getVisualPosition();
        for (int i = 0; i < instances.length; i++) {
            Part part = AtmosphericEngineRig.PARTS.get(i);
            stack.setIdentity();
            stack.translate(at.getX(), at.getY(), at.getZ());
            part.place(stack, facing, angle, pressed);
            if (part.turns())
                instances[i].colorArgb(tint);
            instances[i].setTransform(stack).setChanged();
            instances[i].setVisible(running || !part.running());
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
