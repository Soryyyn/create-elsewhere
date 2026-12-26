package io.github.soryyyn.elsewhere.client.gui;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.foundation.gui.render.GuiBlockRenderer;
import io.github.soryyyn.elsewhere.client.depths.pressure.machine.DecompressorRenderer;
import io.github.soryyyn.elsewhere.client.unstablematter.CloningChamberRenderer;
import io.github.soryyyn.elsewhere.depths.pressure.machine.DecompressorBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Mth;

/** Draws a {@link MachinePicture}, seen from where Create draws the machines on its JEI pages. */
public class MachinePictureRenderer extends GuiBlockRenderer<MachinePicture> {
    /** Create's pages draw a Basin closer to its machine than the two blocks in the world, and so does ours: the hood has that much less to go. */
    private static final float BASIN_BELOW = 1.65F, HOOD_FALLS = DecompressorRenderer.TRAVELS / 16 - (2 - BASIN_BELOW);
    private static final int PULLS = 50, RESTS = 24;

    @Override
    protected void renderToTexture(MachinePicture picture, PoseStack pose, SubmitNodeCollector collector) {
        pose.scale(1, 1, -1);
        pose.rotateDegrees(Axis.XP, -15.5F);
        pose.rotateDegrees(Axis.YP, 22.5F);
        switch (picture.machine()) {
            case DECOMPRESSOR -> {
                pose.translate(-0.5F, -1.8F, -0.5F);
                pose.scale(1, -1, 1);
                decompressor(pose, collector);
            }
            case CLONING_CHAMBER -> {
                pose.translate(-0.5F, -0.2F, -0.5F);
                pose.scale(1, -1, 1);
                CachedBuffers.block(ElsewhereBlocks.CLONING_CHAMBER.defaultBlockState()).submit(pose, collector);
                CloningChamberRenderer.full(AnimationTickHolder.getRenderTime()).submit(pose, collector);
            }
        }
    }

    private static void decompressor(PoseStack pose, SubmitNodeCollector collector) {
        float falls = DecompressorBlockEntity.FALLS, rises = DecompressorBlockEntity.RISES;
        float time = AnimationTickHolder.getRenderTime(), at = time % (falls + PULLS + rises + RESTS), pulled = (at - falls) / PULLS;
        float down = at < falls ? Mth.square(at / falls) : pulled < 1 ? 1 : 1 - Mth.smoothstep(Math.min(1, (at - falls - PULLS) / rises));
        CachedBuffers.block(PressureMachines.DECOMPRESSOR.defaultBlockState()).submit(pose, collector);
        DecompressorRenderer.hood(down * HOOD_FALLS, pulled > 0 && pulled < 1 ? pulled : 0, time).submit(pose, collector);
        pose.translate(0, -BASIN_BELOW, 0);
        CachedBuffers.block(AllBlocks.BASIN.defaultBlockState()).submit(pose, collector);
    }

    @Override
    protected String getTextureLabel() {
        return "Create: Elsewhere machine";
    }

    @Override
    public Class<MachinePicture> getRenderStateClass() {
        return MachinePicture.class;
    }
}
