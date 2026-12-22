package io.github.soryyyn.elsewhere.client.depths.life;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Its lamp is as big as an Umbrite Lamp, on the same chain. */
public class FalseLightModel extends EntityModel<DrifterRenderState> {
    private final ModelPart body, jaw, tail, fin, left, right, rod, line;

    public FalseLightModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        jaw = body.getChild("jaw");
        tail = body.getChild("tail");
        fin = tail.getChild("fin");
        left = body.getChild("left");
        right = body.getChild("right");
        rod = body.getChild("rod");
        line = rod.getChild("bow").getChild("end").getChild("line");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
            .texOffs(0, 0).addBox(-13, -12, -8, 26, 22, 24)
            .texOffs(0, 46).addBox(-12, -10, -24, 24, 9, 16)
            .texOffs(100, 0).addBox(-11.5F, -1, -23.5F, 23, 7, 0).texOffs(100, 8).addBox(-11.5F, -1, -23.5F, 0, 7, 15)
            .texOffs(100, 8).addBox(11.5F, -1, -23.5F, 0, 7, 15)
            .texOffs(150, 96).addBox(-10, -10, 16, 20, 18, 8)
            .texOffs(180, 40).addBox(0, -20, -4, 0, 8, 20), PartPose.offset(0, 8, 0));
        body.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(0, 71).addBox(-12.5F, 0, -19, 25, 5, 20)
            .texOffs(100, 30).addBox(-12, -7, -18.5F, 24, 7, 0).texOffs(100, 38).addBox(-12, -7, -18.5F, 0, 7, 17)
            .texOffs(100, 38).addBox(12, -7, -18.5F, 0, 7, 17), PartPose.offset(0, 5, -7));
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 96).addBox(-7, -7, 0, 14, 14, 14), PartPose.offset(0, -1, 23))
            .addOrReplaceChild("fin", CubeListBuilder.create().texOffs(58, 88).addBox(-0.5F, -13, 0, 1, 24, 16), PartPose.offset(0, 0, 13));
        body.addOrReplaceChild("left", CubeListBuilder.create().texOffs(94, 96).addBox(0, -6, 0, 1, 12, 15), PartPose.offset(13, 2, 2));
        body.addOrReplaceChild("right", CubeListBuilder.create().texOffs(94, 96).mirror().addBox(-1, -6, 0, 1, 12, 15), PartPose.offset(-13, 2, 2));
        body.addOrReplaceChild("rod", CubeListBuilder.create().texOffs(128, 64).addBox(-1.5F, -14, -1.5F, 3, 15, 3), PartPose.offset(0, -10, -8))
            .addOrReplaceChild("bow", CubeListBuilder.create().texOffs(142, 64).addBox(-1, -1, -13, 2, 2, 14),
                PartPose.offsetAndRotation(0, -13, 0, -0.75F, 0, 0))
            .addOrReplaceChild("end", CubeListBuilder.create().texOffs(176, 64).addBox(-1, -1, -12, 2, 2, 12),
                PartPose.offsetAndRotation(0, 0, -12, 0.85F, 0, 0))
            .addOrReplaceChild("line", CubeListBuilder.create().texOffs(128, 86).addBox(-1.5F, 0, 0, 3, 10, 0)
                .texOffs(134, 83).addBox(0, 0, -1.5F, 0, 10, 3).texOffs(192, 0).addBox(-8, 10, -8, 16, 16, 16), PartPose.offset(0, 0, -11));
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    public void setupAnim(DrifterRenderState state) {
        super.setupAnim(state);
        float slow = state.ageInTicks * 0.06F + state.phase;
        body.y += Mth.sin(slow) * 1.2F;
        jaw.xRot = 0.06F + state.jaw * 0.75F + state.bite * 0.3F + Mth.sin(slow * 1.3F) * 0.02F;
        tail.yRot = Mth.sin(slow * 1.4F) * 0.22F;
        fin.yRot = Mth.sin(slow * 1.4F - 0.9F) * 0.4F;
        left.yRot = 0.7F + Mth.sin(slow * 1.8F) * 0.25F;
        right.yRot = -left.yRot;
        rod.xRot = 0.25F + Mth.sin(slow * 0.7F) * 0.05F - state.jaw * 0.12F - state.bite * 0.85F;
        line.xRot = -rod.xRot - 0.1F + Mth.sin(slow * 0.9F) * 0.1F;
        line.zRot = Mth.sin(slow * 0.8F + 1) * 0.09F;
    }
}
