package io.github.soryyyn.elsewhere.gel;

import com.mojang.serialization.Codec;
import com.zurrtum.create.AllDataComponents;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zurrtum.create.infrastructure.fluids.BucketFluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.material.Fluid;

/**
 * The fluid in a Gel Cube, in whole buckets: a spout pours one at a time, an item drain takes one at a time. A record
 * (not a {@link FluidStack}, which has no equals) so two cubes of the same fluid compare equal.
 */
public record GelContents(Holder<Fluid> fluid, DataComponentPatch components, int buckets) {
    /** A bucket in Create Fly's fluid units. */
    public static final int BUCKET = BucketFluidInventory.CAPACITY;
    public static final int MAX_BUCKETS = 8;

    public static final Codec<GelContents> CODEC = RecordCodecBuilder.create(i -> i.group(
        FluidStack.FLUID_ENTRY_CODEC.fieldOf("fluid").forGetter(GelContents::fluid),
        DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY)
            .forGetter(GelContents::components),
        Codec.intRange(1, MAX_BUCKETS).fieldOf("buckets").forGetter(GelContents::buckets)
    ).apply(i, GelContents::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, GelContents> STREAM_CODEC = StreamCodec.composite(
        FluidStack.FLUID_ENTRY_PACKET_CODEC, GelContents::fluid,
        DataComponentPatch.STREAM_CODEC, GelContents::components,
        ByteBufCodecs.VAR_INT, GelContents::buckets,
        GelContents::new);

    /** Like slimes: small holds 1 bucket, medium up to 4, large up to 8. */
    public enum Size {
        SMALL, MEDIUM, LARGE;

        public String key() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** {@code buckets} of {@code fluid}, without the capacity of the tank it came from (Create puts it on). */
    @SuppressWarnings("deprecation")
    public static GelContents of(FluidStack fluid, int buckets) {
        return new GelContents(fluid.getFluid().builtInRegistryHolder(),
            fluid.getComponentChanges().forget(type -> type == AllDataComponents.FLUID_MAX_CAPACITY), buckets);
    }

    public Size size() {
        return buckets <= 1 ? Size.SMALL : buckets <= 4 ? Size.MEDIUM : Size.LARGE;
    }

    public boolean full() {
        return buckets >= MAX_BUCKETS;
    }

    public GelContents withBuckets(int buckets) {
        return new GelContents(fluid, components, buckets);
    }

    public FluidStack toStack() {
        return new FluidStack(fluid, buckets * BUCKET, components);
    }

    /** The same fluid, with the same components (a potion's effect), whatever the amount. */
    public boolean holds(FluidStack other) {
        return FluidStack.areFluidsAndComponentsEqualIgnoreCapacity(toStack(), other);
    }
}
