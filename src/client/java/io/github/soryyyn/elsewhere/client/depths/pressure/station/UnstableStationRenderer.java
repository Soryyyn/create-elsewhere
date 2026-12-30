package io.github.soryyyn.elsewhere.client.depths.pressure.station;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zurrtum.create.client.content.trains.station.StationRenderer;
import com.zurrtum.create.content.trains.station.StationBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.station.UnstableStationBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Create's flag and all, and the windows: dark while the station holds no Stabilized Matter, and shining while it sends or gets a train. */
public class UnstableStationRenderer extends StationRenderer {
    private static final int DARK = 0xFF110E1C, RIM = 0x7F58EA;
    private static final double PIXEL = 1 / 16.0, OFF = 0.006;

    public UnstableStationRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public StationRenderState createRenderState() {
        return new Windows();
    }

    @Override
    public void extractRenderState(StationBlockEntity be, StationRenderState state, float partial, Vec3 camera, @Nullable CrumblingOverlay cracks) {
        super.extractRenderState(be, state, partial, camera, cracks);
        if (!(state instanceof Windows windows) || !(be instanceof UnstableStationBlockEntity station) || be.getLevel() == null)
            return;
        windows.empty = station.matter().pieces() == 0;
        windows.glow = StationGlow.of(GlobalPos.of(be.getLevel().dimension(), be.getBlockPos()), partial);
    }

    @Override
    public void submit(StationRenderState state, PoseStack poses, SubmitNodeCollector queue, CameraRenderState camera) {
        super.submit(state, poses, queue, camera);
        if (!(state instanceof Windows windows))
            return;
        if (windows.empty && windows.glow < 1)
            queue.submitCustomGeometry(poses, MatterQuads.LIT, (pose, buffer) -> each((corner, across, down, picture) ->
                MatterQuads.quad(pose, buffer, MatterQuads.plain(), corner, across, down, 0, 0, 1, 1, DARK, state.lightCoords)));
        if (windows.glow > 0)
            queue.submitCustomGeometry(poses, MatterQuads.SHINES, (pose, buffer) -> each((corner, across, down, picture) -> shine(pose, buffer, corner, across, down, picture, windows.glow)));
    }

    private static void shine(PoseStack.Pose pose, VertexConsumer buffer, Vec3 corner, Vec3 across, Vec3 down, int picture, float glow) {
        Vec3 out = down.cross(across).normalize().scale(OFF / 2), start = corner.add(out), side = across.normalize().scale(PIXEL), below = down.normalize().scale(PIXEL);
        float u = (float) (across.length() / PIXEL / 16), v = (float) (down.length() / PIXEL / 16);
        MatterQuads.quad(pose, buffer, MatterQuads.matter(picture), start, across, down, 0.25F, 0.25F, 0.25F + u, 0.25F + v, ARGB.color(glow, 0xFFFFFF), -1);
        int rim = ARGB.color(glow, RIM);
        Vec3 wide = across.add(side.scale(2));
        MatterQuads.quad(pose, buffer, MatterQuads.plain(), start.subtract(side).subtract(below), wide, below, 0, 0, 1, 1, rim, -1);
        MatterQuads.quad(pose, buffer, MatterQuads.plain(), start.subtract(side).add(down), wide, below, 0, 0, 1, 1, rim, -1);
        MatterQuads.quad(pose, buffer, MatterQuads.plain(), start.subtract(side), side, down, 0, 0, 1, 1, rim, -1);
        MatterQuads.quad(pose, buffer, MatterQuads.plain(), start.add(across), side, down, 0, 0, 1, 1, rim, -1);
    }

    /** The windows as they are on the station's picture: six by five pixels on each side, four by four in the lid. */
    private static void each(Window does) {
        Vec3 middle = new Vec3(0.5, 0, 0.5), down = new Vec3(0, -5 * PIXEL, 0);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Vec3 out = side.getUnitVec3(), across = side.getCounterClockWise().getUnitVec3();
            does.at(middle.add(out.scale(7 * PIXEL + OFF)).subtract(across.scale(3 * PIXEL)).add(0, 10 * PIXEL, 0), across.scale(6 * PIXEL), down, side.get2DDataValue());
        }
        does.at(new Vec3(6 * PIXEL, 13 * PIXEL + OFF, 6 * PIXEL), new Vec3(4 * PIXEL, 0, 0), new Vec3(0, 0, 4 * PIXEL), 4);
    }

    private interface Window {
        void at(Vec3 corner, Vec3 across, Vec3 down, int picture);
    }

    private static final class Windows extends StationRenderState {
        private boolean empty;
        private float glow;
    }
}
