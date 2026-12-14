package io.github.soryyyn.elsewhere.client.gloam;

/** A living entity's render state, told whether to draw it as a gloam copy (added by a mixin). */
public interface GloamRenderState {
    boolean create_elsewhere$gloam();

    void create_elsewhere$setGloam(boolean gloam);
}
