package com.reteclock.core.layout;

import com.reteclock.core.CivilTime;

/** Graphical fields use the existing layout role to carry their per-box seconds choice. */
public final class ClockFace {
    public static final String ANALOG = "analog";
    public static final String ANALOG_SECONDS = "analog_seconds";
    public static final String FLIP = "flip";
    public static final String FLIP_SECONDS = "flip_seconds";
    public static final int TURN_MS = 320;

    private ClockFace() {}

    public static boolean analog(String role) {
        return ANALOG.equals(role) || ANALOG_SECONDS.equals(role);
    }

    public static boolean flip(String role) {
        return FLIP.equals(role) || FLIP_SECONDS.equals(role);
    }

    public static boolean isFace(String role) {
        return analog(role) || flip(role);
    }

    public static boolean seconds(String role) {
        return ANALOG_SECONDS.equals(role) || FLIP_SECONDS.equals(role);
    }

    public static String withSeconds(String role, boolean enabled) {
        if (analog(role)) return enabled ? ANALOG_SECONDS : ANALOG;
        if (flip(role)) return enabled ? FLIP_SECONDS : FLIP;
        return role;
    }

    public static float minuteDegrees(CivilTime t) {
        return t.minute * 6f + t.second / 10f;
    }

    public static float hourDegrees(CivilTime t) {
        return (t.hour % 12) * 30f + minuteDegrees(t) / 12f;
    }

    /** Moving a corner keeps the opposite corner fixed and clamps both axes to the screen. */
    public static float[] resizeSquare(float[] r, int grip, float dx, float dy,
            float w, float h, float least) {
        if (grip == Grab.INSIDE || grip == Grab.NONE) {
            return Grab.apply(r, grip, dx, dy, w, h, least);
        }
        boolean left = grip == Grab.TOP_LEFT || grip == Grab.BOTTOM_LEFT;
        boolean top = grip == Grab.TOP_LEFT || grip == Grab.TOP_RIGHT;
        float fixedX = left ? r[0] + r[2] : r[0];
        float fixedY = top ? r[1] + r[3] : r[1];
        float change = Math.abs(dx) >= Math.abs(dy) ? (left ? -dx : dx) : (top ? -dy : dy);
        float available = Math.min(left ? fixedX : w - fixedX, top ? fixedY : h - fixedY);
        float side = Math.min(available, Math.max(least, r[2] + change));
        return new float[] {left ? fixedX - side : fixedX, top ? fixedY - side : fixedY,
                side, side};
    }

    /** Only consecutive readings animate. A new view, time jump or resumed view settles at once. */
    public static final class Flip {
        private long second = Long.MIN_VALUE;
        private int digits;
        private int previous;

        public void reset() { second = Long.MIN_VALUE; }

        public void update(long civilSecond, int reading) {
            if (civilSecond != second || digits != reading) {
                previous = civilSecond == second + 1 ? digits : reading;
                digits = reading;
                second = civilSecond;
            }
        }

        public int digit(int position, boolean before) {
            int divisor = DIVISORS[position];
            return (before ? previous : digits) / divisor % 10;
        }

        public boolean moving(boolean seconds, int millis) {
            return millis < TURN_MS && (seconds ? previous != digits : previous / 100 != digits / 100);
        }

        public static float progress(int millis) {
            return Math.max(0f, Math.min(1f, millis / (float) TURN_MS));
        }

        private static final int[] DIVISORS = {100000, 10000, 1000, 100, 10, 1};
    }
}
