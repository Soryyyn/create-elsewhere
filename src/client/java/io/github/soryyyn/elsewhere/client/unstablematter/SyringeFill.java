package io.github.soryyyn.elsewhere.client.unstablematter;

import com.mojang.serialization.MapCodec;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.unstablematter.CloneSamples;
import io.github.soryyyn.elsewhere.unstablematter.Cloning;
import io.github.soryyyn.elsewhere.unstablematter.SamplingSyringeItem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** How full a Sampling Syringe is, 0 to 1: picks its texture (items/sampling_syringe.json). */
public record SyringeFill() implements RangeSelectItemModelProperty {
    public static final Identifier ID = CreateElsewhere.asResource("samples");
    public static final MapCodec<SyringeFill> MAP_CODEC = MapCodec.unit(new SyringeFill());

    @Override
    public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        CloneSamples samples = SamplingSyringeItem.samples(stack);
        return samples == null ? 0 : (float) samples.count() / Cloning.SAMPLES;
    }

    @Override
    public MapCodec<SyringeFill> type() {
        return MAP_CODEC;
    }
}
