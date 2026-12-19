package io.github.soryyyn.elsewhere.client.end;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Four stones on top of each other. Lifted, the upper three float over a light with pebbles round it; settled, they lie on
 * each other and hide it. It walks like a heavy stone is walked: from edge to edge.
 */
public class CairnModel extends EntityModel<CairnRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(CreateElsewhere.asResource("cairn"), "main");
    private static final int PEBBLES = 3;

    private final ModelPart base, light, middle, upper, cap;
    private final ModelPart[] pebbles = new ModelPart[PEBBLES];

    public CairnModel(ModelPart root) {
        super(root);
        base = root.getChild("base");
        light = root.getChild("light");
        middle = root.getChild("middle");
        upper = root.getChild("upper");
        cap = root.getChild("cap");
        for (int i = 0; i < PEBBLES; i++)
            pebbles[i] = root.getChild("pebble" + i);
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 0).addBox(-6, -5, -5.5F, 12, 5, 11), PartPose.offset(0, 24, 0));
        root.addOrReplaceChild("middle", CubeListBuilder.create().texOffs(0, 16).addBox(-4.5F, -4, -4.5F, 9, 4, 9),
            PartPose.offsetAndRotation(0.5F, 19, 0.3F, 0, 0.35F, 0));
        root.addOrReplaceChild("upper", CubeListBuilder.create().texOffs(0, 29).addBox(-3.5F, -4, -3, 7, 4, 6),
            PartPose.offsetAndRotation(-0.6F, 15, 0, 0, -0.25F, 0));
        root.addOrReplaceChild("cap", CubeListBuilder.create().texOffs(26, 29).addBox(-2.5F, -3, -2, 5, 3, 4),
            PartPose.offsetAndRotation(0.3F, 11, 0.2F, 0, 0.15F, 0));
        root.addOrReplaceChild("light", CubeListBuilder.create().texOffs(36, 16).addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3),
            PartPose.offset(0, 17.5F, 0));
        for (int i = 0; i < PEBBLES; i++)
            root.addOrReplaceChild("pebble" + i, CubeListBuilder.create().texOffs(46, 0).addBox(-1, -1, -1, 2, 2, 2),
                PartPose.offset(0, 17.5F, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(CairnRenderState state) {
        super.setupAnim(state);
        float time = state.ageInTicks, lift = (float) Mth.smoothstep(state.lift), step = state.walkAnimationPos * 0.9F,
            walking = Math.min(1, state.walkAnimationSpeed * 2);
        base.zRot = Mth.cos(step) * 0.2F * walking;
        base.y -= Math.abs(Mth.cos(step)) * 1.2F * walking;
        base.yRot = Mth.sin(step) * 0.15F * walking;

        light.visible = lift > 0.05F;
        light.yRot = time * 0.08F;
        light.xRot = time * 0.05F;
        float pulse = lift * (1 + 0.1F * Mth.sin(time * 0.15F));
        light.xScale = light.yScale = light.zScale = pulse;
        light.y -= 1.2F * lift;

        ModelPart[] stones = {middle, upper, cap};
        for (int i = 0; i < stones.length; i++) {
            ModelPart stone = stones[i];
            stone.y -= lift * (5.5F + i * 1.5F + 0.5F * Mth.sin(time * 0.09F + i * 1.7F));
            stone.zRot += lift * 0.06F * Mth.sin(time * 0.07F + i * 2) + base.zRot * -0.5F;
            stone.yRot += lift * 0.12F * Mth.sin(time * 0.05F + i * 2.4F);
        }
        cap.yRot += state.yRot * Mth.DEG_TO_RAD * lift;
        cap.xRot += state.xRot * Mth.DEG_TO_RAD * lift * 0.5F;
        for (int i = 0; i < PEBBLES; i++) {
            float turn = time * 0.11F + i * Mth.TWO_PI / PEBBLES;
            pebbles[i].visible = light.visible;
            pebbles[i].x = Mth.cos(turn) * 5.2F * lift;
            pebbles[i].z = Mth.sin(turn) * 5.2F * lift;
            pebbles[i].y -= lift * (1.2F + Mth.sin(time * 0.13F + i * 2));
            pebbles[i].yRot = turn;
        }
        if (state.deathTime > 0)
            comeApart(Math.min(1, state.deathTime / 20));
    }

    /** Dead, its stones let go of each other. */
    private void comeApart(float gone) {
        light.visible = false;
        ModelPart[] stones = {base, middle, upper, cap, pebbles[0], pebbles[1], pebbles[2]};
        for (int i = 0; i < stones.length; i++) {
            float turn = i * 2.4F;
            stones[i].x += Mth.cos(turn) * gone * 7;
            stones[i].z += Mth.sin(turn) * gone * 7;
            stones[i].y -= gone * (1 + i) * 1.5F;
            stones[i].xRot += gone * Mth.sin(turn) * 1.5F;
            stones[i].zRot += gone * Mth.cos(turn) * 1.5F;
            stones[i].xScale = stones[i].yScale = stones[i].zScale = 1 - gone * 0.6F;
        }
    }
}
