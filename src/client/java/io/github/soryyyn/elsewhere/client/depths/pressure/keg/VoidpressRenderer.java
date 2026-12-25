package io.github.soryyyn.elsewhere.client.depths.pressure.keg;

import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBuffer;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.depths.pressure.GaugeRenderer;
import io.github.soryyyn.elsewhere.depths.pressure.keg.VoidKegBlock;
import io.github.soryyyn.elsewhere.depths.pressure.keg.VoidKegItem;
import io.github.soryyyn.elsewhere.depths.pressure.keg.VoidpressBlock;
import io.github.soryyyn.elsewhere.depths.pressure.keg.VoidpressBlockEntity;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What moves in a Voidpress: the keg that stands in it, the hood, and the leather between the hood and the top. */
public class VoidpressRenderer extends GaugeRenderer<VoidpressBlockEntity> {
    private static final PartialModel HOOD = model("voidpress/hood"), LEATHER = model("voidpress/leather");
    private static final PartialModel[] KEGS = new PartialModel[VoidKegBlock.FULL + 1];
    /** Pixels: where the keg stands, how high the hood is, and where the leather ends. */
    private static final float SEAT = 3.5F, HOOD_HIGH = 5, TOP = 29;
    /** As big as on a belt and in the claw of a Mechanical Arm. */
    private static final float KEG_SIZE = 0.8F;

    static {
        for (int fill = 0; fill <= VoidKegBlock.FULL; fill++)
            KEGS[fill] = model("void_keg/keg_" + fill);
    }

    /** Loads the class, so the parts are known before the models load. */
    public static void init() {
    }

    private static PartialModel model(String name) {
        return PartialModel.of(CreateElsewhere.asResource("block/" + name));
    }

    @Override
    public void extractRenderState(VoidpressBlockEntity press, State state, float partialTick, Vec3 camera, @Nullable CrumblingOverlay crumbling) {
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(SmartBlockEntityRenderer.extractBase(press, state, crumbling));
        state.parts.clear();
        float lip = VoidpressHood.RESTS, wide = 10, shake = 0;
        if (press.getBehaviour(AnimationBehaviour.TYPE) instanceof VoidpressHood hood) {
            lip = hood.lip(partialTick);
            wide = hood.leather(partialTick);
            shake = hood.shake(AnimationTickHolder.getRenderTime(press.getLevel())) / 16;
        }
        int above = SmartBlockEntityRenderer.getLightCoords(press.getLevel(), state.blockPos.above());
        ItemStack keg = press.keg();
        if (!keg.isEmpty())
            state.parts.add(part(KEGS[Math.round(VoidKegItem.full(keg) * VoidKegBlock.FULL)], press)
                .translate((1 - KEG_SIZE) / 2 + shake, SEAT / 16, (1 - KEG_SIZE) / 2).scale(KEG_SIZE)
                .cardinalLighting(lighting).light(SmartBlockEntityRenderer.getLightCoords(press.getLevel(), state.blockPos)).extractRenderState());
        state.parts.add(part(HOOD, press).translate(shake, lip / 16, 0).cardinalLighting(lighting).light(above).extractRenderState());
        float foot = lip + HOOD_HIGH;
        state.parts.add(part(LEATHER, press).translate(0.5F + shake / 2, foot / 16, 0.5F).scale(wide / 10, (TOP - foot) / 16, wide / 10)
            .translate(-0.5F, 0, -0.5F).cardinalLighting(lighting).light(above).extractRenderState());
    }

    /** The models look north, as the block's do. */
    private static SuperByteBuffer part(PartialModel model, VoidpressBlockEntity press) {
        return CachedBuffers.partial(model, press.getBlockState())
            .rotateYCentered((180 - press.getBlockState().getValue(VoidpressBlock.FACING).toYRot()) * Mth.DEG_TO_RAD);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
