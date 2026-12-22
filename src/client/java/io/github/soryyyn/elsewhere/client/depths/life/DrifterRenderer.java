package io.github.soryyyn.elsewhere.client.depths.life;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.life.DepthsLife;
import io.github.soryyyn.elsewhere.depths.life.Driftbell;
import io.github.soryyyn.elsewhere.depths.life.Drifter;
import io.github.soryyyn.elsewhere.depths.life.FalseLight;
import io.github.soryyyn.elsewhere.depths.life.Knell;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** One renderer for all that drifts in the void: a model, its texture, and a second one with what glows. */
public class DrifterRenderer<T extends Drifter> extends MobRenderer<T, DrifterRenderState, EntityModel<DrifterRenderState>> {
    private static final ModelLayerLocation DRIFTRAY = layer("driftray"), DRIFTBELL = layer("driftbell"), KNELL = layer("knell"), FALSE_LIGHT = layer("false_light");
    private final Identifier texture;
    private final float size;

    private DrifterRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer,
        Function<ModelPart, EntityModel<DrifterRenderState>> model, float size) {
        super(context, model.apply(context.bakeLayer(layer)), 0);
        this.size = size;
        String name = layer.model().getPath();
        texture = CreateElsewhere.asResource("textures/entity/" + name + ".png");
        RenderType glow = RenderTypes.eyes(CreateElsewhere.asResource("textures/entity/" + name + "_glow.png"));
        addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return glow;
            }

            @Override
            public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, DrifterRenderState state, float yRot, float xRot) {
                if (state.lit)
                    super.submit(poseStack, collector, light, state, yRot, xRot);
            }
        });
    }

    public static void register() {
        ModelLayerRegistry.registerModelLayer(DRIFTRAY, DriftrayModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(DRIFTBELL, DriftbellModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(KNELL, KnellModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(FALSE_LIGHT, FalseLightModel::createBodyLayer);
        EntityRenderers.register(DepthsLife.DRIFTRAY, context -> new DrifterRenderer<>(context, DRIFTRAY, DriftrayModel::new, 1.5F));
        EntityRenderers.register(DepthsLife.DRIFTBELL, context -> new DrifterRenderer<>(context, DRIFTBELL, DriftbellModel::new, 1));
        EntityRenderers.register(DepthsLife.KNELL, context -> new DrifterRenderer<>(context, KNELL, KnellModel::new, 2));
        EntityRenderers.register(DepthsLife.FALSE_LIGHT, context -> new DrifterRenderer<>(context, FALSE_LIGHT, FalseLightModel::new, 1));
    }

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(CreateElsewhere.asResource(name), "main");
    }

    @Override
    public DrifterRenderState createRenderState() {
        return new DrifterRenderState();
    }

    @Override
    public void extractRenderState(T entity, DrifterRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.phase = entity.getId() * 1.7F % Mth.TWO_PI;
        state.roll += (Mth.clamp(Mth.wrapDegrees(entity.yBodyRot - entity.yBodyRotO) * 12, -40, 40) - state.roll) * 0.1F;
        state.jaw = entity instanceof FalseLight light ? light.jaw(partialTicks) : 0;
        state.bite = entity instanceof FalseLight light && light.mood() == FalseLight.Mood.BITES ? state.jaw : 0;
        state.beat = entity instanceof Driftbell bell ? bell.sinceBeat(partialTicks) : 0;
        state.lit = !(entity instanceof FalseLight light) || light.isLit();
    }

    /** A False Light's lamp lights nothing but its own mouth, and only when it bites. Driftbells and Knells glow all through. */
    @Override
    protected int getBlockLightLevel(T entity, BlockPos pos) {
        boolean glows = entity instanceof Driftbell || entity instanceof FalseLight light && light.mood() == FalseLight.Mood.BITES;
        return glows ? 13 : super.getBlockLightLevel(entity, pos);
    }

    @Override
    protected AABB getBoundingBoxForCulling(T entity, float partialTicks) {
        AABB box = super.getBoundingBoxForCulling(entity, partialTicks);
        return entity instanceof Knell ? box.expandTowards(0, -Knell.ARMS * entity.getScale(), 0) : box;
    }

    @Override
    public Identifier getTextureLocation(DrifterRenderState state) {
        return texture;
    }

    @Override
    protected void scale(DrifterRenderState state, PoseStack poseStack) {
        poseStack.scale(size, size, size);
    }

    @Override
    protected void setupRotations(DrifterRenderState state, PoseStack poseStack, float bodyRot, float entityScale) {
        super.setupRotations(state, poseStack, bodyRot, entityScale);
        float middle = state.boundingBoxHeight / 2;
        poseStack.translate(0, middle, 0);
        poseStack.rotateDegrees(Axis.XP, -state.xRot);
        poseStack.rotateDegrees(Axis.ZP, state.roll);
        poseStack.translate(0, -middle, 0);
    }
}
