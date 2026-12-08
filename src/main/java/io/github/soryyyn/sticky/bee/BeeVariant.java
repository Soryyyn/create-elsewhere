package io.github.soryyyn.sticky.bee;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * Which bee it is, which decides its look, its flowers and its {@link Kind}. What a bee is fed makes it a Nether, End
 * or Sculk bee: crimson fungus a crimson bee, warped fungus a warped bee, chorus fruit an End bee, an echo shard a
 * Sculk bee. Other bees take the look of the biome they're born in ({@link BeeBiomes}): warm, cold, cherry, swamp or
 * lush bees, otherwise common ones; all of them are plain bees. Only Nether bees fly to and from the Nether, only End
 * bees to and from the End, only Sculk bees to and from caves ({@link io.github.soryyyn.sticky.flight.Caves}); any
 * bee flies everywhere else.
 *
 * <p>The order is kept as it is saved (hive caches count bees by position): crimson took the place of the former
 * single Nether bee, and new variants go at the end. A saved {@code "nether"} reads as crimson.
 */
public enum BeeVariant implements StringRepresentable {
    COMMON("common", Kind.COMMON),
    CRIMSON("crimson", Kind.NETHER),
    END("end", Kind.END),
    WARPED("warped", Kind.NETHER),
    WARM("warm", Kind.COMMON),
    COLD("cold", Kind.COMMON),
    CHERRY("cherry", Kind.COMMON),
    SWAMP("swamp", Kind.COMMON),
    LUSH("lush", Kind.COMMON),
    SCULK("sculk", Kind.SCULK);

    public static final Codec<BeeVariant> CODEC = Codec.STRING.comapFlatMap(
        name -> {
            BeeVariant variant = byName(name);
            return variant != null ? DataResult.success(variant) : DataResult.error(() -> "Unknown bee: " + name);
        }, BeeVariant::getSerializedName);
    public static final StreamCodec<ByteBuf, BeeVariant> STREAM_CODEC =
        ByteBufCodecs.idMapper(i -> values()[i], BeeVariant::ordinal);

    private final String name;
    private final Kind kind;

    BeeVariant(String name, Kind kind) {
        this.name = name;
        this.kind = kind;
    }

    public static BeeVariant byName(String name) {
        if (name.equals("nether"))
            return CRIMSON;
        for (BeeVariant variant : values())
            if (variant.name.equals(name))
                return variant;
        return null;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public Kind kind() {
        return kind;
    }

    /** "Crimson Bee". */
    public Component displayName() {
        return Component.translatable("create_sticky.bee." + name);
    }

    /**
     * Where bees can fly: anywhere but the Nether, the End and caves; also to and from the Nether; also the End; or
     * also caves. In this order bees are sent, so the ones that fly where others can't are kept for that.
     */
    public enum Kind {
        COMMON("common"),
        NETHER("nether"),
        END("end"),
        SCULK("sculk");

        private final String name;

        Kind(String name) {
            this.name = name;
        }

        /** The variants of this kind, in order. */
        public List<BeeVariant> variants() {
            return Arrays.stream(BeeVariant.values()).filter(variant -> variant.kind == this).toList();
        }

        /** "Nether Bee". */
        public Component displayName() {
            return Component.translatable("create_sticky.bee.kind." + name);
        }
    }
}
