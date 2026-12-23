package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.depths.DepthsParticles;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Pulls as hard as the void where it hangs, and is emptied again as fast as a Void Lung there ({@link Lung#FILLS}), for ever and without
 * strain: at the bottom that is 20 atm a minute. Out of the void it holds nothing. The cube of Stabilized Matter in it turns while it pulls.
 */
public class FootValveBlockEntity extends SmartBlockEntity implements PressureHolder {
    private static final int SENDS = 10;
    /** Degrees a tick that the cube turns when it pulls as much as at the bottom, and how fast it gets there. */
    private static final float TURNS = 12, EASES = 0.08F;
    private static final int ARMS = 3, AROUND = 5, SPARKS = 5;
    /** Unstable Matter's lightest violet and lighter ones, which show against the void, and its four streaks. */
    private static final int[] VIOLETS = {0x6A48C4, 0x8A63E0, 0xB08CF5, 0xDCCBFF}, STREAKS = {0xF773DB, 0x81F7B0, 0x8BDCF7, 0xF3AF7B};
    private final Held held = new Held();
    private float sent;
    /** What it pulled since it was last sent, and what that was of the most it can. */
    private float pulled, pulls;
    private float turn, turnBefore, speed;

    public FootValveBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.FOOT_VALVE_ENTITY, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    @Override
    public Held held() {
        return held;
    }

    @Override
    public float size() {
        return 1;
    }

    @Override
    public boolean takes() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel server)) {
            speed += (pulls * TURNS - speed) * EASES;
            turnBefore = turn;
            turn += speed;
            drawIn(level.getRandom());
            return;
        }
        int y = worldPosition.getY();
        float pull = Pressure.inVoid(server, y) ? Pressure.at(server, y) : 0;
        int strength = Held.strength(pull);
        // a contraption may have brought it here from another depth
        if (pull == 0 || held.strengths().stream().anyMatch(other -> other != strength))
            held.clear();
        float room = pull - pressure();
        if (room > 0) {
            float drawn = Math.min(room, pull * pull / Lung.FILLS);
            held.add(strength, drawn);
            pulled += drawn;
            setChanged();
        }
        if (server.getGameTime() % SENDS == 0) {
            float now = pulled * Lung.FILLS / (Pressure.DEEPEST * Pressure.DEEPEST * SENDS);
            pulled = 0;
            if (Math.abs(sent - pressure()) > 0.02F || Math.abs(pulls - now) > 0.02F || pulls > 0 && now == 0) {
                sent = pressure();
                pulls = now;
                sendData();
            }
        }
    }

    /** On the client: arms of specks that whirl in from below, others from anywhere, and sparks in the cage. */
    private void drawIn(RandomSource random) {
        float strength = speed / TURNS;
        if (strength < 0.02F)
            return;
        for (int speck = 0; speck < ARMS * 5; speck++)
            if (random.nextFloat() < strength)
                speck(random, VIOLETS, -turn * Mth.DEG_TO_RAD / 3 + speck * Mth.TWO_PI / ARMS + random.nextFloat() * 0.35F,
                    2.2F + random.nextFloat() * 0.5F, -1.6F + random.nextFloat() * 0.5F);
        for (int speck = 0; speck < AROUND; speck++)
            if (random.nextFloat() < strength)
                speck(random, VIOLETS, random.nextFloat() * Mth.TWO_PI, Mth.lerp(random.nextFloat(), 1, 3.5F), Mth.lerp(random.nextFloat(), -3, 1.5F));
        for (int spark = 0; spark < SPARKS; spark++)
            if (random.nextFloat() < strength)
                speck(random, STREAKS, random.nextFloat() * Mth.TWO_PI, Mth.lerp(random.nextFloat(), 0.4F, 0.6F), Mth.lerp(random.nextFloat(), -0.5F, 0.3F));
    }

    private void speck(RandomSource random, int[] colours, float angle, float far, float high) {
        level.addParticle(ColorParticleOption.create(DepthsParticles.DRAWN_IN, ARGB.opaque(colours[random.nextInt(colours.length)])),
            worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, Mth.cos(angle) * far, high, Mth.sin(angle) * far);
    }

    /** On the client: how far the cube in it has turned, in degrees. */
    public float turn(float partialTick) {
        return Mth.lerp(partialTick, turnBefore, turn);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        held.write(view, "Held");
        if (clientPacket)
            view.putFloat("Pulls", pulls);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        held.read(view, "Held", Held.BOTTOM);
        pulls = view.getFloatOr("Pulls", 0);
    }
}
