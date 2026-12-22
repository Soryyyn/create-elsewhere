package io.github.soryyyn.elsewhere.client.unstablematter;

/** A living entity's render state, told whether to draw it as an unstable copy (added by a mixin). */
public interface UnstableMatterRenderState {
    boolean create_elsewhere$unstableMatter();

    void create_elsewhere$setUnstableMatter(boolean unstableMatter);
}
