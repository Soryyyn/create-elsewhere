package io.github.soryyyn.elsewhere.client.depths.life;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;

public class KnellModel extends EntityModel<DrifterRenderState> {
    private static final int HEMS = 4, LIMBS = 8, JOINTS = 4, ARMS = 4, FRILLS = 3;
    private static final float CLOSES = 10, OPENS = 46;
    private final ModelPart bell, rings;
    private final ModelPart[] hems = new ModelPart[HEMS];
    private final ModelPart[][] limbs, arms;

    public KnellModel(ModelPart root) {
        super(root, RenderTypes::entityTranslucent);
        ModelPart body = root.getChild("body");
        bell = body.getChild("bell");
        rings = body.getChild("rings");
        for (int i = 0; i < HEMS; i++)
            hems[i] = bell.getChild("hem" + i);
        limbs = chains(body, "limb", LIMBS, JOINTS);
        arms = chains(body, "arm", ARMS, FRILLS);
    }

    private static ModelPart[][] chains(ModelPart body, String name, int count, int joints) {
        ModelPart[][] chains = new ModelPart[count][joints];
        for (int i = 0; i < count; i++)
            for (int joint = 0; joint < joints; joint++)
                chains[i][joint] = joint == 0 ? body.getChild(name + i) : chains[i][joint - 1].getChild("next");
        return chains;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0, 24, 0));
        PartDefinition bell = body.addOrReplaceChild("bell", CubeListBuilder.create().texOffs(0, 0).addBox(-20, -10, -20, 40, 10, 40)
            .texOffs(0, 50).addBox(-17, -18, -17, 34, 8, 34).texOffs(0, 92).addBox(-11, -23, -11, 22, 5, 22)
            .texOffs(88, 92).addBox(-5, -25, -5, 10, 2, 10), PartPose.ZERO);
        CubeListBuilder four = CubeListBuilder.create();
        for (int i = 0; i < 4; i++)
            four.texOffs(136, 50).addBox(i % 2 == 0 ? -12 : 2, 0, i < 2 ? -12 : 2, 10, 3, 10);
        body.addOrReplaceChild("rings", four, PartPose.offset(0, -13, 0));
        for (int i = 0; i < HEMS; i++) {
            float turn = i * Mth.HALF_PI;
            bell.addOrReplaceChild("hem" + i, CubeListBuilder.create().texOffs(0, 119).addBox(-22, 0, 0, 44, 8, 0),
                PartPose.offsetAndRotation(-Mth.sin(turn) * 20, 0, -Mth.cos(turn) * 20, 0, turn, 0));
        }
        for (int i = 0; i < LIMBS; i++) {
            float turn = i * Mth.PI / 4, out = i % 2 == 0 ? 18 : 24;
            PartDefinition limb = body;
            for (int joint = 0; joint < JOINTS; joint++)
                limb = limb.addOrReplaceChild(joint == 0 ? "limb" + i : "next", CubeListBuilder.create().texOffs(160 + joint * 8, 0).addBox(-1, 0, -1, 2, 24, 2),
                    joint == 0 ? PartPose.offsetAndRotation(-Mth.sin(turn) * out, 0, -Mth.cos(turn) * out, 0, turn, 0) : PartPose.offset(0, 24, 0));
        }
        for (int i = 0; i < ARMS; i++) {
            float turn = i * Mth.HALF_PI + Mth.PI / 4;
            PartDefinition arm = body;
            for (int joint = 0; joint < FRILLS; joint++)
                arm = arm.addOrReplaceChild(joint == 0 ? "arm" + i : "next", CubeListBuilder.create().texOffs(192, joint * 22).addBox(-6, 0, 0, 12, 22, 0),
                    joint == 0 ? PartPose.offsetAndRotation(-Mth.sin(turn) * 5, -6, -Mth.cos(turn) * 5, 0, turn, 0) : PartPose.offset(0, 22, 0));
        }
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    public void setupAnim(DrifterRenderState state) {
        super.setupAnim(state);
        float closed = closed(state.beat), late = closed(state.beat - 5);
        bell.xScale = bell.zScale = 1.03F - 0.19F * closed;
        bell.yScale = 0.97F + 0.17F * closed;
        rings.xScale = rings.yScale = rings.zScale = 0.95F + 0.12F * late;
        for (ModelPart hem : hems)
            hem.xRot = -0.5F + 0.8F * closed;
        for (int i = 0; i < LIMBS; i++)
            for (int joint = 0; joint < JOINTS; joint++) {
                float sway = state.ageInTicks * 0.035F + state.phase + i * 1.9F - joint * 0.8F;
                limbs[i][joint].xRot = (joint == 0 ? -0.22F : 0.04F) + 0.24F * closed(state.beat - 4 - joint * 6) + Mth.sin(sway) * 0.07F;
                limbs[i][joint].zRot = Mth.cos(sway * 0.8F) * 0.06F;
            }
        for (int i = 0; i < ARMS; i++)
            for (int joint = 0; joint < FRILLS; joint++) {
                float sway = state.ageInTicks * 0.03F + state.phase + i * 2.4F - joint * 0.9F;
                arms[i][joint].xRot = 0.1F * closed(state.beat - 6 - joint * 7) + Mth.sin(sway) * 0.09F;
                arms[i][joint].zRot = Mth.cos(sway * 0.7F) * 0.05F;
            }
    }

    private static float closed(float sinceBeat) {
        return DriftbellModel.closed(sinceBeat, CLOSES, OPENS);
    }
}
