package io.github.soryyyn.elsewhere.client.depths.pressure.canister;

import com.mojang.serialization.MapCodec;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.canister.VacuumCanisterItem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** How full a Vacuum Canister is, 0 to 1: picks how high its level stands (items/vacuum_canister.json). */
public record CanisterFill() implements RangeSelectItemModelProperty {
    public static final Identifier ID = CreateElsewhere.asResource("canister_fill");
    public static final MapCodec<CanisterFill> MAP_CODEC = MapCodec.unit(new CanisterFill());

    @Override
    public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        return VacuumCanisterItem.full(stack);
    }

    @Override
    public MapCodec<CanisterFill> type() {
        return MAP_CODEC;
    }
}
