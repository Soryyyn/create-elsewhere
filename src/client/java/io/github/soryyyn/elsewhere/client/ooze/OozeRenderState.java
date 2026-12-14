package io.github.soryyyn.elsewhere.client.ooze;

/** A living entity's render state, told whether to draw it as an ooze copy (added by a mixin). */
public interface OozeRenderState {
    boolean create_elsewhere$ooze();

    void create_elsewhere$setOoze(boolean ooze);
}
