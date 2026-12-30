package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.depths.DepthsParticles;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Draws vacuum of strength 10 out of the void, for ever and without strain. It holds nothing unless it hangs in the End with nothing under
 * it, all the way down. Its floor is a flap that drops open while it draws.
 */
public class VoidTapBlockEntity extends SmartBlockEntity implements PressureHolder {
    private static final int SENDS = 10;
    /** What it draws a tick: 20 a minute, as much as ten Atmospheric Engines use. */
    private static final float DRAWS = 20F / 1200;
    /** How fast the flap gets where it goes. */
    private static final float EASES = 0.15F;
    private static final int SPECKS = 8;
    /** Dark, but lighter than the void behind them. */
    private static final int[] DARK = {0x35353B, 0x47474E, 0x5C5C64, 0x74747C};
    private final Held held = new Held();
    private float sent;
    /** What it drew since it was last sent, and what that was of the most it can. */
    private float drew, pulls;
    private boolean hangs;
    private float open, openBefore;

    public VoidTapBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.VOID_TAP_ENTITY, pos, state);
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
    public boolean opensAt(Direction side) {
        return side == Direction.UP;
    }

    /** Whether it is in the End with nothing under it. */
    public boolean hangs() {
        return hangs;
    }

    @Override
    public void initialize() {
        super.initialize();
        if (level instanceof ServerLevel server)
            look(server);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel server)) {
            openBefore = open;
            // the root, so that one engine on it, a tenth of the most, already shows
            open += (Mth.sqrt(pulls) - open) * EASES;
            drawIn(level.getRandom());
            return;
        }
        boolean sends = server.getGameTime() % SENDS == 0;
        if (sends)
            look(server);
        float room = capacity() - amount();
        if (hangs && room > 0) {
            float drawn = Math.min(room, DRAWS);
            held.add(Held.BOTTOM, drawn);
            drew += drawn;
            setChanged();
        }
        if (sends) {
            float now = drew / (DRAWS * SENDS);
            drew = 0;
            if (Math.abs(sent - amount()) > 0.02F || Math.abs(pulls - now) > 0.02F || pulls > 0 && now == 0) {
                sent = amount();
                pulls = now;
                sendData();
            }
        }
    }

    private void look(ServerLevel server) {
        boolean now = overVoid(server, worldPosition);
        if (!now && !held.isEmpty()) {
            held.clear();
            setChanged();
        }
        if (now != hangs) {
            hangs = now;
            sendData();
        }
    }

    private static boolean overVoid(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.END)
            return false;
        LevelChunk chunk = level.getChunkAt(pos);
        BlockPos.MutableBlockPos below = pos.mutable();
        for (int y = pos.getY() - 1; y >= level.getMinY(); y--)
            if (chunk.getSection(chunk.getSectionIndex(y)).hasOnlyAir())
                y = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(y));
            else if (!chunk.getBlockState(below.setY(y)).isAir())
                return false;
        return true;
    }

    /** On the client: specks are drawn up into it out of the void. */
    private void drawIn(RandomSource random) {
        for (int speck = 0; speck < SPECKS; speck++)
            if (random.nextFloat() < pulls) {
                Vec3 from = new Vec3(random.nextGaussian() * 0.6, -0.5 - Math.abs(random.nextGaussian()), random.nextGaussian() * 0.6).normalize()
                    .scale(Mth.lerp(random.nextFloat(), 1.2F, 3.5F));
                level.addParticle(ColorParticleOption.create(DepthsParticles.DRAWN_IN, ARGB.opaque(DARK[random.nextInt(DARK.length)])),
                    worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, from.x, from.y, from.z);
            }
    }

    /** On the client: how far the flap is open, from 0 to 1. */
    public float open(float partialTick) {
        return Mth.lerp(partialTick, openBefore, open);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        held.write(view, "Held");
        if (clientPacket) {
            view.putFloat("Pulls", pulls);
            view.putBoolean("Hangs", hangs);
        }
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        held.read(view, "Held", Held.BOTTOM, capacity());
        if (clientPacket) {
            pulls = view.getFloatOr("Pulls", 0);
            hangs = view.getBooleanOr("Hangs", false);
        }
    }
}
