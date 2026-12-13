package io.github.soryyyn.sticky.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import io.github.soryyyn.sticky.CreateSticky;

/**
 * The Wax Drone: a riveted brass frame over a cream wax belly (its fuel tank), a head with two dark lenses, a wind-up
 * key on its back that turns while it flies, two pairs of glass wings and two claws under the belly that hold the
 * package and open to let it go. About half a vanilla bee. Its texture is
 * {@code textures/entity/wax_drone/wax_drone.png} (32x32, drawn by {@code tools/drone_textures.py}), recoloured per coat
 * by {@link WaxDroneTextures}.
 */
public class WaxDroneModel extends EntityModel<WaxDroneRenderer.State> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(CreateSticky.asResource("wax_drone"), "main");
    /** How far the claws lean in round a package, and out when they hold nothing (radians). */
    private static final float CLAWS_SHUT = 0.18f, CLAWS_OPEN = -0.55f;

    private final ModelPart bone;
    private final ModelPart key;
    private final ModelPart rightWing, leftWing, rightBackWing, leftBackWing;
    private final ModelPart rightClaw, leftClaw;

    public WaxDroneModel(ModelPart root) {
        super(root, RenderTypes::entityTranslucent);
        bone = root.getChild("bone");
        ModelPart body = bone.getChild("body");
        key = body.getChild("key");
        rightWing = bone.getChild("right_wing");
        leftWing = bone.getChild("left_wing");
        rightBackWing = bone.getChild("right_back_wing");
        leftBackWing = bone.getChild("left_back_wing");
        rightClaw = bone.getChild("right_claw");
        leftClaw = bone.getChild("left_claw");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition bone = root.addOrReplaceChild("bone", CubeListBuilder.create(), PartPose.offset(0, 18.5f, 0));
        // the brass frame, the wax belly under it and the head in front
        PartDefinition body = bone.addOrReplaceChild("body", CubeListBuilder.create()
            .texOffs(0, 0).addBox(-2.5f, -2.5f, -3, 5, 3, 6)
            .texOffs(0, 9).addBox(-2, 0, -2.5f, 4, 3, 5)
            .texOffs(0, 17).addBox(-2, -2, -5, 4, 3, 2), PartPose.ZERO);
        body.addOrReplaceChild("right_antenna", CubeListBuilder.create().texOffs(12, 17)
            .addBox(-1.5f, -4, -4.5f, 1, 2, 1), PartPose.ZERO);
        body.addOrReplaceChild("left_antenna", CubeListBuilder.create().texOffs(16, 17)
            .addBox(0.5f, -4, -4.5f, 1, 2, 1), PartPose.ZERO);
        // the wind-up key: a stem in the frame's back half, a flat bow on it, turning about the stem
        body.addOrReplaceChild("key", CubeListBuilder.create()
            .texOffs(20, 17).addBox(-0.5f, -2, -0.5f, 1, 2, 1)
            .texOffs(22, 0).addBox(-2, -5, 0, 4, 3, 0, new CubeDeformation(0.001f)), PartPose.offset(0, -2.5f, 1.5f));
        // glass wings, two pairs, from the frame's top edges
        CubeDeformation thin = new CubeDeformation(0.001f);
        bone.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(0, 22).addBox(-5, 0, 0, 5, 0, 3, thin),
            PartPose.offsetAndRotation(-2, -2.5f, -2.5f, 0, -0.26f, 0));
        bone.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 22).mirror()
            .addBox(0, 0, 0, 5, 0, 3, thin), PartPose.offsetAndRotation(2, -2.5f, -2.5f, 0, 0.26f, 0));
        bone.addOrReplaceChild("right_back_wing", CubeListBuilder.create().texOffs(16, 22)
            .addBox(-4, 0, 0, 4, 0, 3, thin), PartPose.offsetAndRotation(-2, -2.5f, 0.5f, 0, 0.2f, 0));
        bone.addOrReplaceChild("left_back_wing", CubeListBuilder.create().texOffs(16, 22).mirror()
            .addBox(0, 0, 0, 4, 0, 3, thin), PartPose.offsetAndRotation(2, -2.5f, 0.5f, 0, -0.2f, 0));
        // two claws hanging from the belly's sides, hooked in under it
        bone.addOrReplaceChild("right_claw", CubeListBuilder.create().texOffs(18, 9).addBox(-1, 0, -1, 1, 3, 2),
            PartPose.offset(-1.5f, 2.5f, 0));
        bone.addOrReplaceChild("left_claw", CubeListBuilder.create().texOffs(18, 9).mirror().addBox(0, 0, -1, 1, 3, 2),
            PartPose.offset(1.5f, 2.5f, 0));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public void setupAnim(WaxDroneRenderer.State state) {
        super.setupAnim(state);
        float age = state.ageInTicks;
        // wings a blur, the back pair a beat behind; still when it sits in its port
        float beat = state.docked ? 0 : Mth.cos(age * 120 * Mth.DEG_TO_RAD) * Mth.PI * 0.15f;
        float back = state.docked ? 0 : Mth.cos(age * 120 * Mth.DEG_TO_RAD + 1.2f) * Mth.PI * 0.15f;
        rightWing.zRot = beat;
        leftWing.zRot = -beat;
        rightBackWing.zRot = back;
        leftBackWing.zRot = -back;
        if (state.docked) {
            // folded back along the frame
            rightWing.yRot = rightBackWing.yRot = -1.2f;
            leftWing.yRot = leftBackWing.yRot = 1.2f;
        }
        // the key unwinds as it flies, faster the faster it goes
        key.yRot = state.docked ? 0 : state.keyTurn;
        float claws = Mth.lerp(state.clawsShut, CLAWS_OPEN, CLAWS_SHUT);
        rightClaw.zRot = -claws;
        leftClaw.zRot = claws;
        // a slow bob while it flies
        if (!state.docked)
            bone.y += Mth.cos(age * 0.18f) * 0.6f;
    }
}
