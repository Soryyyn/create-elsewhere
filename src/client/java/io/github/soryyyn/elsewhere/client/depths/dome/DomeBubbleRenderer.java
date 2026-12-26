package io.github.soryyyn.elsewhere.client.depths.dome;

import io.github.soryyyn.elsewhere.client.unstablematter.UnstableMatterRenderTypes;
import io.github.soryyyn.elsewhere.depths.dome.Domes;
import io.github.soryyyn.elsewhere.depths.dome.Domes.Dome;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.phys.Vec3;

/**
 * The bubbles of Void Domes, also those on contraptions: made of whole blocks, clear in the middle and bright at the rim, like soap.
 * Those that meet are one: no walls inside, and one skin.
 */
public final class DomeBubbleRenderer {
    private DomeBubbleRenderer() {
    }

    public static void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(DomeBubbleRenderer::draw);
    }

    private static void draw(LevelRenderContext context) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null)
            return;
        float partial = context.levelState().worldPartialTicks;
        float time = (minecraft.level.getGameTime() % 24000 + partial) * 0.05f;
        Vec3 camera = context.levelState().cameraRenderState.pos;
        Frustum view = context.levelState().cameraRenderState.cullFrustum;
        List<Dome> domes = Domes.in(minecraft.level).stream().map(dome -> dome.between(partial)).filter(dome -> dome.radius() > 0.01).toList();
        for (Dome dome : domes) {
            BubbleSkin skin = BubbleSkin.of(dome, domes);
            Vec3 middle = dome.middle();
            context.submitNodeCollector().submitCustomGeometry(context.poseStack(), UnstableMatterRenderTypes.BLOCKS_OF_LIGHT, (pose, buffer) ->
                skin.draw(pose, buffer, middle.subtract(camera), time, null, box -> view.isVisible(box.move(middle))));
        }
    }
}
