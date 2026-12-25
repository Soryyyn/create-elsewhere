package io.github.soryyyn.elsewhere.client.depths.pressure.canister;

import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBuffer;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.depths.pressure.GaugeRenderer;
import io.github.soryyyn.elsewhere.depths.pressure.canister.CanisterPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.canister.CanisterPumpBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.canister.VacuumCanisterBlock;
import io.github.soryyyn.elsewhere.depths.pressure.canister.VacuumCanisterItem;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What moves in a Canister Pump: the canister that stands in it, the hood, and the leather between the hood and the top. */
public class CanisterPumpRenderer extends GaugeRenderer<CanisterPumpBlockEntity> {
    private static final PartialModel HOOD = model("canister_pump/hood"), LEATHER = model("canister_pump/leather");
    private static final PartialModel[] CANISTERS = new PartialModel[VacuumCanisterBlock.FULL + 1];
    /** Pixels: where the canister stands, how high the hood is, and where the leather ends. */
    private static final float SEAT = 3.5F, HOOD_HIGH = 5, TOP = 29;
    /** As big as on a belt and in the claw of a Mechanical Arm. */
    private static final float CANISTER_SIZE = 0.8F;

    static {
        for (int fill = 0; fill <= VacuumCanisterBlock.FULL; fill++)
            CANISTERS[fill] = model("vacuum_canister/canister_" + fill);
    }

    /** Loads the class, so the parts are known before the models load. */
    public static void init() {
    }

    private static PartialModel model(String name) {
        return PartialModel.of(CreateElsewhere.asResource("block/" + name));
    }

    @Override
    public void extractRenderState(CanisterPumpBlockEntity pump, State state, float partialTick, Vec3 camera, @Nullable CrumblingOverlay crumbling) {
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(SmartBlockEntityRenderer.extractBase(pump, state, crumbling));
        state.parts.clear();
        float lip = CanisterPumpHood.RESTS, wide = 10, shake = 0;
        if (pump.getBehaviour(AnimationBehaviour.TYPE) instanceof CanisterPumpHood hood) {
            lip = hood.lip(partialTick);
            wide = hood.leather(partialTick);
            shake = hood.shake(AnimationTickHolder.getRenderTime(pump.getLevel())) / 16;
        }
        int above = SmartBlockEntityRenderer.getLightCoords(pump.getLevel(), state.blockPos.above());
        ItemStack canister = pump.canister();
        if (!canister.isEmpty())
            state.parts.add(part(CANISTERS[Math.round(VacuumCanisterItem.full(canister) * VacuumCanisterBlock.FULL)], pump)
                .translate((1 - CANISTER_SIZE) / 2 + shake, SEAT / 16, (1 - CANISTER_SIZE) / 2).scale(CANISTER_SIZE)
                .cardinalLighting(lighting).light(SmartBlockEntityRenderer.getLightCoords(pump.getLevel(), state.blockPos)).extractRenderState());
        state.parts.add(part(HOOD, pump).translate(shake, lip / 16, 0).cardinalLighting(lighting).light(above).extractRenderState());
        float foot = lip + HOOD_HIGH;
        state.parts.add(part(LEATHER, pump).translate(0.5F + shake / 2, foot / 16, 0.5F).scale(wide / 10, (TOP - foot) / 16, wide / 10)
            .translate(-0.5F, 0, -0.5F).cardinalLighting(lighting).light(above).extractRenderState());
    }

    /** The models look north, as the block's do. */
    private static SuperByteBuffer part(PartialModel model, CanisterPumpBlockEntity pump) {
        return CachedBuffers.partial(model, pump.getBlockState())
            .rotateYCentered((180 - pump.getBlockState().getValue(CanisterPumpBlock.FACING).toYRot()) * Mth.DEG_TO_RAD);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
