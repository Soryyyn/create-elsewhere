package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityVisual;
import com.zurrtum.create.client.content.kinetics.base.RotatingInstance;
import com.zurrtum.create.client.flywheel.api.instance.Instance;
import com.zurrtum.create.client.flywheel.api.visual.DynamicVisual;
import com.zurrtum.create.client.flywheel.api.visual.TickableVisual;
import com.zurrtum.create.client.flywheel.api.visualization.VisualizationContext;
import com.zurrtum.create.client.flywheel.lib.instance.InstanceTypes;
import com.zurrtum.create.client.flywheel.lib.instance.TransformedInstance;
import com.zurrtum.create.client.flywheel.lib.model.Models;
import com.zurrtum.create.client.flywheel.lib.visual.SimpleDynamicVisual;
import com.zurrtum.create.client.flywheel.lib.visual.SimpleTickableVisual;
import com.zurrtum.create.client.foundation.render.AllInstanceTypes;
import io.github.soryyyn.elsewhere.client.depths.pressure.AtmosphericEngineRig.Part;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlockEntity;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jspecify.annotations.Nullable;

/**
 * The moving parts of an Atmospheric Engine where Flywheel draws them. Its shaft is one of Create's rotating instances: those turn with
 * the world's time, which the server sets back when it lags, so a shaft turned by the client's ticks stands askew to the one joined to it.
 */
public class AtmosphericEngineVisual extends KineticBlockEntityVisual<AtmosphericEngineBlockEntity> implements SimpleDynamicVisual, SimpleTickableVisual {
    private static final List<Part> PARTS = AtmosphericEngineRig.PARTS.stream().filter(part -> !part.turns()).toList();
    private final RotatingInstance shaft;
    private final TransformedInstance[] instances;
    private final Direction facing;
    private final PoseStack stack = new PoseStack();
    private float lastPressed = Float.NaN;
    private boolean lastRunning;

    public AtmosphericEngineVisual(VisualizationContext context, AtmosphericEngineBlockEntity engine, float partialTick) {
        super(context, engine, partialTick);
        facing = blockState.getValue(BlockStateProperties.FACING);
        shaft = instancerProvider().instancer(AllInstanceTypes.ROTATING, Models.chunkPartial(AtmosphericEngineRig.SHAFT)).createInstance()
            .rotateToFace(Direction.UP, facing).setup(engine).setPosition(getVisualPosition());
        shaft.setChanged();
        instances = PARTS.stream().map(part -> instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.chunkPartial(part.model()))
            .createInstance()).toArray(TransformedInstance[]::new);
        animate();
    }

    @Override
    public void update(float partialTick) {
        shaft.setup(blockEntity).setChanged();
    }

    @Override
    public void tick(TickableVisual.Context context) {
        applyOverstressEffect(blockEntity, shaft);
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        if (blockEntity.strength() > 0)
            AtmosphericEngineRig.STREAKS.shows();
        animate();
    }

    private void animate() {
        float pressed = AtmosphericEngineRig.pressed(blockEntity);
        boolean running = blockEntity.strength() > 0;
        if (pressed == lastPressed && running == lastRunning)
            return;
        lastPressed = pressed;
        lastRunning = running;
        BlockPos at = getVisualPosition();
        for (int i = 0; i < instances.length; i++) {
            Part part = PARTS.get(i);
            stack.setIdentity();
            stack.translate(at.getX(), at.getY(), at.getZ());
            part.place(stack, facing, 0, pressed);
            instances[i].setTransform(stack).setChanged();
            instances[i].setVisible(running || !part.running());
        }
    }

    @Override
    public void updateLight(float partialTick) {
        relight(shaft);
        relight(instances);
    }

    @Override
    protected void _delete() {
        shaft.delete();
        for (TransformedInstance instance : instances)
            instance.delete();
    }

    @Override
    public void collectCrumblingInstances(Consumer<@Nullable Instance> consumer) {
        consumer.accept(shaft);
        for (TransformedInstance instance : instances)
            consumer.accept(instance);
    }
}
