package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBuffer;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.BehaviourType;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jspecify.annotations.Nullable;

/** The needle of a holder's gauges: it swings after the pressure, and trembles the more the harder the holder pulls. */
public class Gauge extends BlockEntityBehaviour<SmartBlockEntity> {
    public static final BehaviourType<Gauge> TYPE = new BehaviourType<>("gauge");
    /** The needle on a small dial, and on the big one of a receiver or a lung. */
    static final PartialModel NEEDLE = model("needle_8"), LONG_NEEDLE = model("needle_12"), DIAL = model("dial_12");
    /** Where the needle points at 0 atm and how far it turns an atm, clockwise from up, as tools/pressure_models.py paints the dials. */
    static final float ZERO = -120, STEP = 24;
    /** The part of the way it still has to go that the needle swings in a tick, and the most degrees it trembles. */
    private static final float SWINGS = 0.2F, TREMBLES = 4;
    private final PressureHolder holder;
    private final @Nullable IntegerProperty shows;
    private final boolean creaks;
    private float now = Float.NaN, before;

    /**
     * @param shows  the block's own step of its gauge, if it has one: on a contraption and in Ponder only that changes
     * @param creaks whether the block is a hull that creaks under the pressure
     */
    public <T extends SmartBlockEntity & PressureHolder> Gauge(T holder, @Nullable IntegerProperty shows, boolean creaks) {
        super(holder);
        this.holder = holder;
        this.shows = shows;
        this.creaks = creaks;
    }

    /** Loads the class, so the needles are known before the models load. */
    static void init() {
    }

    private static PartialModel model(String name) {
        return PartialModel.of(CreateElsewhere.asResource("block/pressure_gauge/" + name));
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }

    @Override
    public void tick() {
        PressureHolder vessel = holder.vessel();
        float target = Mth.clamp(-atm(vessel), 0, Pressure.DEEPEST);
        int step = shows == null ? 0 : blockEntity.getBlockState().getValue(shows);
        if (shows != null && Math.abs(target - step) >= 1)
            target = step;
        if (Float.isNaN(now))
            now = target;
        before = now;
        now += (target - now) * SWINGS;
        Level level = getLevel();
        if (creaks && vessel == holder && level != null)
            Gusts.creak(level, getPos(), -target, holder.size());
    }

    /** What it shows of that vessel. */
    protected float atm(PressureHolder vessel) {
        return vessel.atm();
    }

    /** How hard that holder's gauges show it pulls now, from 0 to 1 at the bottom of the void. */
    static float pull(SmartBlockEntity holder, float partialTick) {
        Gauge gauge = holder.getBehaviour(TYPE);
        return gauge == null || Float.isNaN(gauge.now) ? 0 : Mth.lerp(partialTick, gauge.before, gauge.now) / Pressure.DEEPEST;
    }

    /** Where the needle of that holder's gauges stands now, in radians clockwise from up. */
    static float needle(SmartBlockEntity holder, float partialTick) {
        float time = AnimationTickHolder.getRenderTime(holder.getLevel()), pull = pull(holder, partialTick);
        float tremble = TREMBLES * pull * pull * pull * Mth.sin(time * 1.9F) * Mth.sin(time * 0.73F + 1);
        return Mth.DEG_TO_RAD * (ZERO + STEP * Pressure.DEEPEST * pull + tremble);
    }

    /** A part of a gauge on the side so many quarter turns from north, on a block or tank whose middle and front are that far in. */
    static SuperByteBuffer on(PartialModel part, BlockState block, int quarter, float middle, float front) {
        return CachedBuffers.partial(part, block).translate(middle, 0, middle).rotateY(Mth.HALF_PI * quarter).translate(-0.5F, 0, front - middle);
    }

    /** Points a needle, already on its side, where it stands. */
    static SuperByteBuffer point(SuperByteBuffer needle, float turned) {
        return needle.translate(0.5F, 0.5F, 0).rotateZ(turned).translate(-0.5F, -0.5F, 0);
    }

    /**
     * The needles on all four sides of a block.
     *
     * @param height pixels from the ground to the middle of its dials
     * @param front  pixels its dials are set back from the block's sides
     */
    static void needles(List<SuperByteBufferRenderState> into, BlockState block, float turned, float height, float front,
        @Nullable CardinalLighting lighting, int light) {
        for (int quarter = 0; quarter < 4; quarter++)
            into.add(point(on(NEEDLE, block, quarter, 0.5F, front / 16).translate(0, (height - 8) / 16, 0), turned)
                .cardinalLighting(lighting).light(light).extractRenderState());
    }
}
