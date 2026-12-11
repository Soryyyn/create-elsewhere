package io.github.soryyyn.sticky.client.ooze;

/** A living entity's render state, told whether to draw it as an ooze copy (added by a mixin). */
public interface OozeRenderState {
    boolean create_sticky$ooze();

    void create_sticky$setOoze(boolean ooze);
}
