package com.reteclock.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Every stored setting, named once (RFC-0019 phase 4, R150).
 *
 * <p>A setting used to be written down in four lists: the file format's {@code KNOWN} rows in
 * {@link SettingsIni}, its families and its device-only keys there, the web form's fields with
 * their ranges and choices in {@link WebSettings}, and the side effects in {@link SettingEffects}.
 * Nothing but a test held them together. They are one table now, and those classes read it.
 *
 * <p>One row says of a key: its kind; the page of the settings file it belongs to (none for a key
 * that never travels in the file); whether it is a web field, and if so its page there, its range
 * or its choices, and whether the form may change it or an import bring it; whether it belongs to
 * this device alone; and what storing it does besides storing it.
 *
 * <p>What is not here, on purpose: a key's default and its value in force are the
 * {@code Settings} accessors' (some are computed: the chosen colour under a theme, the sun's
 * rules), so {@code Settings.everything()} still asks each accessor and T155 checks it writes
 * every row of the file; the web form's label is the key itself, written out by the page; and the
 * shape of a text value (a bell line, a timer preset) is checked by {@link WebSettings}, by key.
 *
 * <p>The order of the rows is the order of the file and of the web form: do not sort them.
 */
public final class SettingKeys {
    public static final char BOOLEAN = 'b';
    public static final char INT = 'i';
    public static final char LONG = 'l';
    public static final char STRING = 's';

    /** The fields that each have a font and four styles of their own (font_hour, text_bold_hour). */
    public static final String[] FONT_ROLES = {"hour", "minute", "meridiem", "second", "weekday",
        "month_day", "year", "quote", "calendar_title", "calendar_weekday", "calendar_day"};

    /** What storing a value does besides storing it. */
    public static final int NO_EFFECT = 0;
    /** {@code timer_on=false} forgets the timer's run, so switching it on later starts afresh. */
    public static final int FORGETS_RUN_WHEN_OFF = 1;
    /** Any change drops a sleep press measured against the old schedule's edges. */
    public static final int DROPS_SLEEP_PRESS = 2;

    /** One key, or one family of keys sharing a prefix. */
    public static final class Key {
        public final String name;
        public final char kind;
        /** Its page of the settings file, or null when it is never written to the file. */
        public final String section;
        /** Whether this row is a prefix ({@code font_}) rather than a whole key. */
        public final boolean family;
        boolean local;
        boolean web;
        String webPage;
        boolean editable = true;
        boolean importable = true;
        long min = Integer.MIN_VALUE;
        long max = Integer.MAX_VALUE;
        String[] choices;
        int effect = NO_EFFECT;

        Key(String name, char kind, String section, boolean family) {
            this.name = name;
            this.kind = kind;
            this.section = section;
            this.family = family;
        }

        /** Belongs to this device and is never carried to another. */
        public boolean local() {
            return local;
        }

        /** Has a field on the web form. */
        public boolean web() {
            return web;
        }

        /** The web form's page for it. */
        public String webPage() {
            return webPage;
        }

        /** The web form shows it but may not change it. */
        public boolean editable() {
            return editable;
        }

        /** An import (the web's or a package's settings file) may bring it. */
        public boolean importable() {
            return importable;
        }

        public long min() {
            return min;
        }

        public long max() {
            return max;
        }

        /** The values allowed, or null for a range. */
        public String[] choices() {
            return choices == null ? null : choices.clone();
        }

        public int effect() {
            return effect;
        }

        Key range(long low, long high) {
            min = low;
            max = high;
            return this;
        }

        Key choose(int... values) {
            choices = new String[values.length];
            for (int i = 0; i < values.length; i++) {
                choices[i] = String.valueOf(values[i]);
            }
            return this;
        }

        /** Read and shown, never changed from the web: an old name, or one a page decides. */
        Key fixed() {
            editable = false;
            return this;
        }

        Key does(int what) {
            effect = what;
            return this;
        }
    }

