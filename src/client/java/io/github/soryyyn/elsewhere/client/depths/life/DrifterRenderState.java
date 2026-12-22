package io.github.soryyyn.elsewhere.client.depths.life;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class DrifterRenderState extends LivingEntityRenderState {
    /** Keeps those of one kind from moving in step. */
    public float phase;
    /** How far it leans into a turn, in degrees. */
    public float roll;
    /** How far its mouth is open, from 0 to 1. */
    public float jaw;
    /** How far it has thrown its lamp back to bite, from 0 to 1. */
    public float bite;
    /** How many ticks ago its bell last closed. */
    public float beat;
    /** Whether what glows on it does. */
    public boolean lit;
}
