package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.flywheel.lib.transform.Affine;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.BehaviourType;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jspecify.annotations.Nullable;

/** The needle of a holder's gauges: it swings after how full the holder is, and trembles the more the stronger its vacuum is. */
public class Gauge extends BlockEntityBehaviour<SmartBlockEntity> {
    public static final BehaviourType<Gauge> TYPE = new BehaviourType<>("gauge");
    /** The needle on a small dial, and on the big one of a tank or a lung. */
    static final PartialModel NEEDLE = model("needle_8"), LONG_NEEDLE = model("needle_12"), DIAL = model("dial_12");
    /** Where the needle points at 0 and how far it turns for each mark, clockwise from up, as tools/pressure_models.py paints the dials. */
    static final float ZERO = -120, STEP = 24;
    /** The part of the way it still has to go that the needle swings in a tick, and the most degrees it trembles. */
    private static final float SWINGS = 0.2F, TREMBLES = 4;
    private final @Nullable PressureHolder holder;
    private final @Nullable IntegerProperty shows;
    private final boolean creaks;
    private float now = Float.NaN, before;
    private int strength;

    /**
     * @param shows  the block's own step of its gauge, if it has one: on a contraption and in Ponder only that changes
     * @param creaks whether the block is a hull that creaks under strong vacuum
     */
    public <T extends SmartBlockEntity & PressureHolder> Gauge(T holder, @Nullable IntegerProperty shows, boolean creaks) {
        super(holder);
        this.holder = holder;
        this.shows = shows;
        this.creaks = creaks;
    }

    /** For what holds nothing itself: {@link #reads} and {@link #strength} say what it shows. */
    protected Gauge(SmartBlockEntity block) {
        super(block);
        holder = null;
        shows = null;
        creaks = false;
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
        float target = Mth.clamp(reads(), 0, PressureHolder.DIAL);
        strength = strength();
        int step = shows == null ? 0 : blockEntity.getBlockState().getValue(shows);
        if (shows != null && Math.abs(target - step) >= 1)
            target = step;
        if (Float.isNaN(now))
            now = target;
        before = now;
        now += (target - now) * SWINGS;
        Level level = getLevel();
        if (creaks && holder.vessel() == holder && level != null)
            Gusts.creak(level, getPos(), strength, holder.size());
    }

    /** The mark it points at. */
    protected float reads() {
        return shows(holder.vessel());
    }

    /** How strong the vacuum is that makes it tremble. */
    protected int strength() {
        return holder.vessel().strength();
    }

    /** The mark it points at for that vessel. */
    protected float shows(PressureHolder vessel) {
        return vessel.full() * PressureHolder.DIAL;
    }

    /** How far round the needle of that holder's gauges stands now, from 0 to 1. */
    public static float turned(SmartBlockEntity holder, float partialTick) {
        Gauge gauge = holder.getBehaviour(TYPE);
        return gauge == null || Float.isNaN(gauge.now) ? 0 : Mth.lerp(partialTick, gauge.before, gauge.now) / PressureHolder.DIAL;
    }

    /** Where the needle of that holder's gauges stands now, in radians clockwise from up. */
    static float needle(SmartBlockEntity holder, float partialTick) {
        return Mth.DEG_TO_RAD * (ZERO + STEP * PressureHolder.DIAL * turned(holder, partialTick) + trembles(holder));
    }

    /** How many degrees off the needle of that holder's gauges trembles now. */
    static float trembles(SmartBlockEntity holder) {
        Gauge gauge = holder.getBehaviour(TYPE);
        float time = AnimationTickHolder.getRenderTime(holder.getLevel()), hard = gauge == null ? 0 : gauge.strength / Pressure.DEEPEST;
        return TREMBLES * hard * hard * hard * Mth.sin(time * 1.9F) * Mth.sin(time * 0.73F + 1);
    }

    /** Puts a part of a gauge on the side so many quarter turns from north, on a block or tank whose middle is that far in. */
    static Affine<?> on(Affine<?> part, int quarter, float middle) {
        return part.translate(middle, 0, middle).rotateY(Mth.HALF_PI * quarter).translate(-0.5F, 0, -middle);
    }

    /** Points a needle, already on its side, where it stands. */
    static void point(Affine<?> needle, float turned) {
        needle.translate(0.5F, 0.5F, 0).rotateZ(turned).translate(-0.5F, -0.5F, 0);
    }
}
