package io.github.soryyyn.sticky.bumper;

/**
 * A machine moving a contraption (a piston, pulley or bearing) or a gantry contraption that can bounce off a Slime
 * Bumper: whether it bounced, and which way it goes now.
 */
public interface Bouncing {
    /** Not bounced. */
    int NONE = 0;
    /** Bounced and going the way its shaft drives it again. */
    int ONWARD = 1;
    /** Bounced and going against the way its shaft drives it. */
    int BACK = -1;

    int create_sticky$bounce();

    void create_sticky$setBounce(int bounce);

    /** The next way after bouncing off a bumper. */
    static int off(int bounce) {
        return bounce == BACK ? ONWARD : BACK;
    }
}
