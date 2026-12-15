package io.github.soryyyn.elsewhere.rift;

/** Which way items go through a Gloam Rift. */
public enum RiftDirection {
    BOTH, SEND, RECEIVE;

    public boolean sends() {
        return this != RECEIVE;
    }

    public boolean receives() {
        return this != SEND;
    }
}
