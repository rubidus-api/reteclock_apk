package com.reteclock.core;

import java.util.Map;

/**
 * What storing a value does besides storing it (RFC-0019, finding 8).
 *
 * The settings screens call setters that carry these effects; the web form and an import write
 * the values directly, so they ask here and do the same after their own commit.
 */
public final class SettingEffects {
    private static final String[] SCHEDULE = {"sleep_scheduled", "sleep_days", "sleep_start", "sleep_end"};

    private SettingEffects() {
    }

    /** A timer switched off forgets its run, so switching it on later starts afresh. */
    public static boolean forgetsRun(Map<String, String> stored) {
        return "false".equals(stored.get("timer_on"));
    }

    /** A new sleep schedule drops a press measured against the old edges. */
    public static boolean dropsSleepPress(Map<String, String> stored) {
        for (String key : SCHEDULE) {
            if (stored.containsKey(key)) {
                return true;
            }
        }
        return false;
    }
}
