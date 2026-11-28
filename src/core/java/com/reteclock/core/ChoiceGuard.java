package com.reteclock.core;

/**
 * Tells a choice from a spinner's own report (RFC-0019, finding 13).
 *
 * Android calls a spinner's listener once when it is laid out, for the position set in code. That
 * position is the fallback when the stored value is not on the list (a font whose file is gone, a
 * slide time from a hand-written file), and writing it back would replace the stored value with
 * the fallback. Only a position different from the last one is a choice.
 */
public final class ChoiceGuard {
    private int last;

    public ChoiceGuard(int setInCode) {
        last = setInCode;
    }

    /** Whether this callback is a choice to store; remembers the position either way. */
    public boolean take(int position) {
        boolean chosen = position != last;
        last = position;
        return chosen;
    }
}
