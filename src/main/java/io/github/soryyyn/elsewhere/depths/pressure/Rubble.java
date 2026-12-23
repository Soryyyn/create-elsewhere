package io.github.soryyyn.elsewhere.depths.pressure;

import io.github.soryyyn.elsewhere.registry.ElsewhereEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A block that a Charge tore loose, on its way into the Charge. Only to look at: what it drops is in the Charge's heap. */
public class Rubble extends Entity {
    private BlockState block = Blocks.STONE.defaultBlockState();
    private @Nullable Vec3 from;

    public Rubble(EntityType<? extends Rubble> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    static void fly(ServerLevel level, BlockPos pos, BlockPos to) {
        BlockState state = level.getBlockState(pos);
        if (state.getRenderShape() != RenderShape.MODEL)
            return;
        Rubble rubble = new Rubble(ElsewhereEntityTypes.RUBBLE, level);
        rubble.block = state;
        rubble.setPos(Vec3.atBottomCenterOf(pos));
        rubble.setDeltaMovement(Vec3.atLowerCornerOf(to.subtract(pos)).scale(1D / ChargeBlockEntity.CAVES_IN));
        level.addFreshEntity(rubble);
    }

    public BlockState block() {
        return block;
    }

    /** How much of its way is behind it, from 0 to 1: slowly at first, then ever faster. */
    public float gone(float partialTick) {
        float time = Math.min(1, (tickCount + partialTick) / ChargeBlockEntity.CAVES_IN);
        return time * time;
    }

    @Override
    public void tick() {
        if (from == null)
            from = position();
        if (tickCount > ChargeBlockEntity.CAVES_IN) {
            if (!level().isClientSide())
                discard();
            return;
        }
        setPos(from.add(getDeltaMovement().scale(ChargeBlockEntity.CAVES_IN * gone(0))));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity tracked) {
        return new ClientboundAddEntityPacket(this, tracked, Block.getId(block));
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        block = Block.stateById(packet.getData());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput view) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput view) {
    }
}
