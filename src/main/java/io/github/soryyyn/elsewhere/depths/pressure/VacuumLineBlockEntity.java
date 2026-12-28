package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** A vacuum line. Goggles on it show what the run it is part of holds, and its frost how strong that is. */
public class VacuumLineBlockEntity extends SmartBlockEntity implements LinePiece {
    private final Flows flows = new Flows(this);
    /** How close it is to caving in, from 0 to 1, while it is the furthest from what holds its {@link Stretch}. */
    private float strain;
    private long looked, followed, strained, frosted;
    private ItemStack tied = ItemStack.EMPTY;
    private @Nullable BlockPos knot;

    public VacuumLineBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.VACUUM_LINE_ENTITY, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    void tick(ServerLevel in) {
        if (in.getGameTime() - frosted >= Frost.STEP)
            frost(in);
        hang(in);
    }

    /** Lets the frost grow or melt on every piece of its run that is due. From then on they are due together, so one look does for the whole line. */
    private void frost(ServerLevel in) {
        LineRun run = LineRun.of(in, worldPosition);
        int strength = run.strongest(in);
        long now = in.getGameTime(), others = 0;
        List<VacuumLineBlockEntity> due = new ArrayList<>();
        for (BlockPos pipe : run.pipes())
            if (in.getBlockEntity(pipe) instanceof VacuumLineBlockEntity line) {
                if (now - line.frosted >= Frost.STEP)
                    due.add(line);
                else
                    others = Math.max(others, line.frosted);
            }
        for (VacuumLineBlockEntity line : due) {
            line.frosted = others == 0 ? now : others;
            Frost.settle(in, line.worldPosition, strength);
        }
    }

    /** In the void it needs a cable, and where it has one that has to be followed. */
    private void hang(ServerLevel in) {
        long now = in.getGameTime();
        if (!tied.isEmpty()) {
            if (now - followed >= LineCable.LOOKS) {
                followed = now;
                LineCable.follow(in, this);
            }
        } else if (VacuumLineBlock.cable(getBlockState()) != LineCable.NONE) {
            if (followed == 0)
                followed = now;
            if (now - followed > LineCable.LOOKS * 5 / 4 && (knot == null || in.shouldTickBlocksAt(knot)))
                wind(LineCable.NONE, null);
        } else if (Pressure.inVoid(in, worldPosition.getY()) && now - looked >= Stretch.LOOKS)
            Stretch.look(in, this);
    }

    /** The cable that is tied to this piece, and runs along the line from here. */
    ItemStack tied() {
        return tied;
    }

    /** Ties that one to it in place of the one that was. */
    void tie(ItemStack cable) {
        tied = cable;
        setChanged();
        if (level instanceof ServerLevel server) {
            LineCable.leave(server, worldPosition);
            if (!cable.isEmpty())
                LineCable.follow(server, this);
        }
    }

    /** Where the cable that is round it is tied. */
    @Nullable BlockPos knot() {
        return knot;
    }

    /** The cable that is tied there was just followed to here, or is gone. */
    void wind(LineCable cable, @Nullable BlockPos knot) {
        followed = level.getGameTime();
        if (!Objects.equals(this.knot, knot)) {
            this.knot = knot;
            setChanged();
        }
        if (cable != LineCable.NONE)
            looked(0);
        BlockState state = level.getBlockState(worldPosition);
        if (state.getBlock() instanceof VacuumLineBlock && VacuumLineBlock.cable(state) != cable)
            level.setBlock(worldPosition, state.setValue(VacuumLineBlock.CABLE, cable), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !level.isClientSide() && !tied.isEmpty()) {
            Block.popResource(level, pos, tied);
            tie(ItemStack.EMPTY);
        }
    }

    /** How strained the look at its stretch found it. */
    void looked(float strain) {
        looked = level.getGameTime();
        boolean told = this.strain > 0 == strain > 0;
        if (this.strain == strain)
            return;
        this.strain = strain;
        setChanged();
        if (!told)
            sendData();
    }

    public float strain() {
        return strain;
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.putFloat("Strain", strain);
        if (!tied.isEmpty())
            view.store("Cable", ItemStack.CODEC, tied);
        if (knot != null)
            view.store("Knot", BlockPos.CODEC, knot.subtract(worldPosition));
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        boolean shook = strain > 0;
        strain = view.getFloatOr("Strain", 0);
        tied = view.read("Cable", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        knot = view.read("Knot", BlockPos.CODEC).map(worldPosition::offset).orElse(null);
        strained = clientPacket && level != null ? level.getGameTime() : 0;
        if (clientPacket && level != null && shook != strain > 0) {
            // the renderer draws it while it shakes, so its chunk has to leave it out, or take it back
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** On the client, which only hears when it starts: how close it is to caving in by now. */
    public float shakes(float partialTick) {
        if (strain <= 0 || level == null)
            return 0;
        if (strained == 0)
            strained = level.getGameTime();
        return Math.min(1, strain + (level.getGameTime() - strained + partialTick) / ElsewhereConfig.LINE_CREAK_TICKS);
    }

    @Override
    public Flows flows() {
        return flows;
    }
}
