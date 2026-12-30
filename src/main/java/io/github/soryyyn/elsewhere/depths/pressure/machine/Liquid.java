package io.github.soryyyn.elsewhere.depths.pressure.machine;

import com.zurrtum.create.AllFluids;
import com.zurrtum.create.content.fluids.potion.PotionFluidHandler;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;

/** What a Condenser cooks. The thinner the air a liquid leaves, the stronger the vacuum. */
public enum Liquid implements StringRepresentable {
    WATER(1, 0xE6EBEE),
    SLOW_FALLING(4, 0xFFC09A, Potions.SLOW_FALLING, Potions.LONG_SLOW_FALLING),
    WIND_CHARGING(6, 0x9DB4FF, Potions.WIND_CHARGED);

    /** Of the vacuum it makes. */
    public final int strength;
    /** The colour of its steam. */
    public final int steam;
    private final List<Holder<Potion>> potions;

    @SafeVarargs
    Liquid(int strength, int steam, Holder<Potion>... potions) {
        this.strength = strength;
        this.steam = steam;
        this.potions = List.of(potions);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static @Nullable Liquid of(FluidStack fluid) {
        if (fluid.getFluid().isSame(Fluids.WATER))
            return WATER;
        if (!fluid.getFluid().isSame(AllFluids.POTION))
            return null;
        PotionContents contents = fluid.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        for (Liquid liquid : values())
            if (liquid.potions.stream().anyMatch(contents::is))
                return liquid;
        return null;
    }

    /** What is in a bottle, if a Condenser cooks it. */
    public static @Nullable Liquid of(ItemStack bottle) {
        return PotionFluidHandler.isPotionItem(bottle) ? of(PotionFluidHandler.getFluidFromPotionItem(bottle)) : null;
    }
}
