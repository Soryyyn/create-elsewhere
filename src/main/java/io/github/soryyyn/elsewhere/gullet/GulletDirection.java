package io.github.soryyyn.elsewhere.gullet;

/** Which way items go through a Gloam Gullet. */
public enum GulletDirection {
    BOTH, SEND, RECEIVE;

    public boolean sends() {
        return this != RECEIVE;
    }

    public boolean receives() {
        return this != SEND;
    }
}
