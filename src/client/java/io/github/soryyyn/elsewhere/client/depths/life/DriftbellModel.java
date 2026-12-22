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

public class DriftbellModel extends EntityModel<DrifterRenderState> {
    private static final float CLOSES = 5, OPENS = 22;
    private final ModelPart bell, heart;
    private final ModelPart[] hems = new ModelPart[4], limbs = new ModelPart[4], arms = new ModelPart[2];

    public DriftbellModel(ModelPart root) {
        super(root, RenderTypes::entityTranslucent);
        ModelPart body = root.getChild("body");
        bell = body.getChild("bell");
        heart = body.getChild("heart");
        for (int i = 0; i < 4; i++) {
            hems[i] = bell.getChild("hem" + i);
            limbs[i] = body.getChild("limb" + i);
        }
        for (int i = 0; i < 2; i++)
            arms[i] = body.getChild("arm" + i);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0, 4, 0));
        PartDefinition bell = body.addOrReplaceChild("bell", CubeListBuilder.create().texOffs(0, 0).addBox(-6, -5, -6, 12, 5, 12)
            .texOffs(0, 17).addBox(-5, -9, -5, 10, 4, 10).texOffs(0, 31).addBox(-3, -11, -3, 6, 2, 6), PartPose.ZERO);
        body.addOrReplaceChild("heart", CubeListBuilder.create().texOffs(24, 31).addBox(-2.5F, -2.5F, -2.5F, 5, 5, 5), PartPose.offset(0, -4, 0));
        for (int i = 0; i < 4; i++) {
            float turn = i * Mth.HALF_PI, corner = turn + Mth.PI / 4;
            bell.addOrReplaceChild("hem" + i, CubeListBuilder.create().texOffs(0, 41).addBox(-7, 0, 0, 14, 3, 0),
                PartPose.offsetAndRotation(-Mth.sin(turn) * 6, 0, -Mth.cos(turn) * 6, 0, turn, 0));
            body.addOrReplaceChild("limb" + i, CubeListBuilder.create().texOffs(48, 0).addBox(-1.5F, 0, 0, 3, 12, 0),
                    PartPose.offsetAndRotation(-Mth.sin(corner) * 6, 0, -Mth.cos(corner) * 6, 0, corner, 0))
                .addOrReplaceChild("tip", CubeListBuilder.create().texOffs(48, 12).addBox(-1.5F, 0, 0, 3, 12, 0), PartPose.offset(0, 12, 0));
        }
        for (int i = 0; i < 2; i++)
            body.addOrReplaceChild("arm" + i, CubeListBuilder.create().texOffs(48, 24).addBox(-2.5F, 0, 0, 5, 9, 0), PartPose.offsetAndRotation(0, -2, 0, 0, i * Mth.HALF_PI, 0))
                .addOrReplaceChild("tip", CubeListBuilder.create().texOffs(48, 33).addBox(-2.5F, 0, 0, 5, 9, 0), PartPose.offset(0, 9, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(DrifterRenderState state) {
        super.setupAnim(state);
        float closed = closed(state.beat, CLOSES, OPENS), late = closed(state.beat - 3, CLOSES, OPENS), last = closed(state.beat - 7, CLOSES, OPENS);
        bell.xScale = bell.zScale = 1.04F - 0.24F * closed;
        bell.yScale = 0.97F + 0.2F * closed;
        heart.xScale = heart.yScale = heart.zScale = 0.9F + 0.35F * late;
        for (int i = 0; i < 4; i++) {
            float sway = state.ageInTicks * 0.06F + state.phase + i * 1.9F;
            hems[i].xRot = -0.55F + 0.85F * closed;
            limbs[i].xRot = -0.3F + 0.45F * late + Mth.sin(sway) * 0.07F;
            limbs[i].zRot = Mth.cos(sway * 0.8F) * 0.08F;
            limbs[i].getChild("tip").xRot = -0.25F + 0.65F * last + Mth.sin(sway - 0.9F) * 0.14F;
        }
        for (int i = 0; i < 2; i++) {
            float sway = state.ageInTicks * 0.05F + state.phase + i * 2.4F;
            arms[i].yScale = 1 + 0.18F * late;
            arms[i].xRot = Mth.sin(sway) * 0.08F;
            arms[i].getChild("tip").xRot = Mth.sin(sway - 1) * 0.16F;
        }
    }

    /** How far the bell is closed so many ticks after a beat, from 0 to 1. */
    static float closed(float sinceBeat, float closes, float opens) {
        return sinceBeat < closes ? Mth.smoothstep(Mth.clamp(sinceBeat / closes, 0, 1)) : 1 - Mth.smoothstep(Mth.clamp((sinceBeat - closes) / opens, 0, 1));
    }
}