    private static final List<Key> ROWS = new ArrayList<Key>();
    private static final List<Key> FAMILIES = new ArrayList<Key>();
    /** The concrete web fields the families expand to, in the web form's order. */
    private static final List<Key> WEB = new ArrayList<Key>();

    static {
        // ---- The clock ----
        file("show_seconds", BOOLEAN, "clock");
        file("date_style", INT, "clock").range(0, 2);
        file("quote_on", BOOLEAN, "clock");
        file("clock_only", BOOLEAN, "clock");
        file("clock_blink_colon", BOOLEAN, "clock");
        file("clock_hour12", BOOLEAN, "clock");
        file("clock_padding", INT, "clock").range(0, 127);
        file("safe_area", BOOLEAN, "clock");
        file("editor_background", BOOLEAN, "clock");
        file("clock_only_marker", BOOLEAN, "clock");
        file("colors_from_theme", BOOLEAN, "clock");
        file("burn_in_shift", BOOLEAN, "clock");
        file("oled_care", BOOLEAN, "clock");
        file("speak_time", BOOLEAN, "clock");
        file("speak_hour", BOOLEAN, "clock");
        file("spoken_time_style", INT, "clock").range(0, 1);
        file("spoken_template_on", BOOLEAN, "clock");
        file("spoken_template", STRING, "clock");
        file("spoken_names_on", BOOLEAN, "clock");
        file("screen_turn", INT, "clock").range(0, 3);
        file("tts_language", STRING, "clock");
        file("time_percent_wide", INT, "clock").range(20, 90);
        file("time_percent_tall", INT, "clock").range(20, 90);
        file("text_color", INT, "clock");
        file("background_color", INT, "clock");
        file("clock_noon_style", INT, "clock").range(0, 3);
        file("clock_midnight_style", INT, "clock").range(0, 4);
        file("markers", STRING, "clock");
        file("date_order", STRING, "clock");
        file("layouts", STRING, "clock");
        file("layout_slides", STRING, "clock");
        file("layout_swipe", STRING, "clock");
        file("sleep_button", BOOLEAN, "clock");
        file("sleep_brightness", INT, "clock").range(-1, 100);
        file("sleep_no_background", BOOLEAN, "clock");
        file("sleep_hide_timer", BOOLEAN, "clock");
        file("sleep_scheduled", BOOLEAN, "clock").does(DROPS_SLEEP_PRESS);
        file("sleep_days", INT, "clock").range(0, 127).does(DROPS_SLEEP_PRESS);
        file("sleep_start", INT, "clock").range(0, 1439).does(DROPS_SLEEP_PRESS);
        file("sleep_end", INT, "clock").range(0, 1439).does(DROPS_SLEEP_PRESS);
        file("start_when_charging", BOOLEAN, "clock");
        file("stay_unlocked", BOOLEAN, "clock");
        file("direct_start", BOOLEAN, "clock");

        // ---- Fonts ----
        // The one font of the versions before every field had its own: only ever read.
        file("font", STRING, "fonts").fixed();

        // ---- Pictures ----
        file("background_fit", INT, "pictures").range(0, 5);
        file("background_still_seconds", INT, "pictures")
                .choose(5, 10, 30, 60, 300, 1800, 3600, 21600, 86400);
        file("background_fade", BOOLEAN, "pictures");
        file("background_wallpaper", BOOLEAN, "pictures");
        file("background_order_mode", INT, "pictures").range(0, 5);
        file("background_order", STRING, "pictures");
        // The single picture of the versions before the pools: only ever read.
        file("foreground", STRING, "pictures").fixed();
        file("pool_background", STRING, "pictures");
        file("pool_text", STRING, "pictures");

        // ---- Sounds (and the sun the bells follow) ----
        file("sound_clips", STRING, "sounds");
        file("bells", STRING, "sounds");
        file("bells_on", BOOLEAN, "sounds");
        file("sound_mute_all", BOOLEAN, "sounds");
        file("sun_latitude", STRING, "sounds");
        file("sun_longitude", STRING, "sounds");
        file("sun_place", STRING, "sounds");
        // Decided by the method chosen; the web shows it.
        file("sun_twilight", INT, "sounds").choose(6, 12, 15, 17, 18, 19).fixed();
        file("sun_shadow", INT, "sounds").choose(1, 2);
        file("sun_high_rule", INT, "sounds").range(0, 4);
        file("sun_dawn_tenths", INT, "sounds").range(0, 300);
        file("sun_dusk_tenths", INT, "sounds").range(0, 300);
        file("sun_dusk_minutes", INT, "sounds").range(0, 240);
        file("sun_evening_tenths", INT, "sounds").range(0, 300);
        file("sun_night_to_dawn", BOOLEAN, "sounds");
        file("sun_show_names", BOOLEAN, "sounds");
        file("sun_method", INT, "sounds").range(0, SunMethods.all().length - 1);
        file("sun_method_chosen", BOOLEAN, "sounds").fixed();

        // ---- The timer ----
        file("timer_on", BOOLEAN, "timer").does(FORGETS_RUN_WHEN_OFF);
        file("timer_presets", STRING, "timer");
        file("timer_chosen", INT, "timer").range(0, 99);
        file("timer_alert", INT, "timer").range(0, 2).fixed();
        file("timer_hidden", BOOLEAN, "timer");
        file("timer_log", BOOLEAN, "timer");
        file("timer_log_ceiling_mb", INT, "timer").range(2, 100);
        file("timer_log_floor_mb", INT, "timer").range(1, 99);
        file("timer_keys_on", BOOLEAN, "timer");
        file("timer_while_locked", BOOLEAN, "timer");
        file("timer_keys_start_pause", STRING, "timer");
        file("timer_keys_stop", STRING, "timer");

        // ---- Time and date ----
        file("calendar_on", BOOLEAN, "timedate");
        // Replaced by calendar_week_start: only ever read.
        file("calendar_week_monday", BOOLEAN, "timedate").fixed();
        file("calendar_header", INT, "timedate").range(0, 2);
        file("calendar_system", INT, "timedate").range(0, Calendars.COUNT - 1);
        file("calendar_week_start", INT, "timedate").range(0, 6);
        file("calendar_gregorian_badge", BOOLEAN, "timedate");
        file("calendar_hijri_offset", INT, "timedate").range(-2, 2);
        file("time_source", INT, "timedate").range(0, 1);
        file("time_utc_offset", INT, "timedate").range(-840, 840);
        file("time_dst_preset", INT, "timedate").range(0, 4);
        file("time_dst_custom", STRING, "timedate");

        // ---- On the web form, never in the file: chosen on this device, for this device ----
        webOnly("wake_on", BOOLEAN, "experiments");
        webOnly("tts_engine", STRING, "clock").local = true;
        webOnly("image_quality", INT, "pictures").range(0, 2);

        // ---- This device's own record, never carried and never on the web ----
        local("timer_run_origin");
        local("timer_run_paused_at");
        local("timer_run_preset");
        local("voice_init");
        local("voice_lang");
        local("run_unfinished");
        local("safe_notice");
        local("hint_seen");
        local("pool_migrated");

        // ---- Families: one key per field, per calendar, per phone mode and sound ----
        family("font_", STRING, "fonts");
        family("text_bold_", BOOLEAN, "fonts");
        family("text_italic_", BOOLEAN, "fonts");
        family("text_underline_", BOOLEAN, "fonts");
        family("text_outline_", BOOLEAN, "fonts");
        family("calendar_system_names_", INT, "timedate");
        family("calendar_system_weekdays_", INT, "timedate");
        family("names_months_", STRING, "timedate");
        family("names_weekdays_", STRING, "timedate");
        family("spoken_months_", STRING, "clock");
        family("spoken_weekdays_", STRING, "clock");
        // SoundLevels: one per phone mode and kind, e.g. sound_level_vibrate_bells.
        family("sound_level_", INT, "sounds");
        family("sound_mute_", BOOLEAN, "sounds");
        family("sound_buzz_", BOOLEAN, "sounds");

        // ---- The families' keys the web form lists, in its order ----
        for (String role : FONT_ROLES) {
            member("font_", role);
            member("text_bold_", role);
            member("text_italic_", role);
            member("text_underline_", role);
            member("text_outline_", role);
        }
        for (int c = 0; c < Calendars.COUNT; c++) {
            member("calendar_system_names_", String.valueOf(c)).range(0, Calendars.styleCount(c) - 1);
            member("calendar_system_weekdays_", String.valueOf(c))
                    .range(0, Calendars.weekdayStyleCount(c) - 1);
            member("names_months_", String.valueOf(c));
            member("names_weekdays_", String.valueOf(c));
            member("spoken_months_", String.valueOf(c));
            member("spoken_weekdays_", String.valueOf(c));
        }
        for (int m = 0; m < SoundLevels.MODES; m++) {
            for (int k = 0; k < SoundLevels.COUNT; k++) {
                web(SoundLevels.levelKey(m, k), INT, "sounds").range(0, 100);
                web(SoundLevels.muteKey(m, k), BOOLEAN, "sounds");
                if (SoundLevels.canBuzz(k)) {
                    web(SoundLevels.buzzKey(m, k), BOOLEAN, "sounds");
                }
            }
        }
    }

