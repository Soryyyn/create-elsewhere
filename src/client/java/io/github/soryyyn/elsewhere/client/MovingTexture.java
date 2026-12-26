package io.github.soryyyn.elsewhere.client;

import com.zurrtum.create.client.catnip.render.QuadRenderHelper;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import net.minecraft.client.Minecraft;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;

/**
 * An animated block texture on a part that a renderer or Flywheel draws. Sodium stops the animated textures it does not see
 * in use, and it does not see those: they have to be reported every frame they show.
 */
public record MovingTexture(Identifier sprite) {
    public static MovingTexture block(String name) {
        return new MovingTexture(CreateElsewhere.asResource("block/" + name));
    }

    public void shows() {
        QuadRenderHelper.markSpriteActive(Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).getSprite(sprite));
    }
}
