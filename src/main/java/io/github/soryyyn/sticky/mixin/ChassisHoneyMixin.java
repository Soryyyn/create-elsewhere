package io.github.soryyyn.sticky.mixin;

import com.zurrtum.create.content.contraptions.chassis.AbstractChassisBlock;
import io.github.soryyyn.sticky.registry.StickyItems;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Honey sticks, slime bounces: a chassis side turns sticky with a Honey Blob (or Super Glue, as before), not a
 * slimeball, and the crumbs that fly off are honey.
 */
@Mixin(AbstractChassisBlock.class)
public abstract class ChassisHoneyMixin {
    @Redirect(method = "useItemOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean createSticky$honeyBlob(ItemStack stack, TagKey<Item> slimeBalls) {
        return stack.is(StickyItems.HONEY_BLOB);
    }

    @ModifyArg(method = "useItemOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;"
        + "addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"), index = 0)
    private ParticleOptions createSticky$honeyCrumbs(ParticleOptions slime) {
        return new ItemParticleOption(ParticleTypes.ITEM, StickyItems.HONEY_BLOB);
    }
}
