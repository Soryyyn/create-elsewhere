package io.github.soryyyn.elsewhere.gametest;

/** Lets the client believe that the world around it is never drawn completely, like on a slow computer. */
public final class SlowLoad {
    public static volatile boolean on;

    private SlowLoad() {
    }
}
