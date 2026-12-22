package io.github.soryyyn.elsewhere.client.depths.life;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class DriftrayModel extends EntityModel<DrifterRenderState> {
    private final ModelPart left, leftTip, right, rightTip, tail, tailTip;

    public DriftrayModel(ModelPart root) {
        super(root);
        ModelPart body = root.getChild("body");
        left = body.getChild("left");
        leftTip = left.getChild("tip");
        right = body.getChild("right");
        rightTip = right.getChild("tip");
        tail = body.getChild("tail");
        tailTip = tail.getChild("tip");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body",
            CubeListBuilder.create().texOffs(0, 0).addBox(-4, -2, -8, 8, 4, 15)
                .texOffs(0, 0).addBox(-4, -1, -12, 1, 2, 4).texOffs(0, 0).mirror().addBox(3, -1, -12, 1, 2, 4),
            PartPose.offset(0, 19, 0));
        for (int side = -1; side <= 1; side += 2) {
            CubeListBuilder wing = CubeListBuilder.create().texOffs(0, 19).mirror(side < 0);
            CubeListBuilder tip = CubeListBuilder.create().texOffs(0, 32).mirror(side < 0);
            body.addOrReplaceChild(side > 0 ? "left" : "right", wing.addBox(side > 0 ? -1 : -9, -1, -7, 10, 2, 11), PartPose.offsetAndRotation(side * 4, 0, 0, 0, -side * 0.22F, 0))
                .addOrReplaceChild("tip", tip.addBox(side > 0 ? 0 : -11, -0.5F, -5, 11, 1, 7), PartPose.offsetAndRotation(side * 8, 0, 0, 0, -side * 0.3F, 0));
        }
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 40).addBox(-1, -1, 0, 2, 2, 12), PartPose.offset(0, 0, 7))
            .addOrReplaceChild("tip", CubeListBuilder.create().texOffs(28, 40).addBox(-0.5F, -0.5F, 0, 1, 1, 12)
                .texOffs(46, 0).addBox(-2, -2, 12, 4, 4, 4), PartPose.offset(0, 0, 12));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(DrifterRenderState state) {
        super.setupAnim(state);
        float flap = state.ageInTicks * 0.11F + state.phase;
        left.zRot = -Mth.sin(flap) * 0.38F - 0.04F;
        leftTip.zRot = -Mth.sin(flap - 0.9F) * 0.5F;
        right.zRot = -left.zRot;
        rightTip.zRot = -leftTip.zRot;
        tail.xRot = Mth.sin(flap - 1.2F) * 0.1F;
        tailTip.xRot = Mth.sin(flap - 2.1F) * 0.16F;
        tail.yRot = Mth.sin(flap * 0.5F) * 0.12F;
        tailTip.yRot = Mth.sin(flap * 0.5F - 0.8F) * 0.2F;
    }
}
