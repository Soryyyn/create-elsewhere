package io.github.soryyyn.elsewhere.client.depths.pressure.keg;

import com.mojang.serialization.MapCodec;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.keg.VoidKegItem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** How full a Void Keg is, 0 to 1: picks how high its level stands (items/void_keg.json). */
public record KegFill() implements RangeSelectItemModelProperty {
    public static final Identifier ID = CreateElsewhere.asResource("keg_fill");
    public static final MapCodec<KegFill> MAP_CODEC = MapCodec.unit(new KegFill());

    @Override
    public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        return VoidKegItem.full(stack);
    }

    @Override
    public MapCodec<KegFill> type() {
        return MAP_CODEC;
    }
}
