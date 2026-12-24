package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A vacuum line. Goggles on it show what the run it is part of holds; the pumps on that run tell it what they move. */
public class VacuumLineBlockEntity extends SmartBlockEntity {
    /** Ticks after which it forgets a pump it no longer hears from. */
    private static final int REMEMBERS = Frost.STEP * 3 / 2;
    private final Map<BlockPos, Flow> flows = new HashMap<>();
    /** How close it is to caving in, from 0 to 1, while it is the furthest from what holds its {@link Stretch}. */
    private float strain;
    private long looked, followed, strained;
    private ItemStack tied = ItemStack.EMPTY;

    public VacuumLineBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.VACUUM_LINE_ENTITY, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    /** Each tick, in the End or with a rope round it. */
    void hang(ServerLevel in) {
        if (VacuumLineBlock.rope(getBlockState()) != LineRope.NONE || !tied.isEmpty()) {
            if (in.getGameTime() - followed >= LineRope.LOOKS)
                LineRope.follow(in, worldPosition);
        } else if (Pressure.inVoid(in, worldPosition.getY()) && in.getGameTime() - looked >= Stretch.LOOKS)
            Stretch.look(in, this);
    }

    /** The crystal rope that is tied to this piece, and runs along the line from here. */
    ItemStack tied() {
        return tied;
    }

    /** Ties that one to it, and gives back the one that was. */
    ItemStack tie(ItemStack rope) {
        ItemStack old = tied;
        tied = rope;
        setChanged();
        return old;
    }

    /** The rope of its line was just followed to here. */
    void followed() {
        followed = level.getGameTime();
        if (VacuumLineBlock.rope(level.getBlockState(worldPosition)) != LineRope.NONE)
            looked(0);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !level.isClientSide() && !tied.isEmpty())
            Block.popResource(level, pos, tie(ItemStack.EMPTY));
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
            view.store("Rope", ItemStack.CODEC, tied);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        boolean shook = strain > 0;
        strain = view.getFloatOr("Strain", 0);
        tied = view.read("Rope", ItemStack.CODEC).orElse(ItemStack.EMPTY);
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

    /** What the pump there moves into this run, or out of it, in atm a minute. */
    void flow(BlockPos pump, float perMinute, boolean into) {
        if (level == null)
            return;
        flows.put(pump, new Flow(perMinute, into, level.getGameTime() + REMEMBERS));
        if (perMinute > 0)
            level.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
    }

    /** The atm a minute that go through it. What one pump brings another may take on, so in and out don't add up. */
    public float perMinute() {
        if (level == null)
            return 0;
        flows.values().removeIf(flow -> flow.until < level.getGameTime());
        float in = 0, out = 0;
        for (Flow flow : flows.values())
            if (flow.into)
                in += flow.perMinute;
            else
                out += flow.perMinute;
        return Math.max(in, out);
    }

    private record Flow(float perMinute, boolean into, long until) {
    }
}
