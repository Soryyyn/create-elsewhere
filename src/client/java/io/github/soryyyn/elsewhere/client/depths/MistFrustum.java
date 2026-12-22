package io.github.soryyyn.elsewhere.client.depths;

/** What the game checks to be in view, which the mist hides a part of. */
public interface MistFrustum {
    void elsewhere$see(VoidMist.Sight sight);
}
