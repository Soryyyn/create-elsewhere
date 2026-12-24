package io.github.soryyyn.elsewhere.client.depths.pressure.intake;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBuffer;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.depths.pressure.GaugeRenderer;
import io.github.soryyyn.elsewhere.depths.pressure.Frost;
import io.github.soryyyn.elsewhere.depths.pressure.intake.IntakeBlock;
import io.github.soryyyn.elsewhere.depths.pressure.intake.IntakeBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The two flaps of an Intake, frosted like its walls. They are taller where there is no wall behind their hinge. */
class IntakeRenderer implements BlockEntityRenderer<IntakeBlockEntity, GaugeRenderer.State> {
    private static final PartialModel[] UPPER = models("upper"), LOWER = models("lower"), TALL_UPPER = models("upper_tall"), TALL_LOWER = models("lower_tall");
    /** How far the hinges are from the back and from the sides, as tools/pressure_models.py has it. */
    private static final float HINGE = 14F / 16, WALL = 2F / 16;

    /** Loads the class, so the flaps are known before the models load. */
    static void init() {
    }

    private static PartialModel[] models(String flap) {
        PartialModel[] models = new PartialModel[Frost.THICKEST + 1];
        for (int frost = 0; frost < models.length; frost++)
            models[frost] = PartialModel.of(CreateElsewhere.asResource("block/intake/flap_" + flap + (frost > 0 ? "_frost_" + frost : "")));
        return models;
    }

    @Override
    public GaugeRenderer.State createRenderState() {
        return new GaugeRenderer.State();
    }

    @Override
    public void extractRenderState(IntakeBlockEntity intake, GaugeRenderer.State state, float partialTick, Vec3 camera, @Nullable CrumblingOverlay crumbling) {
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(SmartBlockEntityRenderer.extractBase(intake, state, crumbling));
        state.parts.clear();
        BlockState block = intake.getBlockState();
        Direction facing = block.getValue(IntakeBlock.FACING);
        float time = AnimationTickHolder.getRenderTime(intake.getLevel());
        float angle = Mth.DEG_TO_RAD * (intake.getBehaviour(AnimationBehaviour.TYPE) instanceof IntakeFlaps flaps ? flaps.angle(partialTick, time) : 0);
        int frost = block.getValue(Frost.LEVEL), light = SmartBlockEntityRenderer.getLightCoords(intake.getLevel(), intake.getBlockPos().relative(facing));
        boolean above = block.getValue(IntakeBlock.JOINS.get(Direction.SOUTH)), below = block.getValue(IntakeBlock.JOINS.get(Direction.NORTH));
        state.parts.add(flap((above ? TALL_UPPER : UPPER)[frost], block, facing, above ? 1 : 1 - WALL, -angle).cardinalLighting(lighting).light(light).extractRenderState());
        state.parts.add(flap((below ? TALL_LOWER : LOWER)[frost], block, facing, below ? 0 : WALL, angle).cardinalLighting(lighting).light(light).extractRenderState());
    }

    /** Drawn with the mouth up, turned as the blockstate turns the walls. */
    private static SuperByteBuffer flap(PartialModel flap, BlockState block, Direction facing, float hinge, float angle) {
        SuperByteBuffer turned = CachedBuffers.partial(flap, block).translate(0.5F, 0.5F, 0.5F);
        if (facing == Direction.DOWN)
            turned.rotateX(Mth.PI);
        else if (facing != Direction.UP)
            turned.rotateY(Mth.DEG_TO_RAD * (180 - facing.toYRot())).rotateX(-Mth.HALF_PI);
        return turned.translate(0, HINGE - 0.5F, hinge - 0.5F).rotateX(angle).translate(-0.5F, -HINGE, -hinge);
    }

    @Override
    public void submit(GaugeRenderer.State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (SuperByteBufferRenderState part : state.parts)
            part.submit(RenderTypes.cutoutMovingBlock(), stack, collector);
    }
}
