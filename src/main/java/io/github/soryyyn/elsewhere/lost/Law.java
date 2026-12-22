package io.github.soryyyn.elsewhere.lost;

import java.util.Locale;
import org.jspecify.annotations.Nullable;

/** The one strange rule of a thing from the void, which holds as far as that thing reaches. */
public enum Law {
    /** What leaves on one side comes in on the other: {@link Turnback}. */
    TURNBACK,
    /** Do it twice, turn your back, and it goes on: {@link IdleHands}. */
    IDLE_HANDS,
    /** What is built in his dream is gone when he wakes: {@link Sleeper}. */
    SLEEPER;

    public String id() {
        return "create_elsewhere:" + name().toLowerCase(Locale.ROOT);
    }

    static @Nullable Law of(String name) {
        for (Law law : values())
            if (law.id().equals(name))
                return law;
        return null;
    }
}
