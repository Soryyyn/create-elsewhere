package io.github.soryyyn.sticky.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.content.kinetics.belt.BeltRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModelResolver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Create's own way to draw an item on a belt, for the items under a sticky one. */
@Mixin(BeltRenderer.class)
public interface BeltRendererAccessor {
    @Accessor("itemModelManager")
    ItemModelResolver create_sticky$itemModels();

    @Invoker("renderItem")
    void create_sticky$renderItem(BeltRenderer.BeltRenderState state, BeltRenderer.BeltItemState item, PoseStack ms,
                                  SubmitNodeCollector queue);
}
