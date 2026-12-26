package io.github.soryyyn.elsewhere.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Hotbar, hand, chat and goggle text, which the tests leave out of their pictures. */
final class Hud {
    /** Create fades goggle text in over 24 ticks. */
    private static final int FADES_IN = 30;

    private Hud() {
    }

    /** One picture that has them. */
    static void shot(ClientGameTestContext context, String name) {
        context.runOnClient(mc -> mc.gui.hud.toggle());
        context.waitTicks(FADES_IN);
        context.takeScreenshot(name);
        context.runOnClient(mc -> mc.gui.hud.toggle());
    }
}
