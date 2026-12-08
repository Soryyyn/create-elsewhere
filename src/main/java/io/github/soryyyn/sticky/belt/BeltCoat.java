package io.github.soryyyn.sticky.belt;

import com.mojang.serialization.Codec;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** What a belt is coated with. Honey and slime work the same; they only look different. */
public enum BeltCoat implements StringRepresentable {
    NONE("none"),
    HONEY("honey"),
    SLIME("slime");

    public static final Codec<BeltCoat> CODEC = StringRepresentable.fromEnum(BeltCoat::values);

    private final String name;

    BeltCoat(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The coat this item puts on a belt: a honey bottle or a slimeball, else none. */
    @Nullable
    public static BeltCoat of(ItemStack stack) {
        if (stack.is(Items.HONEY_BOTTLE))
            return HONEY;
        if (stack.is(Items.SLIME_BALL))
            return SLIME;
        return null;
    }

    public SoundEvent sound() {
        return this == SLIME ? SoundEvents.SLIME_BLOCK_PLACE : SoundEvents.HONEY_BLOCK_PLACE;
    }
}
