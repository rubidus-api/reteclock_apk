package com.reteclock.core;

import java.util.Map;

/**
 * What storing a value does besides storing it (RFC-0019, finding 8).
 *
 * The settings screens call setters that carry these effects; the web form and an import write
 * the values directly, so they ask here and do the same after their own commit. Which key has
 * which effect is written in {@link SettingKeys}.
 */
public final class SettingEffects {
    private SettingEffects() {
    }

    /** A timer switched off forgets its run, so switching it on later starts afresh. */
    public static boolean forgetsRun(Map<String, String> stored) {
        for (Map.Entry<String, String> e : stored.entrySet()) {
            SettingKeys.Key key = SettingKeys.exact(e.getKey());
            if (key != null && key.effect() == SettingKeys.FORGETS_RUN_WHEN_OFF
                    && "false".equals(e.getValue())) {
                return true;
            }
        }
        return false;
    }

    /** A new sleep schedule drops a press measured against the old edges. */
    public static boolean dropsSleepPress(Map<String, String> stored) {
        return SettingKeys.any(stored.keySet(), SettingKeys.DROPS_SLEEP_PRESS);
    }
}
