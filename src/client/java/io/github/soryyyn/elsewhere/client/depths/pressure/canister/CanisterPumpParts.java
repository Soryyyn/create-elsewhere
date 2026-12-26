package io.github.soryyyn.elsewhere.client.depths.pressure.canister;

import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.depths.pressure.MovingParts;
import io.github.soryyyn.elsewhere.depths.pressure.canister.CanisterPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.canister.CanisterPumpBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.canister.VacuumCanisterBlock;
import io.github.soryyyn.elsewhere.depths.pressure.canister.VacuumCanisterItem;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

/** What moves in a Canister Pump: the hood, the leather between the hood and the top, and the canister that stands in it. */
public final class CanisterPumpParts implements MovingParts<CanisterPumpBlockEntity> {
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

    private static PartialModel model(String name) {
        return PartialModel.of(CreateElsewhere.asResource("block/" + name));
    }

    /** The models look north, as the block's do. */
    @Override
    public void place(CanisterPumpBlockEntity pump, float partialTick, Stage stage) {
        float lip = CanisterPumpHood.RESTS, wide = 10, shake = 0, turned = MovingParts.north(pump.getBlockState().getValue(CanisterPumpBlock.FACING));
        if (pump.getBehaviour(AnimationBehaviour.TYPE) instanceof CanisterPumpHood hood) {
            lip = hood.lip(partialTick);
            wide = hood.leather(partialTick);
            shake = hood.shake(AnimationTickHolder.getRenderTime(pump.getLevel())) / 16;
        }
        float foot = lip + HOOD_HIGH;
        stage.part(HOOD, Direction.UP).rotateYCentered(turned).translate(shake, lip / 16, 0);
        stage.part(LEATHER, Direction.UP).rotateYCentered(turned).translate(0.5F + shake / 2, foot / 16, 0.5F)
            .scale(wide / 10, (TOP - foot) / 16, wide / 10).translate(-0.5F, 0, -0.5F);
        ItemStack canister = pump.canister();
        if (!canister.isEmpty())
            stage.part(CANISTERS[Math.round(VacuumCanisterItem.full(canister) * VacuumCanisterBlock.FULL)]).rotateYCentered(turned)
                .translate((1 - CANISTER_SIZE) / 2 + shake, SEAT / 16, (1 - CANISTER_SIZE) / 2).scale(CANISTER_SIZE);
    }

    @Override
    public boolean leaveBlock() {
        return true;
    }
}