    private SettingKeys() {
    }

    /** A key of the file, and so of the web form. */
    private static Key file(String name, char kind, String section) {
        Key key = new Key(name, kind, section, false);
        key.web = true;
        key.webPage = section;
        ROWS.add(key);
        WEB.add(key);
        return key;
    }

    /** A web field that the file never carries and an import never brings. */
    private static Key webOnly(String name, char kind, String page) {
        Key key = new Key(name, kind, null, false);
        key.web = true;
        key.webPage = page;
        key.importable = false;
        ROWS.add(key);
        WEB.add(key);
        return key;
    }

    private static void local(String name) {
        Key key = new Key(name, STRING, null, false);
        key.local = true;
        ROWS.add(key);
    }

    private static void family(String prefix, char kind, String section) {
        FAMILIES.add(new Key(prefix, kind, section, true));
    }

    /** One key of a family, as the web form lists it. */
    private static Key member(String prefix, String suffix) {
        Key family = familyOf(prefix + suffix);
        return web(prefix + suffix, family.kind, family.section);
    }

    private static Key web(String name, char kind, String page) {
        Key key = new Key(name, kind, page, false);
        key.web = true;
        key.webPage = page;
        WEB.add(key);
        return key;
    }

    /** Every whole key, in order: the file's, then the web's own, then this device's. */
    public static List<Key> rows() {
        return Collections.unmodifiableList(ROWS);
    }

