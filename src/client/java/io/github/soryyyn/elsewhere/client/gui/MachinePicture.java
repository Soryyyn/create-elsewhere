package io.github.soryyyn.elsewhere.client.gui;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

/** One of our machines in 3D and at work, on a screen. As big as Create's Mechanical Mixer on its JEI page. */
public record MachinePicture(Matrix3x2f pose, Machine machine, int x0, int y0, ScreenRectangle bounds) implements PictureInPictureRenderState {
    public enum Machine {
        /** A Decompressor over a Basin. */
        DECOMPRESSOR(80),
        CLONING_CHAMBER(36);

        private static final int WIDTH = 30;
        private final int height;

        Machine(int height) {
            this.height = height;
        }
    }

    public MachinePicture(Matrix3x2f pose, Machine machine, int x, int y) {
        this(pose, machine, x, y, new ScreenRectangle(x, y, Machine.WIDTH, machine.height).transformMaxBounds(pose));
    }

    @Override
    public int x1() {
        return x0 + Machine.WIDTH;
    }

    @Override
    public int y1() {
        return y0 + machine.height;
    }

    @Override
    public float scale() {
        return 23;
    }

    @Override
    public @Nullable ScreenRectangle scissorArea() {
        return null;
    }
}
