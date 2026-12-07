package io.github.soryyyn.sticky.bee;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * What a bee was fed. Only Nether bees fly to and from the Nether, only End bees to and from the End; any bee
 * flies everywhere else.
 */
public enum BeeVariant implements StringRepresentable {
    COMMON("common"),
    NETHER("nether"),
    END("end");

    public static final Codec<BeeVariant> CODEC = StringRepresentable.fromEnum(BeeVariant::values);
    public static final StreamCodec<ByteBuf, BeeVariant> STREAM_CODEC =
        ByteBufCodecs.idMapper(i -> values()[i], BeeVariant::ordinal);

    private final String name;

    BeeVariant(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public Component displayName() {
        return Component.translatable("create_sticky.bee." + name);
    }
}
