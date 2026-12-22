package io.github.soryyyn.elsewhere.mixin;

import com.zurrtum.create.content.contraptions.TranslatingContraption;
import java.util.Set;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TranslatingContraption.class)
public interface TranslatingContraptionAccessor {
    @Accessor("cachedColliders")
    void create_elsewhere$setCachedColliders(Set<BlockPos> colliders);
}
