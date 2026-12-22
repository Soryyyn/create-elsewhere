package io.github.soryyyn.elsewhere.client.lost;

import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;

/** A doll is its mob in violet. */
public final class DollLook {
    private static final int BODY = 0xFFA78BE0;
    private static final int WOOL = 0xFF6A50A8;
    private static final RenderStateDataKey<Boolean> DOLL = RenderStateDataKey.create(() -> "create_elsewhere doll");

    private DollLook() {
    }

    public static void set(FabricRenderState state, boolean doll) {
        state.setData(DOLL, doll);
    }

    public static int body(FabricRenderState state, int tint) {
        return state.getDataOrDefault(DOLL, false) ? BODY : tint;
    }

    public static int wool(FabricRenderState state, int tint) {
        return state.getDataOrDefault(DOLL, false) ? WOOL : tint;
    }
}
