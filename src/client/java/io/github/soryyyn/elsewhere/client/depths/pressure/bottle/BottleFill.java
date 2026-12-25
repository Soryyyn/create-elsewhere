package io.github.soryyyn.elsewhere.client.depths.pressure.bottle;

import com.mojang.serialization.MapCodec;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.bottle.VacuumBottleItem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** How full a Vacuum Bottle is, 0 to 1: picks how high its float stands (items/vacuum_bottle.json). */
public record BottleFill() implements RangeSelectItemModelProperty {
    public static final Identifier ID = CreateElsewhere.asResource("bottle_fill");
    public static final MapCodec<BottleFill> MAP_CODEC = MapCodec.unit(new BottleFill());

    @Override
    public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        return VacuumBottleItem.full(stack);
    }

    @Override
    public MapCodec<BottleFill> type() {
        return MAP_CODEC;
    }
}