    /** The families, each a prefix. */
    public static List<Key> families() {
        return Collections.unmodifiableList(FAMILIES);
    }

    /** Every web field, whole keys and families' members, in the web form's order. */
    public static List<Key> webFields() {
        return Collections.unmodifiableList(WEB);
    }

    /** The whole key of this name, or null. */
    public static Key exact(String name) {
        if (name == null) {
            return null;
        }
        for (int i = 0; i < ROWS.size(); i++) {
            if (ROWS.get(i).name.equals(name)) {
                return ROWS.get(i);
            }
        }
        return null;
    }

    /**
     * The family a key belongs to, or null. The longest prefix wins:
     * {@code calendar_system_names_3} is a family's, {@code calendar_system} is not.
     */
    public static Key familyOf(String name) {
        if (name == null) {
            return null;
        }
        Key best = null;
        for (int i = 0; i < FAMILIES.size(); i++) {
            Key f = FAMILIES.get(i);
            if (name.startsWith(f.name) && name.length() > f.name.length()
                    && (best == null || f.name.length() > best.name.length())) {
                best = f;
            }
        }
        return best;
    }

    /** Whether any of these stored keys has this effect. */
    public static boolean any(Iterable<String> keys, int effect) {
        for (String name : keys) {
            Key key = exact(name);
            if (key != null && key.effect == effect) {
                return true;
            }
        }
        return false;
    }
}
