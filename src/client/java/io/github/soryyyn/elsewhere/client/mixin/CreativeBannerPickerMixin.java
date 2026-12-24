package io.github.soryyyn.elsewhere.client.mixin;

import io.github.soryyyn.elsewhere.client.CreativeBanner;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The creative screen fills its slots from the item list each time it scrolls (also right after it fills the list):
 * in the mod's tab the list first gets an empty row over each section, for the banners, and they learn the row in view.
 */
@Mixin(CreativeModeInventoryScreen.ItemPickerMenu.class)
public abstract class CreativeBannerPickerMixin {
    @Shadow
    @Final
    public NonNullList<ItemStack> items;

    @Shadow
    protected abstract int getRowIndexForScroll(float scrollOffs);

    @Inject(method = "scrollTo", at = @At("HEAD"))
    private void createElsewhere$makeRoom(float scrollOffs, CallbackInfo ci) {
        boolean ours = CreativeBanner.isOurTab(CreativeModeInventoryScreenAccessor.createElsewhere$selectedTab());
        if (ours)
            CreativeBanner.makeRoom(items);
        CreativeBanner.scrolledRow = ours ? getRowIndexForScroll(scrollOffs) : -1;
    }
}
