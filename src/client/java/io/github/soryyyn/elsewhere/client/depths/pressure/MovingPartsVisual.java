package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.flywheel.api.instance.Instance;
import com.zurrtum.create.client.flywheel.api.instance.Instancer;
import com.zurrtum.create.client.flywheel.api.visual.DynamicVisual;
import com.zurrtum.create.client.flywheel.api.visual.ShaderLightVisual;
import com.zurrtum.create.client.flywheel.api.visualization.VisualizationContext;
import com.zurrtum.create.client.flywheel.lib.instance.InstanceTypes;
import com.zurrtum.create.client.flywheel.lib.instance.TransformedInstance;
import com.zurrtum.create.client.flywheel.lib.model.Models;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.flywheel.lib.transform.Affine;
import com.zurrtum.create.client.flywheel.lib.visual.AbstractBlockEntityVisual;
import com.zurrtum.create.client.flywheel.lib.visual.SimpleDynamicVisual;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

/** A machine's {@link MovingParts} on the graphics card: only a part that has moved since the last frame is sent there again. */
final class MovingPartsVisual<T extends BlockEntity> extends AbstractBlockEntityVisual<T> implements SimpleDynamicVisual, ShaderLightVisual, MovingParts.Stage {
    private final MovingParts<? super T> parts;
    private final List<Part> placed = new ArrayList<>();
    private final Matrix4f before = new Matrix4f();
    /** Flywheel gives a contraption's blocks the camera as if they stood still, so there it says nothing about what is in view. */
    private final boolean still;
    private int next, lowX, lowY, lowZ, highX, highY, highZ;
    private boolean reaches;

    MovingPartsVisual(VisualizationContext context, T machine, float partialTick, MovingParts<? super T> parts) {
        super(context, machine, partialTick);
        this.parts = parts;
        still = level instanceof ClientLevel;
        place(partialTick);
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        if (!still || isVisible(context.frustum()) && !doDistanceLimitThisFrame(context))
            place(context.partialTick());
    }

    private void place(float partialTick) {
        next = 0;
        parts.place(blockEntity, partialTick, this);
        finish();
        while (placed.size() > next)
            placed.removeLast().instance.delete();
        if (reaches && lightSections != null)
            setSectionCollector(lightSections);
        reaches = false;
    }

    @Override
    public Affine<?> part(PartialModel model, int x, int y, int z) {
        finish();
        if (next == placed.size())
            placed.add(new Part(model, instancer(model).createInstance()));
        Part part = placed.get(next++);
        if (part.model != model) {
            instancer(model).stealInstance(part.instance);
            part.model = model;
        }
        before.set(part.instance.pose);
        if (!part.lit || part.x != x || part.y != y || part.z != z) {
            part.x = x;
            part.y = y;
            part.z = z;
            reach(x, y, z);
            light(part);
        }
        return part.instance.setIdentityTransform().translate(visualPos);
    }

    private Instancer<TransformedInstance> instancer(PartialModel model) {
        return instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.chunkPartial(model));
    }

    private void finish() {
        if (next == 0)
            return;
        TransformedInstance last = placed.get(next - 1).instance;
        if (!last.pose.equals(before))
            last.setChanged();
    }

    /** On a contraption, which has no light sections, Flywheel lights the parts. */
    private void light(Part part) {
        if (lightSections == null)
            return;
        part.lit = true;
        relight(MovingParts.lit(level, pos, pos.offset(part.x, part.y, part.z)), part.instance);
    }

    private void reach(int x, int y, int z) {
        reaches |= x < lowX || y < lowY || z < lowZ || x > highX || y > highY || z > highZ;
        lowX = Math.min(lowX, x);
        lowY = Math.min(lowY, y);
        lowZ = Math.min(lowZ, z);
        highX = Math.max(highX, x);
        highY = Math.max(highY, y);
        highZ = Math.max(highZ, z);
    }

    @Override
    public void setSectionCollector(SectionCollector collector) {
        setSectionCollector(collector, lowX, lowY, lowZ, highX, highY, highZ);
    }

    @Override
    public boolean isVisible(FrustumIntersection frustum) {
        return frustum.testAab(visualPos.getX() + lowX, visualPos.getY() + lowY, visualPos.getZ() + lowZ, visualPos.getX() + highX + 1,
            visualPos.getY() + highY + 1, visualPos.getZ() + highZ + 1);
    }

    @Override
    public void updateLight(float partialTick) {
        placed.forEach(this::light);
    }

    @Override
    public void collectCrumblingInstances(Consumer<@Nullable Instance> consumer) {
        for (Part part : placed)
            consumer.accept(part.instance);
    }

    @Override
    protected void _delete() {
        for (Part part : placed)
            part.instance.delete();
    }

    private static final class Part {
        private final TransformedInstance instance;
        private PartialModel model;
        private int x, y, z;
        private boolean lit;

        private Part(PartialModel model, TransformedInstance instance) {
            this.model = model;
            this.instance = instance;
        }
    }
}
