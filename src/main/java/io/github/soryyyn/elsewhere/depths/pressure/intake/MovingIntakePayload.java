package io.github.soryyyn.elsewhere.depths.pressure.intake;

import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.Level;

/** How strong the vacuum of a mouth on a contraption is now, and which of its blocks just swallowed something. */
public record MovingIntakePayload(int contraption, BlockPos mouth, int strength, List<BlockPos> gulped) implements CustomPacketPayload {
    public static final Type<MovingIntakePayload> TYPE = new Type<>(CreateElsewhere.asResource("moving_intake"));
    private static final StreamCodec<ByteBuf, MovingIntakePayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, MovingIntakePayload::contraption,
        BlockPos.STREAM_CODEC, MovingIntakePayload::mouth, ByteBufCodecs.VAR_INT, MovingIntakePayload::strength,
        BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(IntakeBlockEntity.WIDEST)), MovingIntakePayload::gulped, MovingIntakePayload::new);

    @Override
    public Type<MovingIntakePayload> type() {
        return TYPE;
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
    }

    /** On the client. */
    public void apply(Level level) {
        if (level.getEntity(contraption) instanceof AbstractContraptionEntity entity && entity.getContraption() != null
            && MovingIntake.at(entity.getContraption(), mouth) instanceof MovingIntake intake)
            intake.told(strength, gulped);
    }
}
