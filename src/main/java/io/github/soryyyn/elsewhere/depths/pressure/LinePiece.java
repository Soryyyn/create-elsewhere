package io.github.soryyyn.elsewhere.depths.pressure;

/** The block entity of what a run goes through: a vacuum line, or a gauge in it. */
public interface LinePiece {
    Flows flows();
}
