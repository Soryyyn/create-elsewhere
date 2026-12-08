package io.github.soryyyn.sticky.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.serialization.MapCodec;
import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.bee.CagedBeeItem;
import java.util.function.Consumer;
import net.minecraft.client.model.animal.bee.AdultBeeModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.BeeRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * The bee inside a Caged Bee: the vanilla bee model, small, in the middle of the cage (models/item/bee_cage.json),
 * resting with its wings folded back and buzzing them a little, in its variant's colours and glow.
 */
public class CagedBeeSpecialRenderer implements SpecialModelRenderer<BeeVariant> {
    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/entity/bee/bee.png");
    /** Model pixels of the bee to the cage's: the bee (15 pixels with stinger and feelers) fills the 10 long chamber. */
    private static final float SCALE = 0.58F;
    /** The middle of the bee's body, in its model's pixels from the top. */
    private static final float BODY_MIDDLE = 18.5F;

    private final AdultBeeModel model;
    private final BeeRenderState state = new BeeRenderState();

    public CagedBeeSpecialRenderer(AdultBeeModel model) {
        this.model = model;
        state.isOnGround = true;
        state.hasStinger = true;
    }

    @Override
    public @Nullable BeeVariant extractArgument(ItemStack stack) {
        return CagedBeeItem.variant(stack);
    }

    @Override
    public void submit(@Nullable BeeVariant variant, PoseStack poseStack, SubmitNodeCollector collector, int light,
        int overlay, boolean foil, int outlineColor) {
        BeeVariantTextures.Textures textures = BeeVariantTextures.get(TEXTURE,
            variant == null ? BeeVariant.COMMON : variant);
        float time = (Util.getMillis() % 100_000L) / 50F;
        pose(time);
        poseStack.pushPose();
        place(poseStack, time);
        collector.submitModel(model, state, poseStack, model.renderType(textures.texture()), light, overlay,
            outlineColor);
        if (textures.glow() != null)
            collector.order(1).submitModel(model, state, poseStack, RenderTypes.eyes(textures.glow()), light, overlay,
                outlineColor);
        poseStack.popPose();
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        PoseStack poseStack = new PoseStack();
        pose(0);
        place(poseStack, 0);
        model.root().getExtentsForGui(poseStack, output);
    }

    /** Into the cage's middle, lying along it, model pixels the right way up, gently bobbing. */
    private static void place(PoseStack poseStack, float time) {
        poseStack.translate(0.5F, 0.5F + (float) Math.sin(time * 0.12F) * 0.008F, 0.5F);
        poseStack.rotateDegrees(Axis.YP, 90);
        poseStack.scale(-SCALE, -SCALE, SCALE);
        poseStack.translate(0, -BODY_MIDDLE / 16F, 0);
    }

    /** Resting: the vanilla pose on the ground, wings folded back along the body with a little flutter. */
    private void pose(float time) {
        state.ageInTicks = time;
        model.setupAnim(state);
        ModelPart bone = model.root().hasChild("bone") ? model.root().getChild("bone") : null;
        if (bone == null || !bone.hasChild("right_wing") || !bone.hasChild("left_wing"))
            return;
        float flutter = (float) Math.sin(time * 1.3F) * 0.12F;
        ModelPart right = bone.getChild("right_wing");
        ModelPart left = bone.getChild("left_wing");
        right.yRot = 1.05F;
        left.yRot = -1.05F;
        right.zRot = 0.18F + flutter;
        left.zRot = -0.18F - flutter;
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked<BeeVariant> {
        public static final MapCodec<Unbaked> MAP_CODEC = MapCodec.unit(new Unbaked());

        @Override
        public SpecialModelRenderer<BeeVariant> bake(BakingContext context) {
            return new CagedBeeSpecialRenderer(new AdultBeeModel(context.entityModelSet().bakeLayer(ModelLayers.BEE)));
        }

        @Override
        public MapCodec<Unbaked> type() {
            return MAP_CODEC;
        }
    }
}
