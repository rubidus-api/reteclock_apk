package com.reteclock;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;

import com.reteclock.core.ClockDefaults;
import com.reteclock.core.ClockLayout;
import com.reteclock.core.ClockOptions;
import com.reteclock.core.Padding;
import com.reteclock.core.CustomMarkers;
import com.reteclock.core.CustomNames;
import com.reteclock.core.SummerTime;
import com.reteclock.core.FontLibrary;
import com.reteclock.core.ImageFit;
import com.reteclock.core.ImageRoles;
import com.reteclock.core.SlideOrder;

/** The stored settings, and the bridge to the pure-Java {@link ClockOptions}. */
public final class Settings {

    public static final String PREFS = "reteclock";

    public static final String KEY_START_WHEN_CHARGING = "start_when_charging";
    public static final String KEY_SHOW_SECONDS = "show_seconds";
    public static final String KEY_DATE_STYLE = "date_style";
    public static final String KEY_FONT = "font";
    public static final String KEY_BOLD = "text_bold";
    public static final String KEY_ITALIC = "text_italic";
    public static final String KEY_UNDERLINE = "text_underline";
    public static final String KEY_OUTLINE = "text_outline";
    public static final String KEY_HINT_SEEN = "hint_seen";
    public static final String KEY_BACKGROUND_FIT = "background_fit";
    public static final String KEY_BACKGROUND_STILL_SECONDS = "background_still_seconds";
    public static final String KEY_BACKGROUND_FADE = "background_fade";
    public static final String KEY_BACKGROUND_WALLPAPER = "background_wallpaper";
    public static final String KEY_BACKGROUND_ORDER_MODE = "background_order_mode";
    public static final String KEY_BACKGROUND_ORDER = "background_order";
    public static final String KEY_FOREGROUND = "foreground";
    public static final String KEY_TIME_PERCENT_WIDE = "time_percent_wide";
    public static final String KEY_TIME_PERCENT_TALL = "time_percent_tall";
    public static final String KEY_TEXT_COLOR = "text_color";
    public static final String KEY_BACKGROUND_COLOR = "background_color";
    public static final String KEY_RUN_UNFINISHED = "run_unfinished";
    public static final String KEY_SAFE_NOTICE = "safe_notice";
    public static final String KEY_DIRECT_START = "direct_start";
    public static final String KEY_TIMER_ON = "timer_on";
    public static final String KEY_TIMER_PRESETS = "timer_presets";
    public static final String KEY_TIMER_CHOSEN = "timer_chosen";
    public static final String KEY_TIMER_ALERT = "timer_alert";
    public static final String KEY_STAY_UNLOCKED = "stay_unlocked";
    public static final String KEY_TIMER_HIDDEN = "timer_hidden";
    /** How good an animation may look, and what the trial has proved about it. See RFC-0011. */
    public static final String KEY_IMAGE_QUALITY = "image_quality";
    public static final String KEY_IMAGE_TRIAL = "image_trial";
    public static final String KEY_IMAGE_REFUSED = "image_refused";
    /** Whether a margin is kept clear of the screen's edges — for a television. See RFC-0009. */
    public static final String KEY_SAFE_AREA = "safe_area";
    /** Whether the layout editor shows the background behind the boxes. See RFC-0008. */
    public static final String KEY_EDITOR_BACKGROUND = "editor_background";
    /** Whether runs are written down — off unless somebody turns it on. See RFC-0006. */
    public static final String KEY_TIMER_LOG = "timer_log";
    /** When the remembered run began, by the wall clock, and which ending is already written. */
    public static final String KEY_RUN_STARTED = "run_started";
    public static final String KEY_RUN_LOGGED = "run_logged";
    /** Up to where the running timer's cues were played (R145): run state, never exported. */
    public static final String KEY_RUN_CUE_KEY = "run_cue_key";
    public static final String KEY_RUN_CUE_MARK = "run_cue_mark";
    /** How much of the phone the log may have, and how far a trim goes, in whole megabytes. */
    public static final String KEY_TIMER_LOG_CEILING = "timer_log_ceiling_mb";
    public static final String KEY_TIMER_LOG_FLOOR = "timer_log_floor_mb";
    /** Whether the user's own timer keys are listened for (issue #63). */
    public static final String KEY_TIMER_KEYS_ON = "timer_keys_on";
    public static final String KEY_TIMER_WHILE_LOCKED = "timer_while_locked";
    /** The keys that start and pause the timer, and those that stop it: key codes, commas. */
    public static final String KEY_TIMER_KEYS_START_PAUSE = "timer_keys_start_pause";
    public static final String KEY_TIMER_KEYS_STOP = "timer_keys_stop";
    public static final String KEY_CALENDAR_ON = "calendar_on";
    public static final String KEY_CALENDAR_MONDAY = "calendar_week_monday";
    public static final String KEY_CALENDAR_HEADER = "calendar_header";
    public static final String KEY_CALENDAR_SYSTEM = "calendar_system";
    public static final String KEY_CALENDAR_WEEK_START = "calendar_week_start";
    public static final String KEY_CALENDAR_BADGE = "calendar_gregorian_badge";
    public static final String KEY_HIJRI_OFFSET = "calendar_hijri_offset";
    public static final String KEY_TIME_SOURCE = "time_source";
    public static final String KEY_UTC_OFFSET = "time_utc_offset";
    public static final String KEY_DST_PRESET = "time_dst_preset";
    public static final String KEY_DST_CUSTOM = "time_dst_custom";
    /** One key per calendar: the user's own month names, and their own weekday names. */
    /** What the twelve-hour clock writes after the time, as the user typed it. */
    public static final String KEY_MARKERS = "markers";
    /** The order of the date line under a landscape clock (issue #42). */
    public static final String KEY_DATE_ORDER = "date_order";
    /**
     * The layouts the user has drawn, and which one is in force (RFC-0005).
     *
     * One key rather than one per preset: the book is a single value that has to stay
     * consistent — a chosen index means nothing without the list it points into.
     */
    public static final String KEY_LAYOUTS = "layouts";
    /** Layouts in turn (issue #53, RFC-0013). */
    public static final String KEY_LAYOUT_SLIDES = "layout_slides";
    public static final String KEY_LAYOUT_SWIPE = "layout_swipe";
    /** Sleep mode (issue #54, RFC-0014): what asleep means, and the window it opens in by itself. */
    /** The place sunrise and sunset are reckoned from (issue #55, RFC-0015); empty when unset. */
    public static final String KEY_SUN_LATITUDE = "sun_latitude";
    public static final String KEY_SUN_LONGITUDE = "sun_longitude";
    /** What the place is called: a city from the list, or empty for typed coordinates. */
    public static final String KEY_SUN_PLACE = "sun_place";
    /** How far below the horizon dawn and dusk are read at, and the afternoon shadow's multiple. */
    public static final String KEY_SUN_TWILIGHT = "sun_twilight";
    public static final String KEY_SUN_SHADOW = "sun_shadow";
    /** What to do on a day the sun never reaches the twilight angle (issue #56). */
    public static final String KEY_SUN_HIGH_RULE = "sun_high_rule";
    /** The published set of numbers in force, and the numbers themselves (issue #56). */
    public static final String KEY_SUN_METHOD = "sun_method";
    /** Set only when a published set was pressed, so an id worked out by an older build is not believed. */
    public static final String KEY_SUN_METHOD_CHOSEN = "sun_method_chosen";
    public static final String KEY_SUN_DAWN_TENTHS = "sun_dawn_tenths";
    public static final String KEY_SUN_DUSK_TENTHS = "sun_dusk_tenths";
    public static final String KEY_SUN_DUSK_MINUTES = "sun_dusk_minutes";
    public static final String KEY_SUN_EVENING_TENTHS = "sun_evening_tenths";
    public static final String KEY_SUN_NIGHT_TO_DAWN = "sun_night_to_dawn";
    /** Whether the page and the bells show the names the chosen set uses, beside our own. */
    public static final String KEY_SUN_SHOW_NAMES = "sun_show_names";
    public static final String KEY_SPEAK_TIME = "speak_time";
    public static final String KEY_SPEAK_HOUR = "speak_hour";
    /** The speech engine's package, "" for the phone's default. Belongs to this phone only. */
    public static final String KEY_TTS_ENGINE = "tts_engine";
    /** The language speech is asked for, as a {@link com.reteclock.core.VoiceLocale} tag. */
    public static final String KEY_TTS_LANGUAGE = "tts_language";
    public static final String KEY_SLEEP_BUTTON = "sleep_button";
    public static final String KEY_SLEEP_BRIGHTNESS = "sleep_brightness";
    public static final String KEY_SLEEP_NO_BACKGROUND = "sleep_no_background";
    public static final String KEY_SLEEP_HIDE_TIMER = "sleep_hide_timer";
    public static final String KEY_SLEEP_SCHEDULED = "sleep_scheduled";
    public static final String KEY_SLEEP_DAYS = "sleep_days";
    public static final String KEY_SLEEP_START = "sleep_start";
    public static final String KEY_SLEEP_END = "sleep_end";
    /**
     * The last press of the sleep button and the local stamp it lasts until. Never exported: it is
     * the state of one phone's clock at one moment, not a setting.
     */
    public static final String KEY_SLEEP_PRESS = "sleep_press";
    public static final String KEY_SLEEP_PRESS_UNTIL = "sleep_press_until";
    public static final String KEY_NAMES_MONTHS = "names_months_";
    public static final String KEY_NAMES_WEEKDAYS = "names_weekdays_";
    public static final String KEY_HOUR12 = "clock_hour12";
    public static final String KEY_NOON_STYLE = "clock_noon_style";
    public static final String KEY_MIDNIGHT_STYLE = "clock_midnight_style";
    public static final String KEY_QUOTE_ON = "quote_on";
    public static final String KEY_TIME_ONLY = "clock_only";
    public static final String KEY_BLINK_COLON = "clock_blink_colon";
    /**
     * Whether the AM/PM marker is drawn (issue #44).
     *
     * The stored name says `clock_only` because the switch began life scoped to the
     * time-only screen. It is kept as it is on purpose: renaming the key would throw away
     * the answer everybody has already given.
     */
    public static final String KEY_MARKER_SHOWN = "clock_only_marker";
    public static final String KEY_THEME_COLORS = "colors_from_theme";
    /** Which of the clock's numbers carry a leading zero; see {@link com.reteclock.core.Padding}. */
    public static final String KEY_PADDING = "clock_padding";
    /** Whether the clock wanders a few pixels to spare the panel. On unless turned off. */
    public static final String KEY_BURN_IN_SHIFT = "burn_in_shift";
    /** OLED care: black, dim, thin, no pictures, drifting — see {@link com.reteclock.core.OledCare}. */
    public static final String KEY_OLED_CARE = "oled_care";
    /** Which way up the clock asks to be shown: a {@link com.reteclock.core.ScreenTurn} mode. */
    public static final String KEY_SCREEN_TURN = "screen_turn";
    /** How a tap reads the time: a {@link com.reteclock.core.SpokenTime} style. */
    public static final String KEY_SPOKEN_TIME_STYLE = "spoken_time_style";
    /** Whether a tap says the user's own sentence rather than one of the fixed styles. */
    public static final String KEY_SPOKEN_TEMPLATE_ON = "spoken_template_on";
    /** The user's own sentence, with fields in braces ({@link com.reteclock.core.SpokenTemplate}). */
    public static final String KEY_SPOKEN_TEMPLATE = "spoken_template";
    /** Whether the user's own spoken month and weekday names are said. */
    public static final String KEY_SPOKEN_NAMES_ON = "spoken_names_on";
    /** The user's spoken month and weekday names, one pair per calendar. */
    public static final String KEY_SPOKEN_MONTHS = "spoken_months_";
    public static final String KEY_SPOKEN_WEEKDAYS = "spoken_weekdays_";
    public static final String KEY_RUN_ORIGIN = "timer_run_origin";
    public static final String KEY_RUN_PAUSED_AT = "timer_run_paused_at";
    public static final String KEY_RUN_PRESET = "timer_run_preset";
    public static final String KEY_VOICE_INIT = "voice_init";
    public static final String KEY_VOICE_LANG = "voice_lang";

    /** How the timer makes itself heard. */
    public static final int ALERT_SOUND = 0;
    public static final int ALERT_VIBRATE = 1;
    public static final int ALERT_SILENT = 2;

    /** How long a still background image shows before the slideshow moves on. */
    public static final int DEFAULT_STILL_SECONDS = 10;

    public static final String KEY_SOUND_CLIPS = "sound_clips";
    public static final String KEY_BELLS = "bells";
    public static final String KEY_BELLS_ON = "bells_on";

    /**
     * Bells that wake the phone (RFC-0012). Not exported: the experiment is a decision made on this
     * phone, with this phone's permissions and battery saver, and a package from another phone must
     * not switch it on. Bells marked to wake do travel, and are ordinary bells until it is.
     */
    public static final String KEY_WAKE_ON = "wake_on";
    private static final String KEY_WAKE_PUT_OFF = "wake_put_off";
    private static final String KEY_WAKE_LAST = "wake_last";
    private static final String KEY_WAKE_ARMED = "wake_armed";

    public static final String KEY_POOL_BACKGROUND = "pool_background";
    public static final String KEY_POOL_TEXT = "pool_text";
    public static final String KEY_POOL_MIGRATED = "pool_migrated";

    /** Where imported fonts live, inside the app's own storage: no permission needed to read it. */
    private static final String FONT_DIR = "fonts";
    /** Where every image lives — one pool; the two role lists say which serves where. */
    private static final String POOL_DIR = "images";
    /** The imported sounds, in a pool of their own beside the pictures. */
    private static final String SOUND_DIR = "sounds";
    /** The pre-0.5 homes of the images, read once by the migration and then left empty. */
    private static final String OLD_BACKGROUND_DIR = "background";
    private static final String OLD_FOREGROUND_DIR = "foreground";

    private Settings() {
    }

    public static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean startWhenCharging(Context context) {
        return prefs(context).getBoolean(KEY_START_WHEN_CHARGING, true);
    }

    public static void setStartWhenCharging(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_START_WHEN_CHARGING, enabled).commit();
    }

    public static boolean showSeconds(Context context) {
        return prefs(context).getBoolean(KEY_SHOW_SECONDS, true);
    }

    public static void setShowSeconds(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_SHOW_SECONDS, enabled).commit();
    }

    public static int dateStyle(Context context) {
        return prefs(context).getInt(KEY_DATE_STYLE, ClockOptions.DATE_STYLE_NAME);
    }

    public static void setDateStyle(Context context, int style) {
        prefs(context).edit().putInt(KEY_DATE_STYLE, style).commit();
    }

    /**
     * Every stored setting, for carrying the arrangement off this phone.
     *
     * The judgement of what may travel is not made here — see
     * {@link com.reteclock.core.SettingsText#isPortable} — so that it can be tested away from
     * Android.
     */
    public static java.util.Map<String, ?> all(Context context) {
        return prefs(context).getAll();
    }

    /**
     * Every setting the clock actually runs on, whether it was ever changed or not.
     *
     * {@link #all} returns what is *stored*, and a preference nobody has touched is not stored — it
     * lives in the default written into its accessor. Exporting the stored map therefore wrote a
     * file with the four things the user happened to change in it, which reads as an export that
     * did not work, and worse: bringing that file to another phone left every untouched setting at
     * *that* phone's value instead of matching the one it came from. An arrangement carried
     * halfway is not an arrangement.
     *
     * So this asks each accessor for the value in force and hands back the lot. The dynamic
     * families are enumerated the same way the app enumerates them: one entry per field, one per
     * calendar.
     */
    public static java.util.Map<String, Object> everything(Context context) {
        java.util.Map<String, Object> out = new java.util.TreeMap<String, Object>();

        out.put(KEY_START_WHEN_CHARGING, Boolean.valueOf(startWhenCharging(context)));
        out.put(KEY_STAY_UNLOCKED, Boolean.valueOf(stayUnlocked(context)));
        out.put(KEY_DIRECT_START, Boolean.valueOf(directStart(context)));
        out.put(KEY_SHOW_SECONDS, Boolean.valueOf(showSeconds(context)));
        // Both were importable and editable on the web but never written (RFC-0019, finding 9).
        out.put(KEY_SAFE_AREA, Boolean.valueOf(safeArea(context)));
        out.put(KEY_EDITOR_BACKGROUND, Boolean.valueOf(editorBackground(context)));
        out.put(KEY_DATE_STYLE, Integer.valueOf(dateStyle(context)));
        out.put(KEY_QUOTE_ON, Boolean.valueOf(quoteOn(context)));
        out.put(KEY_TIME_ONLY, Boolean.valueOf(timeOnly(context)));
        out.put(KEY_BLINK_COLON, Boolean.valueOf(blinkColon(context)));
        out.put(KEY_HOUR12, Boolean.valueOf(hour12(context)));
        out.put(KEY_MARKER_SHOWN, Boolean.valueOf(markerShown(context)));
        out.put(KEY_THEME_COLORS, Boolean.valueOf(themeColors(context)));
        out.put(KEY_BURN_IN_SHIFT, Boolean.valueOf(burnInShift(context)));
        out.put(KEY_OLED_CARE, Boolean.valueOf(oledCare(context)));
        out.put(KEY_SCREEN_TURN, Integer.valueOf(screenTurn(context)));
        out.put(KEY_SPOKEN_TIME_STYLE, Integer.valueOf(spokenTimeStyle(context)));
        out.put(KEY_SPOKEN_TEMPLATE_ON, Boolean.valueOf(spokenTemplateOn(context)));
        out.put(KEY_SPOKEN_TEMPLATE, spokenTemplate(context));
        out.put(KEY_SPOKEN_NAMES_ON, Boolean.valueOf(spokenNamesOn(context)));
        out.put(KEY_TIME_PERCENT_WIDE, Integer.valueOf(timePercent(context, KEY_TIME_PERCENT_WIDE)));
        out.put(KEY_TIME_PERCENT_TALL, Integer.valueOf(timePercent(context, KEY_TIME_PERCENT_TALL)));
        // The colours chosen, not the theme's pair in force: a file or a web form that wrote the
        // theme's black and white back would replace the choice it stands in for (RFC-0019, 5).
        out.put(KEY_TEXT_COLOR, Integer.valueOf(chosenColor(context, KEY_TEXT_COLOR)));
        out.put(KEY_BACKGROUND_COLOR, Integer.valueOf(chosenColor(context, KEY_BACKGROUND_COLOR)));
        out.put(KEY_NOON_STYLE, Integer.valueOf(noonStyle(context)));
        out.put(KEY_MIDNIGHT_STYLE, Integer.valueOf(midnightStyle(context)));
        out.put(KEY_MARKERS, markers(context).text());
        out.put(KEY_DATE_ORDER, dateOrder(context).text());
        out.put(KEY_LAYOUTS, layouts(context).text());
        // Only rows naming a layout on the shelves: one an earlier version left when its layout was
        // deleted would make the clock's own backup refused on import (RFC-0019, finding 2).
        com.reteclock.core.layout.LayoutBook shelves = layouts(context);
        out.put(KEY_LAYOUT_SLIDES, slides(context).onShelves(shelves).text());
        out.put(KEY_LAYOUT_SWIPE, swipe(context).onShelves(shelves).text());
        out.put(KEY_SUN_LATITUDE, prefs(context).getString(KEY_SUN_LATITUDE, ""));
        out.put(KEY_SUN_LONGITUDE, prefs(context).getString(KEY_SUN_LONGITUDE, ""));
        out.put(KEY_SUN_PLACE, sunPlace(context));
        out.put(KEY_SUN_TWILIGHT, Integer.valueOf(sunTwilight(context)));
        out.put(KEY_SUN_SHADOW, Integer.valueOf(sunShadow(context)));
        out.put(KEY_SUN_HIGH_RULE, Integer.valueOf(sunHighRule(context)));
        com.reteclock.core.SunRules rules = sunRules(context);
        out.put(KEY_SUN_DAWN_TENTHS, Integer.valueOf(rules.dawnTenths));
        out.put(KEY_SUN_DUSK_TENTHS, Integer.valueOf(rules.duskTenths));
        out.put(KEY_SUN_DUSK_MINUTES, Integer.valueOf(rules.duskMinutesAfterEvening));
        out.put(KEY_SUN_EVENING_TENTHS, Integer.valueOf(rules.eveningTenths));
        out.put(KEY_SUN_NIGHT_TO_DAWN, Boolean.valueOf(rules.nightEndsAtDawn));
        // Both halves, so a restored file keeps the choice rather than dropping to Custom: the id
        // alone would be an id nobody is recorded as having chosen.
        out.put(KEY_SUN_METHOD, Integer.valueOf(sunMethod(context)));
        out.put(KEY_SUN_METHOD_CHOSEN, Boolean.valueOf(
                sunMethod(context) != com.reteclock.core.SunMethods.CUSTOM));
        out.put(KEY_SUN_SHOW_NAMES, Boolean.valueOf(sunShowNames(context)));
        out.put(KEY_SPEAK_TIME, Boolean.valueOf(speakTime(context)));
        out.put(KEY_SPEAK_HOUR, Boolean.valueOf(speakHour(context)));
        out.put(KEY_TTS_ENGINE, ttsEngine(context));
        out.put(KEY_TTS_LANGUAGE, ttsLanguage(context));
        out.put(KEY_SLEEP_BUTTON, Boolean.valueOf(sleepButton(context)));
        out.put(KEY_SLEEP_BRIGHTNESS, Integer.valueOf(sleepBrightness(context)));
        out.put(KEY_SLEEP_NO_BACKGROUND, Boolean.valueOf(sleepNoBackground(context)));
        out.put(KEY_SLEEP_HIDE_TIMER, Boolean.valueOf(sleepHidesTimer(context)));
        com.reteclock.core.SleepMode sleep = sleepMode(context);
        out.put(KEY_SLEEP_SCHEDULED, Boolean.valueOf(sleep.scheduled));
        out.put(KEY_SLEEP_DAYS, Integer.valueOf(sleep.days));
        out.put(KEY_SLEEP_START, Integer.valueOf(sleep.startMinute));
        out.put(KEY_SLEEP_END, Integer.valueOf(sleep.endMinute));
        out.put(KEY_PADDING, Integer.valueOf(padding(context).bits()));

        out.put(KEY_BACKGROUND_FIT, Integer.valueOf(backgroundFit(context)));
        out.put(KEY_BACKGROUND_STILL_SECONDS, Integer.valueOf(backgroundStillSeconds(context)));
        out.put(KEY_BACKGROUND_FADE, Boolean.valueOf(backgroundFade(context)));
        out.put(KEY_BACKGROUND_WALLPAPER, Boolean.valueOf(backgroundWallpaper(context)));
        out.put(KEY_BACKGROUND_ORDER_MODE, Integer.valueOf(backgroundOrderMode(context)));
        out.put(KEY_BACKGROUND_ORDER, prefs(context).getString(KEY_BACKGROUND_ORDER, ""));
        out.put(KEY_POOL_BACKGROUND, prefs(context).getString(KEY_POOL_BACKGROUND, ""));
        out.put(KEY_POOL_TEXT, prefs(context).getString(KEY_POOL_TEXT, ""));

        out.put(KEY_BELLS_ON, Boolean.valueOf(bellsOn(context)));
        com.reteclock.core.SoundLevels levels = soundLevels(context);
        out.put(com.reteclock.core.SoundLevels.KEY_MUTE_ALL, Boolean.valueOf(levels.allMuted()));
        for (int mode = 0; mode < com.reteclock.core.SoundLevels.MODES; mode++) {
            for (int kind = 0; kind < com.reteclock.core.SoundLevels.COUNT; kind++) {
                out.put(com.reteclock.core.SoundLevels.levelKey(mode, kind),
                        Integer.valueOf(levels.level(mode, kind)));
                out.put(com.reteclock.core.SoundLevels.muteKey(mode, kind),
                        Boolean.valueOf(levels.muted(mode, kind)));
                if (com.reteclock.core.SoundLevels.canBuzz(kind)) {
                    out.put(com.reteclock.core.SoundLevels.buzzKey(mode, kind),
                            Boolean.valueOf(levels.buzz(mode, kind)));
                }
            }
        }
        out.put(KEY_BELLS, bells(context).text());
        out.put(KEY_SOUND_CLIPS, soundClips(context).text());

        out.put(KEY_TIMER_ON, Boolean.valueOf(timerOn(context)));
        out.put(KEY_TIMER_HIDDEN, Boolean.valueOf(timerHidden(context)));
        out.put(KEY_TIMER_CHOSEN, Integer.valueOf(timerChosen(context)));
        out.put(KEY_TIMER_ALERT, Integer.valueOf(timerAlert(context)));
        out.put(KEY_TIMER_PRESETS,
                com.reteclock.core.TimerPresets.toText(timerPresets(context)));
        out.put(KEY_TIMER_LOG, Boolean.valueOf(timerLogKept(context)));
        out.put(KEY_TIMER_LOG_CEILING, Integer.valueOf(timerLogCeilingMb(context)));
        out.put(KEY_TIMER_LOG_FLOOR, Integer.valueOf(timerLogFloorMb(context)));
        com.reteclock.core.TimerKeys keys = timerKeys(context);
        out.put(KEY_TIMER_KEYS_ON, Boolean.valueOf(keys.on()));
        out.put(KEY_TIMER_WHILE_LOCKED, Boolean.valueOf(timerWhileLocked(context)));
        out.put(KEY_TIMER_KEYS_START_PAUSE, keys.startPauseText());
        out.put(KEY_TIMER_KEYS_STOP, keys.stopText());

        out.put(KEY_CALENDAR_ON, Boolean.valueOf(calendarOn(context)));
        out.put(KEY_CALENDAR_HEADER, Integer.valueOf(calendarHeaderStyle(context)));
        out.put(KEY_CALENDAR_SYSTEM, Integer.valueOf(calendarSystem(context)));
        out.put(KEY_CALENDAR_WEEK_START, Integer.valueOf(calendarWeekStart(context)));
        out.put(KEY_CALENDAR_BADGE, Boolean.valueOf(gregorianBadge(context)));
        out.put(KEY_HIJRI_OFFSET, Integer.valueOf(hijriOffset(context)));
        out.put(KEY_TIME_SOURCE, Integer.valueOf(timeSource(context)));
        out.put(KEY_UTC_OFFSET, Integer.valueOf(utcOffsetMinutes(context)));
        out.put(KEY_DST_PRESET, Integer.valueOf(summerTimePreset(context)));
        out.put(KEY_DST_CUSTOM, prefs(context).getString(KEY_DST_CUSTOM, ""));

        for (int i = 0; i < FONT_ROLES.length; i++) {
            String role = FONT_ROLES[i];
            out.put(KEY_FONT + "_" + role, fontNameFor(context, role));
            out.put(KEY_BOLD + "_" + role, Boolean.valueOf(bold(context, role)));
            out.put(KEY_ITALIC + "_" + role, Boolean.valueOf(italic(context, role)));
            out.put(KEY_UNDERLINE + "_" + role, Boolean.valueOf(underline(context, role)));
            out.put(KEY_OUTLINE + "_" + role, Boolean.valueOf(outline(context, role)));
        }
        for (int system = 0; system < com.reteclock.core.Calendars.COUNT; system++) {
            out.put(KEY_CALENDAR_SYSTEM + "_names_" + system,
                    Integer.valueOf(calendarNameStyle(context, system)));
            out.put(KEY_CALENDAR_SYSTEM + "_weekdays_" + system,
                    Integer.valueOf(calendarWeekdayStyle(context, system)));
            CustomNames names = customNames(context, system);
            out.put(KEY_NAMES_MONTHS + system, names.monthsText());
            out.put(KEY_NAMES_WEEKDAYS + system, names.weekdaysText());
            CustomNames spoken = spokenNames(context, system);
            out.put(KEY_SPOKEN_MONTHS + system, spoken.monthsText());
            out.put(KEY_SPOKEN_WEEKDAYS + system, spoken.weekdaysText());
        }
        return out;
    }

    /** An editor for writing a carried arrangement back in one commit. */
    public static SharedPreferences.Editor edit(Context context) {
        return prefs(context).edit();
    }

    /** The fonts the user has imported. */
    public static FontLibrary fonts(Context context) {
        return new FontLibrary(new File(context.getFilesDir(), FONT_DIR));
    }

    /**
     * The sounds the user has imported.
     *
     * The same plain file store the fonts and the pictures use — it says of itself that nothing in
     * it is font-specific, and a sound is one more thing with a safe name and some bytes. What is
     * sound-specific lives elsewhere: {@link #soundClips} says which stretch of each one plays.
     */
    public static FontLibrary sounds(Context context) {
        return new FontLibrary(new File(context.getFilesDir(), SOUND_DIR));
    }

    /** How each adjusted sound plays: from where, to where, and whether it repeats. */
    public static com.reteclock.core.SoundClips soundClips(Context context) {
        return com.reteclock.core.SoundClips.parse(
                prefs(context).getString(KEY_SOUND_CLIPS, ""));
    }

    public static void setSoundClips(Context context, com.reteclock.core.SoundClips clips) {
        prefs(context).edit().putString(KEY_SOUND_CLIPS, clips.text()).commit();
    }

    /** The bells: a sound, a time of day, and the weekdays it rings on. */
    public static com.reteclock.core.Bells bells(Context context) {
        return com.reteclock.core.Bells.parse(prefs(context).getString(KEY_BELLS, ""));
    }

    public static void setBells(Context context, com.reteclock.core.Bells bells) {
        prefs(context).edit().putString(KEY_BELLS, bells.text()).commit();
        WakeBells.changed(context);
    }

    /** The one switch that silences every bell without unsetting any of them. */
    /**
     * How loud each kind of sound is in each of the phone's modes, and what buzzes.
     *
     * Each row reads what was stored for it and falls back on the default otherwise — and the
     * default of the timer rows is the timer's old sound / vibrate / silent choice, so a phone whose
     * timer was set to vibrate before the Volume card existed goes on vibrating.
     */
    public static com.reteclock.core.SoundLevels soundLevels(Context context) {
        SharedPreferences p = prefs(context);
        com.reteclock.core.SoundLevels levels = com.reteclock.core.SoundLevels
                .defaults(timerAlert(context))
                .withAllMuted(p.getBoolean(com.reteclock.core.SoundLevels.KEY_MUTE_ALL, false));
        for (int mode = 0; mode < com.reteclock.core.SoundLevels.MODES; mode++) {
            for (int kind = 0; kind < com.reteclock.core.SoundLevels.COUNT; kind++) {
                String level = com.reteclock.core.SoundLevels.levelKey(mode, kind);
                if (p.contains(level)) {
                    levels = levels.withLevel(mode, kind, p.getInt(level, 0));
                }
                String mute = com.reteclock.core.SoundLevels.muteKey(mode, kind);
                if (p.contains(mute)) {
                    levels = levels.withMuted(mode, kind, p.getBoolean(mute, false));
                }
                String buzz = com.reteclock.core.SoundLevels.buzzKey(mode, kind);
                if (p.contains(buzz)) {
                    levels = levels.withBuzz(mode, kind, p.getBoolean(buzz, false));
                }
            }
        }
        return levels;
    }

    /** Which of the Volume card's tabs applies now: the phone's ringer switch decides. */
    public static int soundMode(Context context) {
        return com.reteclock.core.SoundLevels.modeOfRinger(PhoneQuiet.ringerMode(context));
    }

    /** The share of its usual loudness one kind plays at right now: 0 when silenced. */
    public static float soundGain(Context context, int kind) {
        return soundLevels(context).gain(soundMode(context), kind);
    }

    /**
     * Whether a running timer goes on sounding its cues with the screen off or locked (owner's
     * choice, 2026-10-03: on unless switched off).
     */
    public static boolean timerWhileLocked(Context context) {
        return prefs(context).getBoolean(KEY_TIMER_WHILE_LOCKED, true);
    }

    public static void setTimerWhileLocked(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_TIMER_WHILE_LOCKED, on).commit();
    }

    /** Up to where the running timer's cues were played, as the service last wrote it down. */
    public static com.reteclock.core.TimerCueLedger timerCueLedger(Context context) {
        SharedPreferences p = prefs(context);
        return new com.reteclock.core.TimerCueLedger(p.getString(KEY_RUN_CUE_KEY, ""),
                p.getLong(KEY_RUN_CUE_MARK, 0L));
    }

    /**
     * Written with every cue the service plays, and at once: a process killed a moment later is
     * started again by its alarm and must not play that cue a second time.
     */
    public static void setTimerCueLedger(Context context, com.reteclock.core.TimerCueLedger ledger) {
        prefs(context).edit().putString(KEY_RUN_CUE_KEY, ledger.key())
                .putLong(KEY_RUN_CUE_MARK, ledger.mark()).commit();
    }

    public static void setSoundLevel(Context context, int mode, int kind, int level) {
        prefs(context).edit().putInt(com.reteclock.core.SoundLevels.levelKey(mode, kind),
                com.reteclock.core.SoundLevels.clampLevel(level)).commit();
    }

    public static void setSoundMuted(Context context, int mode, int kind, boolean muted) {
        prefs(context).edit().putBoolean(com.reteclock.core.SoundLevels.muteKey(mode, kind),
                muted).commit();
    }

    public static void setSoundBuzz(Context context, int mode, int kind, boolean buzz) {
        prefs(context).edit().putBoolean(com.reteclock.core.SoundLevels.buzzKey(mode, kind),
                buzz).commit();
    }

    public static void setAllSoundsMuted(Context context, boolean muted) {
        prefs(context).edit().putBoolean(com.reteclock.core.SoundLevels.KEY_MUTE_ALL, muted)
                .commit();
    }

    public static boolean bellsOn(Context context) {
        return prefs(context).getBoolean(KEY_BELLS_ON, true);
    }

    public static void setBellsOn(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_BELLS_ON, on).commit();
        WakeBells.changed(context);
    }

    /** Whether *Alarms (experimental)* is switched on. Off unless somebody turned it on. */
    public static boolean wakeOn(Context context) {
        return prefs(context).getBoolean(KEY_WAKE_ON, false);
    }

    /** Stores the switch only; {@link WakeBells#setSwitch} is what makes the rest agree with it. */
    static void setWakeOn(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_WAKE_ON, on).commit();
    }

    static com.reteclock.core.WakePutOff wakePutOff(Context context) {
        return com.reteclock.core.WakePutOff.parse(prefs(context).getString(KEY_WAKE_PUT_OFF, ""));
    }

    static void setWakePutOff(Context context, com.reteclock.core.WakePutOff off) {
        prefs(context).edit().putString(KEY_WAKE_PUT_OFF, off == null ? "" : off.text()).commit();
    }

    /** The due instant of the last wake ring dealt with; nothing at or before it rings again. */
    static long wakeLast(Context context) {
        return prefs(context).getLong(KEY_WAKE_LAST, 0L);
    }

    static void setWakeLast(Context context, long epochMillis) {
        prefs(context).edit().putLong(KEY_WAKE_LAST, epochMillis).commit();
    }

    /** The instant of the wake-up held with the system, or 0 — how a missed one is noticed. */
    static long wakeArmed(Context context) {
        return prefs(context).getLong(KEY_WAKE_ARMED, 0L);
    }

    static void setWakeArmed(Context context, long epochMillis) {
        prefs(context).edit().putLong(KEY_WAKE_ARMED, epochMillis).commit();
    }

    /**
     * The one pool every image lives in. The font library is a plain file store with safe names,
     * which is exactly what images need too; only the directory differs. The two role lists —
     * {@link #roles} — say which image serves as a background and which fills the text;
     * everything else is held.
     */
    public static FontLibrary images(Context context) {
        migratePool(context);
        return new FontLibrary(new File(context.getFilesDir(), POOL_DIR));
    }

    /**
     * Moves the pre-0.5 background and text images into the pool, once, keeping their roles.
     *
     * The files are renamed in, not copied, so their stored dates survive; a name that collides
     * across the two old directories steps aside, and the user's arrangement follows the new
     * name. Nothing here runs again once the flag is set.
     */
    private static void migratePool(Context context) {
        if (prefs(context).getBoolean(KEY_POOL_MIGRATED, false)) {
            return;
        }
        FontLibrary pool = new FontLibrary(new File(context.getFilesDir(), POOL_DIR));
        java.util.List<String> background = new java.util.ArrayList<String>();
        java.util.List<String> text = new java.util.ArrayList<String>();
        java.util.List<String> arrangement = backgroundCustomOrder(context);

        File oldBackground = new File(context.getFilesDir(), OLD_BACKGROUND_DIR);
        for (FontLibrary.Entry entry : new FontLibrary(oldBackground).list()) {
            try {
                String stored = pool.absorb(new File(oldBackground, entry.name));
                if (stored != null) {
                    background.add(stored);
                    int at = arrangement.indexOf(entry.name);
                    if (at >= 0 && !stored.equals(entry.name)) {
                        arrangement.set(at, stored);
                    }
                }
            } catch (java.io.IOException e) {
                // A file that cannot move stays behind; better a lost slide than a crash.
            }
        }
        File oldForeground = new File(context.getFilesDir(), OLD_FOREGROUND_DIR);
        for (FontLibrary.Entry entry : new FontLibrary(oldForeground).list()) {
            try {
                String stored = pool.absorb(new File(oldForeground, entry.name));
                if (stored != null) {
                    text.add(stored);
                }
            } catch (java.io.IOException e) {
            }
        }
        oldBackground.delete();
        oldForeground.delete();

        saveRoles(context, new ImageRoles.Lists(background, text));
        setBackgroundCustomOrder(context, arrangement);
        prefs(context).edit().putBoolean(KEY_POOL_MIGRATED, true)
                .remove(KEY_FOREGROUND).commit();
    }

    /** The two role lists: who is a background, who fills the text; the rest of the pool is held. */
    public static ImageRoles.Lists roles(Context context) {
        return new ImageRoles.Lists(names(context, KEY_POOL_BACKGROUND),
                names(context, KEY_POOL_TEXT));
    }

    public static void saveRoles(Context context, ImageRoles.Lists lists) {
        prefs(context).edit()
                .putString(KEY_POOL_BACKGROUND, joined(lists.background))
                .putString(KEY_POOL_TEXT, joined(lists.text))
                .commit();
    }

    private static java.util.List<String> names(Context context, String key) {
        String stored = prefs(context).getString(key, "");
        java.util.List<String> out = new java.util.ArrayList<String>();
        for (String name : stored.split("\n")) {
            if (!name.isEmpty()) {
                out.add(name);
            }
        }
        return out;
    }

    private static String joined(java.util.List<String> names) {
        StringBuilder out = new StringBuilder();
        for (String name : names) {
            if (out.length() > 0) {
                out.append('\n');
            }
            out.append(name);
        }
        return out.toString();
    }

    /**
     * The pool in the order the settings screen shows and the shows play.
     *
     * The shuffle is seeded with today's day number, so a random order is the same order all day —
     * the settings list and the clock agree, and it changes when the date does rather than when the
     * clock happens to restart.
     */
    public static java.util.List<FontLibrary.Entry> orderedImages(Context context) {
        return SlideOrder.apply(images(context).list(),
                backgroundOrderMode(context), backgroundCustomOrder(context), today(context));
    }

    /** Today as a day number, in the offset the clock is set to. */
    public static int today(Context context) {
        long now = System.currentTimeMillis();
        return com.reteclock.core.CivilTime.jdnOf(now, offsetMinutes(context, now));
    }

    /** The files serving one role, in pool order. */
    public static java.util.List<File> filesFor(Context context, java.util.List<String> role) {
        FontLibrary pool = images(context);
        java.util.List<File> out = new java.util.ArrayList<File>();
        for (FontLibrary.Entry entry : ImageRoles.filter(orderedImages(context), role)) {
            File file = pool.file(entry.name);
            if (file != null) {
                out.add(file);
            }
        }
        return out;
    }

    /**
     * The pictures the clock should draw, given which way up it is.
     *
     * **The chosen layout wins.** A layout that carries pictures of its own is a small skin, and
     * while it is chosen those are what is drawn; the pool's own choice is left untouched and comes
     * back the moment a layout without pictures is chosen. One place decides, so the two cannot
     * disagree (RFC-0010, D4).
     *
     * A name the layout carries whose file has gone is skipped, exactly as a missing pool file is.
     */
    /**
     * Whether the phone's own wallpaper is wanted behind the clock (issue #65): the switch on
     * Pictures, off unless turned on.
     */
    public static boolean backgroundWallpaper(Context context) {
        return prefs(context).getBoolean(KEY_BACKGROUND_WALLPAPER, false);
    }

    public static void setBackgroundWallpaper(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_BACKGROUND_WALLPAPER, on).commit();
    }

    /**
     * Whether the wallpaper is behind the clock just now: switched on, and not held back by what
     * holds back a picture — a slide that says no background, sleep with the background off, OLED
     * care's black. The pictures and the colour are kept either way.
     */
    public static boolean wallpaperInForce(Context context, boolean landscape) {
        if (!backgroundWallpaper(context)) {
            return false;
        }
        long now = System.currentTimeMillis();
        com.reteclock.core.layout.LayoutSlides.Slide slide = slideInForce(context, landscape, now);
        if (slide != null && !slide.background) {
            return false;
        }
        if (sleepNoBackground(context) && sleepInForce(context, now)) {
            return false;
        }
        return !oledCare(context);
    }

    public static java.util.List<File> backgroundFiles(Context context, boolean landscape) {
        // A slide that says "no background" draws the plain ground, whatever its layout carries
        // or the pool holds (RFC-0013 D3).
        com.reteclock.core.layout.LayoutSlides.Slide slide =
                slideInForce(context, landscape, System.currentTimeMillis());
        if (slide != null && !slide.background) {
            return new java.util.ArrayList<File>();
        }
        // Asleep with the background off draws the plain ground too; the pool is untouched and
        // the pictures come back on waking (RFC-0014).
        if (sleepNoBackground(context) && sleepInForce(context, System.currentTimeMillis())) {
            return new java.util.ArrayList<File>();
        }
        // OLED care draws on black: no pool picture and no layout's own either. Both are kept.
        if (oledCare(context)) {
            return new java.util.ArrayList<File>();
        }
        // The phone's wallpaper is the background: no picture over it (issue #65).
        if (wallpaperInForce(context, landscape)) {
            return new java.util.ArrayList<File>();
        }
        java.util.List<File> own = carried(context, landscape,
                com.reteclock.core.layout.LayoutPreset.PICTURE_BACKGROUND);
        return own != null ? own : filesFor(context, roles(context).background);
    }

    public static java.util.List<File> textFiles(Context context, boolean landscape) {
        // A picture inside the writing lights it far more than one dim colour does.
        if (oledCare(context)) {
            return new java.util.ArrayList<File>();
        }
        java.util.List<File> own = carried(context, landscape,
                com.reteclock.core.layout.LayoutPreset.PICTURE_TEXT);
        return own != null ? own : filesFor(context, roles(context).text);
    }

    /** What the chosen layout carries in this role, or null when it carries nothing at all. */
    private static java.util.List<File> carried(Context context, boolean landscape, int role) {
        com.reteclock.core.layout.LayoutPreset chosen = layoutInForce(context, landscape);
        if (chosen == null || !chosen.hasPictures()) {
            return null;
        }
        java.util.List<File> out = new java.util.ArrayList<File>();
        java.util.List<String> names = chosen.pictures(role);
        for (int i = 0; i < names.size(); i++) {
            File file = LayoutSkins.file(context, chosen, names.get(i));
            if (file != null) {
                out.add(file);
            }
        }
        return out;
    }

    /** How long a still background shows before the slideshow moves on. */
    public static int backgroundStillSeconds(Context context) {
        return prefs(context).getInt(KEY_BACKGROUND_STILL_SECONDS, DEFAULT_STILL_SECONDS);
    }

    public static void setBackgroundStillSeconds(Context context, int seconds) {
        prefs(context).edit().putInt(KEY_BACKGROUND_STILL_SECONDS, seconds).commit();
    }

    /** How the background images are ordered; a {@link SlideOrder} mode. */
    public static int backgroundOrderMode(Context context) {
        return prefs(context).getInt(KEY_BACKGROUND_ORDER_MODE, SlideOrder.NAME_ASC);
    }

    public static void setBackgroundOrderMode(Context context, int mode) {
        prefs(context).edit().putInt(KEY_BACKGROUND_ORDER_MODE, mode).commit();
    }

    /**
     * The user's own arrangement, one name per line. Newline is safe as a separator: stored names
     * come out of the library's sanitiser, which never lets one through.
     */
    public static java.util.List<String> backgroundCustomOrder(Context context) {
        String stored = prefs(context).getString(KEY_BACKGROUND_ORDER, "");
        java.util.List<String> out = new java.util.ArrayList<String>();
        for (String name : stored.split("\n")) {
            if (!name.isEmpty()) {
                out.add(name);
            }
        }
        return out;
    }

    public static void setBackgroundCustomOrder(Context context, java.util.List<String> names) {
        StringBuilder joined = new StringBuilder();
        for (String name : names) {
            if (joined.length() > 0) {
                joined.append('\n');
            }
            joined.append(name);
        }
        prefs(context).edit().putString(KEY_BACKGROUND_ORDER, joined.toString()).commit();
    }

    /** Whether one background cross-fades into the next, or just becomes it. */
    public static boolean backgroundFade(Context context) {
        return prefs(context).getBoolean(KEY_BACKGROUND_FADE, true);
    }

    public static void setBackgroundFade(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_BACKGROUND_FADE, enabled).commit();
    }

    /** How the background images are fitted to the screen; an {@link ImageFit} mode. */
    public static int backgroundFit(Context context) {
        return prefs(context).getInt(KEY_BACKGROUND_FIT, ImageFit.COVER);
    }

    public static void setBackgroundFit(Context context, int mode) {
        prefs(context).edit().putInt(KEY_BACKGROUND_FIT, mode).commit();
    }

    /**
     * Whether the user has been to the settings screen.
     *
     * The clock hints that a long press opens it, and stops once they have found it — a hint nobody
     * needs any more is just something in the way.
     */
    public static boolean hintSeen(Context context) {
        return prefs(context).getBoolean(KEY_HINT_SEEN, false);
    }

    public static void setHintSeen(Context context) {
        prefs(context).edit().putBoolean(KEY_HINT_SEEN, true).commit();
    }

    /**
     * The mark a running clock leaves behind.
     *
     * Written when the clock starts and cleared once it has drawn happily for a while — or as soon
     * as it is put aside, which is proof enough that it was answering. A start that finds the mark
     * still there knows the run before it never got that far: killed, or hung on something it was
     * asked to draw. See {@link com.reteclock.core.SafeStart}.
     */
    public static boolean runUnfinished(Context context) {
        return prefs(context).getBoolean(KEY_RUN_UNFINISHED, false);
    }

    public static void setRunUnfinished(Context context, boolean unfinished) {
        prefs(context).edit().putBoolean(KEY_RUN_UNFINISHED, unfinished).commit();
    }

    /** Whether a safe run has happened that the settings screen has not yet reported. */
    public static boolean safeNotice(Context context) {
        return prefs(context).getBoolean(KEY_SAFE_NOTICE, false);
    }

    public static void setSafeNotice(Context context, boolean pending) {
        prefs(context).edit().putBoolean(KEY_SAFE_NOTICE, pending).commit();
    }

    /**
     * Whether the home-screen button opens the clock straight away.
     *
     * On by default (issue #39): a clock app whose icon opens a settings screen is a clock app that
     * costs a press every morning. It was off while the settings screen was the only way back in
     * from an unusable picture; the mark now detects that case by itself and sends the tap to the
     * settings anyway — see {@link com.reteclock.core.LaunchRoute}. Anybody who preferred the
     * settings first still has the switch, and a stored answer of either kind is kept.
     */
    public static boolean directStart(Context context) {
        return prefs(context).getBoolean(KEY_DIRECT_START, true);
    }

    public static void setDirectStart(Context context, boolean direct) {
        prefs(context).edit().putBoolean(KEY_DIRECT_START, direct).commit();
    }

    /**
     * Whether the timer shows on the clock at all.
     *
     * Off by default, and off means off: the clock draws exactly what it drew before the timer
     * existed, and costs exactly what it cost.
     */
    public static boolean timerOn(Context context) {
        return prefs(context).getBoolean(KEY_TIMER_ON, false);
    }

    /**
     * Switching the timer off stops whatever was running, rather than parking it.
     *
     * Off means the hourglass leaves the screen, and a countdown nobody can see is a countdown
     * nobody can stop — it would come back, still going, whenever the timer was switched on again,
     * and speak in the meantime. This is a stop, not a pause: the run is forgotten.
     */
    public static void setTimerOn(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_TIMER_ON, on).commit();
        if (!on) {
            forgetRun(context);
        }
    }

    /**
     * The presets, as the core writes them.
     *
     * A first run finds the starter set rather than an empty list: a timer with no presets offers
     * no way to understand what a preset is for.
     */
    public static java.util.List<com.reteclock.core.TimerPreset> timerPresets(Context context) {
        String stored = prefs(context).getString(KEY_TIMER_PRESETS, null);
        if (stored == null) {
            return com.reteclock.core.TimerPresets.starter();
        }
        return com.reteclock.core.TimerPresets.parse(stored);
    }

    public static void setTimerPresets(Context context,
            java.util.List<com.reteclock.core.TimerPreset> presets) {
        prefs(context).edit()
                .putString(KEY_TIMER_PRESETS, com.reteclock.core.TimerPresets.toText(presets))
                .commit();
    }

    /** Which preset the hourglass last chose, by position; clamped to what exists. */
    public static int timerChosen(Context context) {
        int at = prefs(context).getInt(KEY_TIMER_CHOSEN, 0);
        int count = timerPresets(context).size();
        if (count == 0) {
            return 0;
        }
        return at < 0 ? 0 : at >= count ? count - 1 : at;
    }

    public static void setTimerChosen(Context context, int index) {
        prefs(context).edit().putInt(KEY_TIMER_CHOSEN, Math.max(0, index)).commit();
    }

    /**
     * Whether the clock keeps the lock screen away and stays up indefinitely.
     *
     * Off by default: showing over a lock screen is not something to do to somebody without being
     * asked. On, the clock behaves the way it already does when the charger starts it — the screen
     * stays on, the keyguard is dismissed, and nothing takes the screen away from it.
     */
    public static boolean stayUnlocked(Context context) {
        return prefs(context).getBoolean(KEY_STAY_UNLOCKED, false);
    }

    public static void setStayUnlocked(Context context, boolean stay) {
        prefs(context).edit().putBoolean(KEY_STAY_UNLOCKED, stay).commit();
    }

    /**
     * The running timer, as three numbers, so it survives leaving the clock and coming back — and
     * so the screensaver can show what the clock started. See {@link com.reteclock.core.TimerMemory}.
     */
    /** Whether the strip is put away, leaving only the hourglass on the clock face. */
    public static boolean timerHidden(Context context) {
        return prefs(context).getBoolean(KEY_TIMER_HIDDEN, false);
    }

    public static void setTimerHidden(Context context, boolean hidden) {
        prefs(context).edit().putBoolean(KEY_TIMER_HIDDEN, hidden).commit();
    }

    // ---- sunrise and sunset (issue #55, RFC-0015) -----------------------------------------

    /** Where the sun is reckoned from, in the clock's own time; {@code NONE} while unset. */
    public static com.reteclock.core.SunClock sunClock(final Context context) {
        double lat = coordinate(prefs(context).getString(KEY_SUN_LATITUDE, ""));
        double lon = coordinate(prefs(context).getString(KEY_SUN_LONGITUDE, ""));
        if (!com.reteclock.core.SunClock.validLatitude(lat)
                || !com.reteclock.core.SunClock.validLongitude(lon)) {
            return com.reteclock.core.SunClock.NONE;
        }
        return new com.reteclock.core.SunClock(lat, lon,
                new com.reteclock.core.WakeSchedule.TimeBase() {
                    @Override
                    public int offsetMinutesAt(long epochMillis) {
                        return offsetMinutes(context, epochMillis);
                    }
                },
                sunRules(context));
    }

    private static double coordinate(String text) {
        try {
            return text == null || text.trim().isEmpty() ? Double.NaN
                    : Double.parseDouble(text.trim());
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    /**
     * The whole set of conventions the sun's day is read by: the set chosen from the published
     * ones, or the numbers the user has changed since (issue #56).
     */
    public static com.reteclock.core.SunRules sunRules(Context context) {
        SharedPreferences p = prefs(context);
        com.reteclock.core.SunRules fallback = com.reteclock.core.SunRules.of(
                sunTwilight(context), sunShadow(context), sunHighRule(context));
        return new com.reteclock.core.SunRules(
                p.getInt(KEY_SUN_DAWN_TENTHS, fallback.dawnTenths),
                p.getInt(KEY_SUN_DUSK_TENTHS, fallback.duskTenths),
                p.getInt(KEY_SUN_DUSK_MINUTES, 0),
                p.getInt(KEY_SUN_EVENING_TENTHS, 0),
                sunShadow(context),
                p.getBoolean(KEY_SUN_NIGHT_TO_DAWN, false),
                sunHighRule(context));
    }

    /** Stores conventions the user wrote themselves: they are nobody's published set. */
    public static void setSunRules(Context context, com.reteclock.core.SunRules rules) {
        setSunRules(context, rules, com.reteclock.core.SunMethods.CUSTOM);
    }

    /**
     * Stores a set of conventions and says which published set was <em>chosen</em> to get them.
     *
     * The id is remembered rather than worked out from the numbers, because the numbers cannot say
     * it. The app's own defaults — 18° and 18° — are also the numbers Karachi publishes, and before
     * this was remembered a clock that had never been touched said the user followed Karachi and
     * wrote Fajr, Asr and Isha beside its own names. Nobody had chosen that. A set is a choice, and
     * an unmade choice is {@code CUSTOM}.
     */
    public static void setSunRules(Context context, com.reteclock.core.SunRules rules,
            int methodId) {
        prefs(context).edit()
                .putInt(KEY_SUN_DAWN_TENTHS, rules.dawnTenths)
                .putInt(KEY_SUN_DUSK_TENTHS, rules.duskTenths)
                .putInt(KEY_SUN_DUSK_MINUTES, rules.duskMinutesAfterEvening)
                .putInt(KEY_SUN_EVENING_TENTHS, rules.eveningTenths)
                .putBoolean(KEY_SUN_NIGHT_TO_DAWN, rules.nightEndsAtDawn)
                .putInt(KEY_SUN_SHADOW, rules.shadowMultiple)
                .putInt(KEY_SUN_HIGH_RULE, rules.highRule)
                .putInt(KEY_SUN_METHOD, methodId)
                .putBoolean(KEY_SUN_METHOD_CHOSEN,
                        methodId != com.reteclock.core.SunMethods.CUSTOM)
                .commit();
        WakeBells.rearm(context);
    }

    /**
     * Which published set the user chose, or {@code CUSTOM} when they chose none.
     *
     * The stored choice is checked against the numbers in force before it is believed: an imported
     * settings file, or a number edited by a path that forgot to say so, must not leave a body's
     * name on numbers that are no longer its own.
     */
    public static int sunMethod(Context context) {
        // 0.46.0 to 0.48.0 stored an id worked out from the numbers rather than one chosen, and
        // the app's own defaults are Karachi's numbers — so an id from those builds says nothing
        // about what its owner follows and is not believed. Pressing a set writes the flag.
        if (!prefs(context).getBoolean(KEY_SUN_METHOD_CHOSEN, false)) {
            return com.reteclock.core.SunMethods.CUSTOM;
        }
        int stored = prefs(context).getInt(KEY_SUN_METHOD, com.reteclock.core.SunMethods.CUSTOM);
        if (stored == com.reteclock.core.SunMethods.CUSTOM) {
            return com.reteclock.core.SunMethods.CUSTOM;
        }
        return com.reteclock.core.SunMethods.idOf(sunRules(context)) == stored
                ? stored : com.reteclock.core.SunMethods.CUSTOM;
    }

    /** Whether the names the chosen set uses are shown beside the app's own. */
    public static boolean sunShowNames(Context context) {
        return prefs(context).getBoolean(KEY_SUN_SHOW_NAMES, true);
    }

    public static void setSunShowNames(Context context, boolean shown) {
        prefs(context).edit().putBoolean(KEY_SUN_SHOW_NAMES, shown).commit();
    }

    /** The angle dawn and dusk are read at, in degrees below the horizon (issue #56). */
    public static int sunTwilight(Context context) {
        return com.reteclock.core.SunTimes.twilightChoice(prefs(context).getInt(
                KEY_SUN_TWILIGHT, com.reteclock.core.SunTimes.DEFAULT_TWILIGHT_DEGREES));
    }

    public static void setSunTwilight(Context context, int degrees) {
        prefs(context).edit().putInt(KEY_SUN_TWILIGHT,
                com.reteclock.core.SunTimes.twilightChoice(degrees)).commit();
        WakeBells.rearm(context);
    }

    /** How many times its own height a shadow grows by for the afternoon event. */
    public static int sunShadow(Context context) {
        return com.reteclock.core.SunTimes.shadowChoice(prefs(context).getInt(
                KEY_SUN_SHADOW, com.reteclock.core.SunTimes.DEFAULT_SHADOW_MULTIPLE));
    }

    public static void setSunShadow(Context context, int multiple) {
        prefs(context).edit().putInt(KEY_SUN_SHADOW,
                com.reteclock.core.SunTimes.shadowChoice(multiple)).commit();
        WakeBells.rearm(context);
    }

    /** The convention for a day the sun never reaches the angle; none by default. */
    public static int sunHighRule(Context context) {
        return com.reteclock.core.SunTimes.highChoice(prefs(context).getInt(
                KEY_SUN_HIGH_RULE, com.reteclock.core.SunTimes.DEFAULT_HIGH_RULE));
    }

    public static void setSunHighRule(Context context, int rule) {
        prefs(context).edit().putInt(KEY_SUN_HIGH_RULE,
                com.reteclock.core.SunTimes.highChoice(rule)).commit();
        WakeBells.rearm(context);
    }

    public static String sunPlace(Context context) {
        return prefs(context).getString(KEY_SUN_PLACE, "");
    }

    /**
     * Stores the place. Coordinates are kept as text, so a phone never rounds what was typed. The
     * wake-up held with the system is worked out again, since a bell at sunrise may have moved.
     */
    public static void setSunPlace(Context context, double latitude, double longitude, String name) {
        prefs(context).edit()
                .putString(KEY_SUN_LATITUDE, Double.toString(latitude))
                .putString(KEY_SUN_LONGITUDE, Double.toString(longitude))
                .putString(KEY_SUN_PLACE, name == null ? "" : name)
                .commit();
        WakeBells.rearm(context);
    }

    // ---- the spoken time (issue #57) -------------------------------------------------------

    /**
     * Whether a tap on the clock face has the phone say what time it is.
     *
     * Off unless it is asked for: a clock that speaks when it is touched would be a surprise on a
     * bedside table, and the tap already has a job — stopping whatever is ringing, which keeps it.
     */
    /**
     * Whether the clock says the time as each hour turns, while it or the screensaver is showing
     * (issue #67). Off unless switched on.
     */
    public static boolean speakHour(Context context) {
        return prefs(context).getBoolean(KEY_SPEAK_HOUR, false);
    }

    public static void setSpeakHour(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_SPEAK_HOUR, on).commit();
    }

    public static boolean speakTime(Context context) {
        return prefs(context).getBoolean(KEY_SPEAK_TIME, false);
    }

    public static void setSpeakTime(Context context, boolean spoken) {
        prefs(context).edit().putBoolean(KEY_SPEAK_TIME, spoken).commit();
    }

    /**
     * What a tap says now: the user's own sentence while it is switched on (T116), otherwise the
     * reading of this app's own clock in the style chosen, and nothing around it (T111).
     */
    public static String spokenTimeNow(Context context) {
        if (spokenTemplateOn(context)) {
            return spokenSentence(context, spokenTemplate(context), System.currentTimeMillis());
        }
        long now = System.currentTimeMillis();
        com.reteclock.core.CivilTime at = com.reteclock.core.CivilTime.of(
                now, offsetMinutes(context, now));
        return com.reteclock.core.SpokenTime.utterance(at.hour, at.minute, hour12(context),
                markers(context), spokenTimeStyle(context));
    }

    /** A sentence with its fields filled in for this moment, in the clock's own time and calendar. */
    public static String spokenSentence(Context context, String template, long epochMillis) {
        return com.reteclock.core.SpokenTemplate.render(template,
                spokenMoment(context, epochMillis), spokenWords(context));
    }

    /** The moment as the clock shows it: its own offset, its own calendar. */
    public static com.reteclock.core.SpokenTemplate.Moment spokenMoment(Context context,
            long epochMillis) {
        com.reteclock.core.CivilTime at = com.reteclock.core.CivilTime.of(
                epochMillis, offsetMinutes(context, epochMillis));
        return com.reteclock.core.SpokenTemplate.moment(at.jdn, at.hour, at.minute, at.second,
                calendarSystem(context), hijriOffset(context));
    }

    /**
     * The words the fields are said with. The built-in names are the voice's language, from the
     * platform's own locale data, because the voice is what says them; the user's own names and
     * AM/PM words win where they wrote any.
     */
    public static com.reteclock.core.SpokenTemplate.Words spokenWords(Context context) {
        java.util.Locale locale = ttsLocale(context);
        String[] months = null;
        String[] weekdays = null;
        String am = "AM";
        String pm = "PM";
        try {
            java.text.DateFormatSymbols symbols = new java.text.DateFormatSymbols(locale);
            months = symbols.getMonths();
            // The platform's weekdays are 1-based, Sunday at 1; the app's are Sunday at 0.
            String[] raw = symbols.getWeekdays();
            if (raw != null && raw.length >= 8) {
                weekdays = new String[7];
                System.arraycopy(raw, 1, weekdays, 0, 7);
            }
            String[] halves = symbols.getAmPmStrings();
            if (halves != null && halves.length >= 2) {
                am = halves[0];
                pm = halves[1];
            }
        } catch (RuntimeException e) {
            // A locale the platform has no data for is said in English.
        }
        int system = calendarSystem(context);
        return com.reteclock.core.SpokenTemplate.Words.of(hour12(context), markers(context), am, pm,
                months, weekdays, spokenNames(context, system), spokenNamesOn(context),
                calendarNameStyle(context, system));
    }

    /**
     * The user's own timer keys (issue #63). Off unless asked for; a list never stored is the
     * defaults (the two page keys), and a list the user emptied stays empty.
     */
    public static com.reteclock.core.TimerKeys timerKeys(Context context) {
        return com.reteclock.core.TimerKeys.of(
                prefs(context).getBoolean(KEY_TIMER_KEYS_ON, false),
                prefs(context).getString(KEY_TIMER_KEYS_START_PAUSE, null),
                prefs(context).getString(KEY_TIMER_KEYS_STOP, null));
    }

    public static void setTimerKeys(Context context, com.reteclock.core.TimerKeys keys) {
        prefs(context).edit()
                .putBoolean(KEY_TIMER_KEYS_ON, keys.on())
                .putString(KEY_TIMER_KEYS_START_PAUSE, keys.startPauseText())
                .putString(KEY_TIMER_KEYS_STOP, keys.stopText())
                .commit();
    }

    public static void setTimerKeysOn(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_TIMER_KEYS_ON, on).commit();
    }

    /** Whether a tap says the user's own sentence. Off unless asked for. */
    public static boolean spokenTemplateOn(Context context) {
        return prefs(context).getBoolean(KEY_SPOKEN_TEMPLATE_ON, false);
    }

    public static void setSpokenTemplateOn(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_SPOKEN_TEMPLATE_ON, on).commit();
    }

    /** The user's own sentence as they wrote it; "" means the default one. */
    public static String spokenTemplate(Context context) {
        return prefs(context).getString(KEY_SPOKEN_TEMPLATE, "");
    }

    public static void setSpokenTemplate(Context context, String template) {
        // One line: the settings file keeps one value to a line.
        String line = template == null ? "" : template.replace('\n', ' ').replace('\r', ' ');
        prefs(context).edit().putString(KEY_SPOKEN_TEMPLATE, line).commit();
    }

    /** Whether the user's own spoken names are said. Switching it off keeps them. */
    public static boolean spokenNamesOn(Context context) {
        return prefs(context).getBoolean(KEY_SPOKEN_NAMES_ON, false);
    }

    public static void setSpokenNamesOn(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_SPOKEN_NAMES_ON, on).commit();
    }

    /** The names the user wrote for saying one calendar's months and weekdays. */
    public static CustomNames spokenNames(Context context, int system) {
        return CustomNames.parse(
                prefs(context).getString(KEY_SPOKEN_MONTHS + system, ""),
                prefs(context).getString(KEY_SPOKEN_WEEKDAYS + system, ""));
    }

    public static void setSpokenNames(Context context, int system, CustomNames names) {
        prefs(context).edit()
                .putString(KEY_SPOKEN_MONTHS + system, names.monthsText())
                .putString(KEY_SPOKEN_WEEKDAYS + system, names.weekdaysText())
                .commit();
    }

    /**
     * The speech engine to speak with, or "" for the phone's default. One choice for everything
     * the app says — the time and the timer's messages alike.
     */
    public static String ttsEngine(Context context) {
        return prefs(context).getString(KEY_TTS_ENGINE, "");
    }

    public static void setTtsEngine(Context context, String engine) {
        prefs(context).edit().putString(KEY_TTS_ENGINE, engine == null ? "" : engine).commit();
    }

    /** The language to speak in, as a tag, or "" for the phone's own language. */
    public static String ttsLanguage(Context context) {
        String tag = prefs(context).getString(KEY_TTS_LANGUAGE, "");
        java.util.List<String> parts = com.reteclock.core.VoiceLocale.parse(tag);
        return parts == null ? "" : com.reteclock.core.VoiceLocale.tag(parts.get(0), parts.get(1));
    }

    public static void setTtsLanguage(Context context, String tag) {
        prefs(context).edit().putString(KEY_TTS_LANGUAGE, tag == null ? "" : tag).commit();
    }

    /** The locale speech is asked for: the chosen one, or the phone's. */
    public static java.util.Locale ttsLocale(Context context) {
        java.util.List<String> parts = com.reteclock.core.VoiceLocale.parse(ttsLanguage(context));
        return parts == null ? java.util.Locale.getDefault()
                : new java.util.Locale(parts.get(0), parts.get(1));
    }

    // ---- sleep mode (issue #54, RFC-0014) -------------------------------------------------

    /** Whether the sleep button is on the clock. On unless it is turned off. */
    public static boolean sleepButton(Context context) {
        return prefs(context).getBoolean(KEY_SLEEP_BUTTON, true);
    }

    public static void setSleepButton(Context context, boolean shown) {
        prefs(context).edit().putBoolean(KEY_SLEEP_BUTTON, shown).commit();
    }

    /** The screen's brightness while asleep, in per cent, or {@code BRIGHTNESS_UNCHANGED}. */
    public static int sleepBrightness(Context context) {
        return com.reteclock.core.SleepMode.brightnessChoice(prefs(context).getInt(
                KEY_SLEEP_BRIGHTNESS, com.reteclock.core.SleepMode.DEFAULT_BRIGHTNESS));
    }

    public static void setSleepBrightness(Context context, int percent) {
        prefs(context).edit().putInt(KEY_SLEEP_BRIGHTNESS,
                com.reteclock.core.SleepMode.brightnessChoice(percent)).commit();
    }

    public static boolean sleepNoBackground(Context context) {
        return prefs(context).getBoolean(KEY_SLEEP_NO_BACKGROUND, true);
    }

    public static void setSleepNoBackground(Context context, boolean off) {
        prefs(context).edit().putBoolean(KEY_SLEEP_NO_BACKGROUND, off).commit();
    }

    public static boolean sleepHidesTimer(Context context) {
        return prefs(context).getBoolean(KEY_SLEEP_HIDE_TIMER, true);
    }

    public static void setSleepHidesTimer(Context context, boolean hide) {
        prefs(context).edit().putBoolean(KEY_SLEEP_HIDE_TIMER, hide).commit();
    }

    /** The schedule: whether a window opens by itself, on which days, from when to when. */
    public static com.reteclock.core.SleepMode sleepMode(Context context) {
        SharedPreferences p = prefs(context);
        com.reteclock.core.SleepMode d = com.reteclock.core.SleepMode.DEFAULT;
        return new com.reteclock.core.SleepMode(p.getBoolean(KEY_SLEEP_SCHEDULED, d.scheduled),
                p.getInt(KEY_SLEEP_DAYS, d.days), p.getInt(KEY_SLEEP_START, d.startMinute),
                p.getInt(KEY_SLEEP_END, d.endMinute));
    }

    /**
     * Stores the schedule. A press in force is dropped with it: it was measured against the old
     * edges, and whoever has just set the times expects to see them take effect.
     */
    public static void setSleepMode(Context context, com.reteclock.core.SleepMode mode) {
        prefs(context).edit()
                .putBoolean(KEY_SLEEP_SCHEDULED, mode.scheduled)
                .putInt(KEY_SLEEP_DAYS, mode.days)
                .putInt(KEY_SLEEP_START, mode.startMinute)
                .putInt(KEY_SLEEP_END, mode.endMinute)
                .putInt(KEY_SLEEP_PRESS, com.reteclock.core.SleepMode.PRESS_NONE)
                .commit();
    }

    /** The local stamp the sleep schedule is measured in: the bells' time, at the app's offset. */
    public static long sleepStamp(Context context, long nowMillis) {
        return com.reteclock.core.Bells.stampOf(nowMillis, offsetMinutes(context, nowMillis));
    }

    public static int sleepPress(Context context) {
        return prefs(context).getInt(KEY_SLEEP_PRESS, com.reteclock.core.SleepMode.PRESS_NONE);
    }

    public static long sleepPressUntil(Context context) {
        return prefs(context).getLong(KEY_SLEEP_PRESS_UNTIL, 0L);
    }

    /**
     * Whether the clock is asleep now. The one place the background, the timer's strip, the
     * brightness and the button all ask, so they cannot disagree (RFC-0014).
     */
    public static boolean sleepInForce(Context context, long nowMillis) {
        return sleepMode(context).asleep(sleepStamp(context, nowMillis), sleepPress(context),
                sleepPressUntil(context));
    }

    /**
     * The sleep button, or a tap that wakes: the other state from the one in force, lasting until
     * the schedule's next edge.
     */
    public static void setSleepPressed(Context context, boolean asleep, long nowMillis) {
        long stamp = sleepStamp(context, nowMillis);
        prefs(context).edit()
                .putInt(KEY_SLEEP_PRESS, asleep ? com.reteclock.core.SleepMode.PRESS_ASLEEP
                        : com.reteclock.core.SleepMode.PRESS_AWAKE)
                .putLong(KEY_SLEEP_PRESS_UNTIL, sleepMode(context).pressUntil(stamp))
                .commit();
    }

    /** Whether the timer's strip is emptied now: hidden by hand, or put away by sleep mode. */
    public static boolean timerHiddenInForce(Context context, long nowMillis) {
        return timerHidden(context)
                || (sleepHidesTimer(context) && sleepInForce(context, nowMillis));
    }

    /**
     * Whether the timer writes down what it did.
     *
     * Off unless it is turned on. A record of when somebody was at home and what they were doing is
     * personal information, and personal information is not something an app starts keeping because
     * a version arrived that could.
     */
    /**
     * Whether the layout editor draws the background behind the boxes.
     *
     * On by default: arranging a clock against a black rectangle when it will be seen against a
     * photograph is arranging it blind, which is what issue #47 said. Off is for when the picture
     * is busy enough that the outlines are hard to follow.
     */
    /**
     * Whether the clock keeps a margin clear of the screen's edges.
     *
     * Off unless it is asked for. It is for a television that overscans — one made in the last ten
     * years does not — and nothing inside the app can tell which kind of set it is on, so the
     * person looking at the screen decides. See {@link com.reteclock.core.SafeArea}.
     */
    /**
     * How good an animation is allowed to look (RFC-0011).
     *
     * Never above what this Android can do — a setting can arrive from a faster phone's package —
     * and never above what this phone has actually survived, which is what the trial is for.
     */
    public static int imageQuality(Context context) {
        int stored = prefs(context).getInt(KEY_IMAGE_QUALITY,
                com.reteclock.core.ImageQuality.FLOOR);
        int allowed = com.reteclock.core.ImageQuality.allowedOn(stored,
                android.os.Build.VERSION.SDK_INT);
        return refusedImageStep(context, allowed)
                ? com.reteclock.core.ImageQuality.demoted(allowed) : allowed;
    }

    /**
     * Writes the step. **Only the trial calls this**, and only after the trial has been survived.
     *
     * The rule the whole design rests on: a step is not saved when it is chosen. See
     * {@link com.reteclock.core.ImageTrial} and RFC-0011.
     */
    public static void setImageQuality(Context context, int step) {
        prefs(context).edit().putInt(KEY_IMAGE_QUALITY,
                com.reteclock.core.ImageQuality.of(step)).commit();
    }

    /**
     * Marks that a trial of this step is about to begin — the only thing written until it passes.
     *
     * If the app dies or hangs while the trial runs, this mark is all that survives, and the next
     * start reads it as "that step killed us" (see {@link #trialSurvived}).
     */
    public static void beginImageTrial(Context context, int step) {
        prefs(context).edit().putInt(KEY_IMAGE_TRIAL,
                com.reteclock.core.ImageQuality.of(step)).commit();
    }

    /** Clears the mark: the trial finished, one way or the other, and said so. */
    public static void endImageTrial(Context context) {
        prefs(context).edit().remove(KEY_IMAGE_TRIAL).commit();
    }

    /** The step a trial was in the middle of when the app last stopped, or -1 for none. */
    public static int unfinishedImageTrial(Context context) {
        return prefs(context).getInt(KEY_IMAGE_TRIAL, -1);
    }

    /**
     * Reads a trial that never finished, refuses that step, and clears the mark. Called once, at
     * the start of a run.
     *
     * A mark still on disc means the run that wrote it never got to the end of its trial — it was
     * killed, or it hung. That is the answer the trial existed to get, and it is remembered here so
     * the step is refused rather than offered again as though nothing had happened.
     *
     * @return the step that did not survive, or -1 when the last trial ended properly
     */
    public static int readUnfinishedTrial(Context context) {
        int step = unfinishedImageTrial(context);
        if (step < 0) {
            return -1;
        }
        refuseImageStep(context, step);
        endImageTrial(context);
        return step;
    }

    /**
     * Remembers that this phone did not survive a trial of this step.
     *
     * Kept as the lowest step that failed, so refusing one refuses everything above it: a phone that
     * died on "Better" will not be offered "As it came" as though it were a fresh question.
     */
    public static void refuseImageStep(Context context, int step) {
        int already = prefs(context).getInt(KEY_IMAGE_REFUSED, Integer.MAX_VALUE);
        prefs(context).edit().putInt(KEY_IMAGE_REFUSED,
                Math.min(already, com.reteclock.core.ImageQuality.of(step))).commit();
    }

    /** Whether this step, or one above it, has already failed on this phone. */
    public static boolean refusedImageStep(Context context, int step) {
        return com.reteclock.core.ImageQuality.of(step)
                >= prefs(context).getInt(KEY_IMAGE_REFUSED, Integer.MAX_VALUE);
    }

    /** Forgets the refusals, for somebody who wants to try again after clearing pictures out. */
    public static void forgetImageRefusals(Context context) {
        prefs(context).edit().remove(KEY_IMAGE_REFUSED).commit();
    }

    public static boolean safeArea(Context context) {
        return prefs(context).getBoolean(KEY_SAFE_AREA, false);
    }

    public static void setSafeArea(Context context, boolean wanted) {
        prefs(context).edit().putBoolean(KEY_SAFE_AREA, wanted).commit();
    }

    /** Whether this is running on a television, which the clock asks before offering some things. */
    public static boolean onTelevision(Context context) {
        try {
            android.app.UiModeManager modes = (android.app.UiModeManager)
                    context.getSystemService(Context.UI_MODE_SERVICE);
            return modes != null && modes.getCurrentModeType()
                    == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION;
        } catch (RuntimeException notAsked) {
            return false;
        }
    }

    public static boolean editorBackground(Context context) {
        return prefs(context).getBoolean(KEY_EDITOR_BACKGROUND, true);
    }

    public static void setEditorBackground(Context context, boolean shown) {
        prefs(context).edit().putBoolean(KEY_EDITOR_BACKGROUND, shown).commit();
    }

    /** The one picture that stands for the background where only one can be shown. */
    public static String firstBackgroundName(Context context) {
        java.util.List<String> ordered = new java.util.ArrayList<String>();
        for (com.reteclock.core.FontLibrary.Entry entry : orderedImages(context)) {
            ordered.add(entry.name);
        }
        return com.reteclock.core.ImageRoles.firstBackground(roles(context), ordered);
    }

    public static boolean timerLogKept(Context context) {
        return prefs(context).getBoolean(KEY_TIMER_LOG, false);
    }

    public static void setTimerLogKept(Context context, boolean kept) {
        prefs(context).edit().putBoolean(KEY_TIMER_LOG, kept).commit();
    }

    /** The log's ceiling in whole megabytes, as {@link com.reteclock.core.TimerLogSpace} takes it. */
    public static int timerLogCeilingMb(Context context) {
        return com.reteclock.core.TimerLogSpace.ceilingMb(prefs(context).getInt(
                KEY_TIMER_LOG_CEILING, com.reteclock.core.TimerLogSpace.DEFAULT_CEILING_MB));
    }

    /** How far down a trim goes, in whole megabytes; always kept below the ceiling. */
    public static int timerLogFloorMb(Context context) {
        return com.reteclock.core.TimerLogSpace.floorMb(
                prefs(context).getInt(KEY_TIMER_LOG_FLOOR,
                        com.reteclock.core.TimerLogSpace.DEFAULT_FLOOR_MB),
                prefs(context).getInt(KEY_TIMER_LOG_CEILING,
                        com.reteclock.core.TimerLogSpace.DEFAULT_CEILING_MB));
    }

    /** Both numbers at once, because a floor is only meaningful against its own ceiling. */
    public static void setTimerLogSize(Context context, int ceilingMb, int floorMb) {
        int ceiling = com.reteclock.core.TimerLogSpace.ceilingMb(ceilingMb);
        prefs(context).edit()
                .putInt(KEY_TIMER_LOG_CEILING, ceiling)
                .putInt(KEY_TIMER_LOG_FLOOR,
                        com.reteclock.core.TimerLogSpace.floorMb(floorMb, ceiling))
                .commit();
    }

    public static void rememberRun(Context context, String identity, long originMs,
            long pausedAtMs, long startEpochMs) {
        prefs(context).edit()
                .putString(KEY_RUN_PRESET, identity)
                .putLong(KEY_RUN_ORIGIN, originMs)
                .putLong(KEY_RUN_PAUSED_AT, pausedAtMs)
                .putLong(KEY_RUN_STARTED, startEpochMs)
                .commit();
    }

    /**
     * When the remembered run began, by the wall clock.
     *
     * Kept beside the run rather than worked out from it: the run's own origin moves forward every
     * time somebody pauses, so subtracting it from the present would say a run that was paused for
     * ten minutes began ten minutes later than it did.
     */
    public static long runStarted(Context context) {
        return prefs(context).getLong(KEY_RUN_STARTED, 0L);
    }

    /**
     * The last run written into the log, named so the same one is not written twice.
     *
     * A finished run stays on the strip, and every view the screen builds afterwards notices it
     * has finished — so the screen has to know which endings it has already heard about.
     */
    public static boolean runAlreadyLogged(Context context, String stamp) {
        return prefs(context).getString(KEY_RUN_LOGGED, "").equals(stamp);
    }

    public static void markRunLogged(Context context, String stamp) {
        prefs(context).edit().putString(KEY_RUN_LOGGED, stamp).commit();
    }

    /**
     * The effects the setters carry, for a batch that was written without them: the web form and
     * an import (RFC-0019, finding 8). {@code stored} is what the batch wrote.
     */
    public static void applyEffects(Context context, java.util.Map<String, String> stored) {
        if (com.reteclock.core.SettingEffects.forgetsRun(stored)) {
            forgetRun(context);
        }
        if (com.reteclock.core.SettingEffects.dropsSleepPress(stored)) {
            prefs(context).edit()
                    .putInt(KEY_SLEEP_PRESS, com.reteclock.core.SleepMode.PRESS_NONE).commit();
        }
    }

    public static void forgetRun(Context context) {
        prefs(context).edit()
                .putLong(KEY_RUN_ORIGIN, com.reteclock.core.TimerMemory.NONE)
                .putString(KEY_RUN_PRESET, "")
                .commit();
    }

    public static long runOrigin(Context context) {
        return prefs(context).getLong(KEY_RUN_ORIGIN, com.reteclock.core.TimerMemory.NONE);
    }

    /** Which preset the stored run belongs to; a run is only taken up by that same preset. */
    public static String runPreset(Context context) {
        return prefs(context).getString(KEY_RUN_PRESET, "");
    }

    public static long runPausedAt(Context context) {
        return prefs(context).getLong(KEY_RUN_PAUSED_AT, -1L);
    }

    /**
     * What the speech engine turned out to be capable of, learned the last time one was started.
     *
     * Written by the timer's voice and read by the settings screen, which is the only place that
     * can tell the user their typed message will never be heard on this device.
     */
    public static void rememberVoice(Context context, int init, int language) {
        prefs(context).edit()
                .putInt(KEY_VOICE_INIT, init)
                .putInt(KEY_VOICE_LANG, language)
                .commit();
    }

    /** {@link com.reteclock.core.VoiceState}'s summary for this device. */
    public static int voiceSummary(Context context) {
        return com.reteclock.core.VoiceState.summary(TimerVoice.engineInstalled(context),
                prefs(context).getInt(KEY_VOICE_INIT, com.reteclock.core.VoiceState.INIT_UNKNOWN),
                prefs(context).getInt(KEY_VOICE_LANG, com.reteclock.core.VoiceState.LANG_UNKNOWN));
    }

    /**
     * The timer's old sound / vibrate / silent choice. No longer shown (R129): kept, carried in the
     * settings file, and read as the default of the timer rows on the Volume card.
     */
    public static int timerAlert(Context context) {
        return prefs(context).getInt(KEY_TIMER_ALERT, ALERT_SOUND);
    }

    /** The fields that can each carry their own font, in the order the settings screen lists them. */
    public static final String[] FONT_ROLES = {
        ClockLayout.ROLE_HOUR,
        ClockLayout.ROLE_MINUTE,
        // AM or PM is a field like any other. It used to be drawn in whatever the hour happened to
        // be wearing, which meant it could not be styled and, where the time stacks, could not even
        // keep the hour's font.
        ClockLayout.ROLE_MERIDIEM,
        ClockLayout.ROLE_SECOND,
        ClockLayout.ROLE_WEEKDAY,
        ClockLayout.ROLE_MONTH_DAY,
        ClockLayout.ROLE_YEAR,
        ClockLayout.ROLE_QUOTE,
        ClockLayout.ROLE_CALENDAR_TITLE,
        ClockLayout.ROLE_CALENDAR_WEEKDAY,
        ClockLayout.ROLE_CALENDAR_DAY,
    };

    /**
     * The font chosen for one field, or "" for the system font.
     *
     * Before fonts were per-field there was a single choice under KEY_FONT. It is still read as the
     * starting value for every field, so nobody's setting is lost by upgrading.
     */
    public static String fontNameFor(Context context, String role) {
        return prefs(context).getString(KEY_FONT + "_" + role, fontName(context));
    }

    public static void setFontNameFor(Context context, String role, String name) {
        prefs(context).edit().putString(KEY_FONT + "_" + role, name == null ? "" : name).commit();
    }

    /**
     * That field's font file, or null to draw it with the system font.
     *
     * Null also when the setting names a font that has since been deleted, so removing a font in
     * use leaves a working clock rather than a blank one.
     */
    public static File fontFileFor(Context context, String role) {
        return fonts(context).file(fontNameFor(context, role));
    }

    /** The font every field started from, kept only so an existing setting still means something. */
    public static String fontName(Context context) {
        return prefs(context).getString(KEY_FONT, "");
    }

    public static void setFontName(Context context, String name) {
        prefs(context).edit().putString(KEY_FONT, name == null ? "" : name).commit();
    }

    /**
     * A decoration for one field.
     *
     * Before decorations were per-field there was a single flag for the whole clock. It is still
     * read as the starting value for every field, so nobody's setting is lost by upgrading — the
     * same arrangement the fonts use.
     */
    public static boolean decoration(Context context, String key, String role) {
        return prefs(context).getBoolean(key + "_" + role, defaultDecoration(context, key, role));
    }

    /**
     * What a field's decoration is before anyone has touched it.
     *
     * The hour and the minute start bold — see {@link ClockDefaults} — and that ignores the old
     * single flag, because in the versions that had it those two were drawn bold regardless of what
     * it said. Everything else falls back to that flag, so a decoration set before there were
     * per-field ones still means something.
     */
    private static boolean defaultDecoration(Context context, String key, String role) {
        if (KEY_BOLD.equals(key) && ClockDefaults.boldByDefault(role)) {
            return true;
        }
        // A field that was split out of another one inherits it. The calendar used to be drawn in
        // the date's style and AM/PM in the hour's; when they became fields of their own, falling
        // back to the old single flag instead would have changed how an existing clock looks —
        // switching an outline on where there was none, or off where there was one.
        String parent = ClockDefaults.splitFrom(role);
        if (parent != null && prefs(context).contains(key + "_" + parent)) {
            return prefs(context).getBoolean(key + "_" + parent, false);
        }
        return prefs(context).getBoolean(key, false);
    }

    public static void setDecoration(Context context, String key, String role, boolean enabled) {
        prefs(context).edit().putBoolean(key + "_" + role, enabled).commit();
    }

    public static boolean bold(Context context, String role) {
        return decoration(context, KEY_BOLD, role);
    }

    public static boolean italic(Context context, String role) {
        return decoration(context, KEY_ITALIC, role);
    }

    public static boolean underline(Context context, String role) {
        return decoration(context, KEY_UNDERLINE, role);
    }

    /** Whether the field is drawn with an outline in the opposite of the text colour. */
    public static boolean outline(Context context, String role) {
        return decoration(context, KEY_OUTLINE, role);
    }

    /**
     * The time's share of the screen, in whole percent — of the width when the screen is wide, of
     * the content height when it is tall. ClockOptions clamps, so a wild stored value cannot
     * break the layout.
     */
    public static int timePercent(Context context, String key) {
        int fallback = KEY_TIME_PERCENT_WIDE.equals(key)
                ? Math.round(ClockOptions.DEFAULT_TIME_FRACTION_WIDE * 100f)
                : Math.round(ClockOptions.DEFAULT_TIME_FRACTION_TALL * 100f);
        return prefs(context).getInt(key, fallback);
    }

    public static void setTimePercent(Context context, String key, int percent) {
        prefs(context).edit().putInt(key, percent).commit();
    }

    /** The colour a settings key holds; ClockColors resolves the pair before drawing. */
    /**
     * The colour in force for one of the two roles.
     *
     * With {@link #KEY_THEME_COLORS} on, both come from the phone's own light or dark theme
     * (issue #33) and the stored pair is left alone — it is what the clock goes back to when the
     * option is switched off. Every caller asks here, so the timer's chrome and the calendar follow
     * the theme as well without knowing anything about it.
     */
    public static int color(Context context, String key) {
        if (themeColors(context)) {
            boolean night = nightMode(context);
            return KEY_TEXT_COLOR.equals(key)
                    ? com.reteclock.core.ThemeColors.textFor(night)
                    : com.reteclock.core.ThemeColors.backgroundFor(night);
        }
        int fallback = KEY_TEXT_COLOR.equals(key)
                ? com.reteclock.core.ClockColors.DEFAULT_TEXT
                : com.reteclock.core.ClockColors.DEFAULT_BACKGROUND;
        return prefs(context).getInt(key, fallback);
    }

    /** The colour the user chose, whatever the theme is doing — what the settings screen shows. */
    public static int chosenColor(Context context, String key) {
        int fallback = KEY_TEXT_COLOR.equals(key)
                ? com.reteclock.core.ClockColors.DEFAULT_TEXT
                : com.reteclock.core.ClockColors.DEFAULT_BACKGROUND;
        return prefs(context).getInt(key, fallback);
    }

    /** Whether the clock takes its two colours from the system theme (issue #33). */
    public static boolean themeColors(Context context) {
        return prefs(context).getBoolean(KEY_THEME_COLORS, false);
    }

    public static void setThemeColors(Context context, boolean follow) {
        prefs(context).edit().putBoolean(KEY_THEME_COLORS, follow).commit();
    }

    /**
     * Whether the phone is in its dark theme.
     *
     * `UI_MODE_NIGHT_*` has been in `Configuration` since API 8, so this reads on every device the
     * app runs on; a phone with no theme of its own simply always answers "no", and the clock is
     * then black-on-white, which is what a light theme is.
     */
    public static boolean nightMode(Context context) {
        try {
            int mode = context.getResources().getConfiguration().uiMode
                    & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
            return mode == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        } catch (RuntimeException e) {
            return false;
        }
    }

    public static void setColor(Context context, String key, int color) {
        prefs(context).edit().putInt(key, color).commit();
    }

    /** Whether a saying is shown along the bottom. */
    /**
     * Whether the slow wander that spares the panel is running.
     *
     * On by default, and it should stay on for a phone left showing this for months — an OLED that
     * has drawn the same bright numerals in the same pixels does not recover. It is a setting
     * because a few pixels of movement is not what everybody wants on a phone they only glance at,
     * and because an LCD has nothing to burn in.
     */
    public static boolean burnInShift(Context context) {
        return prefs(context).getBoolean(KEY_BURN_IN_SHIFT, true);
    }

    public static void setBurnInShift(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_BURN_IN_SHIFT, on).commit();
    }

    /**
     * Whether OLED care is on (general settings, off by default).
     *
     * It overrides without writing: the colours, fonts, pictures, the colon and the drift below it
     * are the user's and stay stored as they were, and the clock asks the *InForce accessors, which
     * answer for OLED care while it is on and for the user's own choices when it is not. The layout
     * and the layout slides are not touched at all.
     */
    public static boolean oledCare(Context context) {
        return prefs(context).getBoolean(KEY_OLED_CARE, false);
    }

    public static void setOledCare(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_OLED_CARE, on).commit();
    }

    /**
     * Which way up the clock asks to be shown (issue #61).
     *
     * The system's own choice unless it is changed, which is what every clock did before: a phone
     * knows how it is being held. A device with no rotation sensor does not, and a clock on a wall
     * is the case this exists for.
     */
    public static int screenTurn(Context context) {
        return com.reteclock.core.ScreenTurn.of(
                prefs(context).getInt(KEY_SCREEN_TURN, com.reteclock.core.ScreenTurn.SYSTEM));
    }

    public static void setScreenTurn(Context context, int mode) {
        prefs(context).edit().putInt(KEY_SCREEN_TURN, com.reteclock.core.ScreenTurn.of(mode))
                .commit();
    }

    /** How a tap reads the time: as the clock writes it, or as two bare numbers (issue #62). */
    public static int spokenTimeStyle(Context context) {
        return com.reteclock.core.SpokenTime.styleOf(
                prefs(context).getInt(KEY_SPOKEN_TIME_STYLE,
                        com.reteclock.core.SpokenTime.STYLE_READING));
    }

    public static void setSpokenTimeStyle(Context context, int style) {
        prefs(context).edit()
                .putInt(KEY_SPOKEN_TIME_STYLE, com.reteclock.core.SpokenTime.styleOf(style))
                .commit();
    }

    /** The drift, which OLED care keeps on whatever the switch above it says. */
    public static boolean burnInShiftInForce(Context context) {
        return oledCare(context) || burnInShift(context);
    }

    /** The blinking colon, which OLED care keeps on: the colon is the one shape that never moves. */
    public static boolean blinkColonInForce(Context context) {
        return oledCare(context) || blinkColon(context);
    }

    /** The colour the clock draws with now: OLED care's fixed pair, or {@link #color}. */
    public static int colorInForce(Context context, String key) {
        if (oledCare(context)) {
            return KEY_TEXT_COLOR.equals(key)
                    ? com.reteclock.core.OledCare.TEXT_COLOR
                    : com.reteclock.core.OledCare.BACKGROUND_COLOR;
        }
        return color(context, key);
    }

    /**
     * Whether the clock shows the time and nothing else (issue #31).
     *
     * Off by default: the app it turns the clock back into is the app it used to be, and somebody
     * who has never asked for it should find the clock they already have.
     */
    /**
     * Whether the colon between the hour and the minute blinks once a second (issue #32).
     *
     * Off by default. It only has anything to do where the time is written on one line and so has a
     * colon — a wide screen; where the hour and the minute are stacked there is nothing to blink.
     */
    /**
     * Whether the AM/PM marker is kept while the clock shows only the time.
     *
     * On by default: a twelve-hour clock with no marker does not say which half of the day it is.
     * Somebody who wants the two numbers and nothing else can drop it, and the digits then take the
     * room it was keeping.
     */
    public static boolean markerShown(Context context) {
        return prefs(context).getBoolean(KEY_MARKER_SHOWN, true);
    }

    public static void setMarkerShown(Context context, boolean marker) {
        prefs(context).edit().putBoolean(KEY_MARKER_SHOWN, marker).commit();
    }

    public static boolean blinkColon(Context context) {
        return prefs(context).getBoolean(KEY_BLINK_COLON, false);
    }

    public static void setBlinkColon(Context context, boolean blink) {
        prefs(context).edit().putBoolean(KEY_BLINK_COLON, blink).commit();
    }

    public static boolean timeOnly(Context context) {
        return prefs(context).getBoolean(KEY_TIME_ONLY, false);
    }

    public static void setTimeOnly(Context context, boolean only) {
        prefs(context).edit().putBoolean(KEY_TIME_ONLY, only).commit();
    }

    public static boolean quoteOn(Context context) {
        return prefs(context).getBoolean(KEY_QUOTE_ON, false);
    }

    public static void setQuoteOn(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_QUOTE_ON, on).commit();
    }

    /** Whether a month's grid is drawn under the time. */
    public static boolean calendarOn(Context context) {
        return prefs(context).getBoolean(KEY_CALENDAR_ON, false);
    }

    public static void setCalendarOn(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_CALENDAR_ON, on).commit();
    }

    /** Whether the week is taken to begin on Monday rather than Sunday. */
    public static boolean calendarWeekStartsMonday(Context context) {
        return prefs(context).getBoolean(KEY_CALENDAR_MONDAY, false);
    }

    public static void setCalendarWeekStartsMonday(Context context, boolean monday) {
        prefs(context).edit().putBoolean(KEY_CALENDAR_MONDAY, monday).commit();
    }

    /** `Aug 2026` or `2026-08`; see {@link com.reteclock.core.MonthGrid}. */
    public static int calendarHeaderStyle(Context context) {
        return prefs(context).getInt(KEY_CALENDAR_HEADER, com.reteclock.core.MonthGrid.HEADER_NAME);
    }

    public static void setCalendarHeaderStyle(Context context, int style) {
        prefs(context).edit().putInt(KEY_CALENDAR_HEADER, style).commit();
    }

    /** The display options the clock draws with. */
    /** The clock takes its local time from the phone, as it always has. */
    public static final int TIME_SOURCE_PHONE = 0;
    /** Or from an offset the user set, because the phone's zone rules are out of date (RFC-0004). */
    public static final int TIME_SOURCE_MANUAL = 1;

    /** Which calendar the dates are counted in. */
    public static int calendarSystem(Context context) {
        return prefs(context).getInt(KEY_CALENDAR_SYSTEM, com.reteclock.core.Calendars.GREGORIAN);
    }

    public static void setCalendarSystem(Context context, int system) {
        prefs(context).edit().putInt(KEY_CALENDAR_SYSTEM, system).commit();
    }

    /**
     * The day the week is taken to begin on: 0 for Sunday, 1 for Monday, 6 for Saturday.
     *
     * Migrated from the old boolean the first time it is asked for, because a phone upgrading must
     * not have its week quietly rearranged.
     */
    public static int calendarWeekStart(Context context) {
        SharedPreferences prefs = prefs(context);
        if (!prefs.contains(KEY_CALENDAR_WEEK_START)) {
            return prefs.getBoolean(KEY_CALENDAR_MONDAY, false) ? 1 : 0;
        }
        return prefs.getInt(KEY_CALENDAR_WEEK_START, 0);
    }

    public static void setCalendarWeekStart(Context context, int weekStart) {
        prefs(context).edit().putInt(KEY_CALENDAR_WEEK_START, weekStart).commit();
    }

    /**
     * Which spelling of the month names, for one calendar.
     *
     * Stored per calendar rather than once, because "style 1" means a different thing in each: the
     * Coptic liturgical names, the Malay Hijri months, India's own spellings. One number shared
     * between them would carry a choice from one calendar to another that never made it.
     */
    public static int calendarNameStyle(Context context, int system) {
        return prefs(context).getInt(KEY_CALENDAR_SYSTEM + "_names_" + system, 0);
    }

    public static void setCalendarNameStyle(Context context, int system, int style) {
        prefs(context).edit().putInt(KEY_CALENDAR_SYSTEM + "_names_" + system, style).commit();
    }

    /** Whether the clock reads 1 to 12 with AM or PM rather than 0 to 23 (issue #24). */
    public static boolean hour12(Context context) {
        return prefs(context).getBoolean(KEY_HOUR12, false);
    }

    public static void setHour12(Context context, boolean twelve) {
        prefs(context).edit().putBoolean(KEY_HOUR12, twelve).commit();
    }

    /** How noon is written on a twelve-hour clock, and how midnight is — two questions. */
    public static int noonStyle(Context context) {
        return prefs(context).getInt(KEY_NOON_STYLE, ClockOptions.NOON_PM);
    }

    public static void setNoonStyle(Context context, int style) {
        prefs(context).edit().putInt(KEY_NOON_STYLE, style).commit();
    }

    /** Which numbers are written `08` rather than `8`. */
    public static Padding padding(Context context) {
        return Padding.ofBits(prefs(context).getInt(KEY_PADDING, Padding.DEFAULT_BITS));
    }

    public static void setPadding(Context context, Padding padding) {
        prefs(context).edit().putInt(KEY_PADDING, padding.bits()).commit();
    }

    public static int midnightStyle(Context context) {
        return prefs(context).getInt(KEY_MIDNIGHT_STYLE, ClockOptions.MIDNIGHT_AM);
    }

    public static void setMidnightStyle(Context context, int style) {
        prefs(context).edit().putInt(KEY_MIDNIGHT_STYLE, style).commit();
    }

    /** Whether the weekdays are drawn in English or in the calendar's own names. */
    public static int calendarWeekdayStyle(Context context, int system) {
        return prefs(context).getInt(KEY_CALENDAR_SYSTEM + "_weekdays_" + system, 0);
    }

    public static void setCalendarWeekdayStyle(Context context, int system, int style) {
        prefs(context).edit().putInt(KEY_CALENDAR_SYSTEM + "_weekdays_" + system, style).commit();
    }

    /** Whether the Gregorian month and day are shown as a small inverted badge. */
    public static boolean gregorianBadge(Context context) {
        return prefs(context).getBoolean(KEY_CALENDAR_BADGE, false);
    }

    public static void setGregorianBadge(Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_CALENDAR_BADGE, on).commit();
    }

    /** What the user shifted the Islamic date by to match their own community: -2..+2 days. */
    public static int hijriOffset(Context context) {
        return prefs(context).getInt(KEY_HIJRI_OFFSET, 0);
    }

    public static void setHijriOffset(Context context, int days) {
        prefs(context).edit().putInt(KEY_HIJRI_OFFSET, days).commit();
    }

    /** Whether the clock follows the phone's zone or an offset of its own. */
    public static int timeSource(Context context) {
        return prefs(context).getInt(KEY_TIME_SOURCE, TIME_SOURCE_PHONE);
    }

    public static void setTimeSource(Context context, int source) {
        prefs(context).edit().putInt(KEY_TIME_SOURCE, source).commit();
        WakeBells.changed(context);
    }

    /** Minutes east of UTC, when the clock is not following the phone. */
    public static int utcOffsetMinutes(Context context) {
        return prefs(context).getInt(KEY_UTC_OFFSET, phoneOffsetMinutes());
    }

    public static void setUtcOffsetMinutes(Context context, int minutes) {
        prefs(context).edit().putInt(KEY_UTC_OFFSET, minutes).commit();
        WakeBells.changed(context);
    }

    /** Which summer-time rule applies to that offset. */
    public static int summerTimePreset(Context context) {
        return prefs(context).getInt(KEY_DST_PRESET, SummerTime.PRESET_NONE);
    }

    public static void setSummerTimePreset(Context context, int preset) {
        prefs(context).edit().putInt(KEY_DST_PRESET, preset).commit();
        WakeBells.changed(context);
    }

    /**
     * The nine numbers behind the user's own rule, or the European ones if none are stored yet.
     *
     * The editing screen needs the numbers themselves, not the rule they build: a rule can be asked
     * what time it is, but not which Sunday of which month it was told about.
     */
    public static int[] customSummerNumbers(Context context) {
        String[] parts = prefs(context).getString(KEY_DST_CUSTOM, "").split(",");
        int[] n = new int[] {3, 0, SummerTime.LAST, 60, 10, 0, SummerTime.LAST, 60, 60};
        if (parts.length != 9) {
            return n;
        }
        try {
            for (int i = 0; i < 9; i++) {
                n[i] = Integer.parseInt(parts[i].trim());
            }
        } catch (NumberFormatException e) {
            return new int[] {3, 0, SummerTime.LAST, 60, 10, 0, SummerTime.LAST, 60, 60};
        }
        return n;
    }

    /** Writes the nine numbers back in the order {@link #customSummerNumbers} returns them. */
    public static void setCustomSummerNumbers(Context context, int[] n) {
        setCustomSummerTime(context, n[0], n[1], n[2], n[3], n[4], n[5], n[6], n[7], n[8]);
    }

    /**
     * A summer-time rule the user stated, as nine numbers, or null.
     *
     * Stored as one string because a rule is meaningless in pieces: a half-written one that
     * survived a crash would be a clock an hour out for half the year.
     */
    public static SummerTime customSummerTime(Context context) {
        String stored = prefs(context).getString(KEY_DST_CUSTOM, "");
        String[] parts = stored.split(",");
        if (parts.length != 9) {
            return null;
        }
        try {
            int[] n = new int[9];
            for (int i = 0; i < 9; i++) {
                n[i] = Integer.parseInt(parts[i].trim());
            }
            return SummerTime.custom(n[0], n[1], n[2], n[3], n[4], n[5], n[6], n[7], n[8]);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static void setCustomSummerTime(Context context, int startMonth, int startWeekday,
            int startOrdinal, int startMinutes, int endMonth, int endWeekday, int endOrdinal,
            int endMinutes, int amount) {
        prefs(context).edit().putString(KEY_DST_CUSTOM, startMonth + "," + startWeekday + ","
                + startOrdinal + "," + startMinutes + "," + endMonth + "," + endWeekday + ","
                + endOrdinal + "," + endMinutes + "," + amount).commit();
        WakeBells.changed(context);
    }

    /** The rule in force: a preset, the user's own, or none. */
    public static SummerTime summerTimeRule(Context context) {
        int preset = summerTimePreset(context);
        if (preset == SummerTime.PRESET_CUSTOM) {
            return customSummerTime(context);
        }
        return SummerTime.preset(preset);
    }

    /** What the phone's own zone is on right now, which is the sensible starting offset. */
    public static int phoneOffsetMinutes() {
        long now = System.currentTimeMillis();
        return java.util.TimeZone.getDefault().getOffset(now) / 60000;
    }

    /**
     * The offset the clock should read an instant at.
     *
     * Following the phone means asking the platform, which is right on a phone whose time zone
     * database is current. The manual path is arithmetic this project owns, and is the only answer
     * available on an Android 4.4 device in a country that has changed its rules since (RFC-0004).
     */
    public static int offsetMinutes(Context context, long epochMillis) {
        if (timeSource(context) == TIME_SOURCE_PHONE) {
            return java.util.TimeZone.getDefault().getOffset(epochMillis) / 60000;
        }
        return SummerTime.offsetAt(epochMillis, utcOffsetMinutes(context), summerTimeRule(context));
    }

    public static ClockOptions options(Context context) {
        return new ClockOptions(showSeconds(context), dateStyle(context),
                timePercent(context, KEY_TIME_PERCENT_WIDE) / 100f,
                timePercent(context, KEY_TIME_PERCENT_TALL) / 100f,
                calendarOn(context), quoteOn(context),
                calendarSystem(context), gregorianBadge(context), hijriOffset(context),
                calendarNameStyle(context, calendarSystem(context)),
                calendarWeekdayStyle(context, calendarSystem(context)),
                hour12(context), noonStyle(context), midnightStyle(context),
                customNames(context, calendarSystem(context)))
                .withMarkers(markers(context))
                .withTimeOnly(timeOnly(context))
                .withMarkerShown(markerShown(context))
                .withPadding(padding(context))
                .withDateOrder(dateOrder(context));
    }

    /**
     * The names the user wrote for one calendar's months and weekdays.
     *
     * Kept per calendar, because a name for the third month of the Persian year is not a name for
     * the third month of the Gregorian one, and somebody who renames both should not have the two
     * fight over one slot.
     */
    /**
     * The layouts the user has, with Automatic always first on each shelf (RFC-0005).
     *
     * A phone that has never been here gets the starters: the arrangements the app itself draws,
     * with and without the month grid, one of each for both ways up. They are ordinary presets from
     * the moment they arrive — movable, renamable, deletable — which is what makes them a starting
     * point rather than a fifth kind of Automatic.
     */
    public static com.reteclock.core.layout.LayoutBook layouts(Context context) {
        String stored = prefs(context).getString(KEY_LAYOUTS, null);
        if (stored != null) {
            com.reteclock.core.layout.LayoutBook book =
                    com.reteclock.core.layout.LayoutBook.parse(stored);
            // Names written before the rule existed are cleaned as they are read (LayoutName), so
            // this writes the cleaned book back once and moves each layout's picture folder to
            // match. Without the move a layout would keep its name and lose its pictures.
            String cleaned = book.text();
            if (!cleaned.equals(stored)) {
                followRenamedFolders(context, stored);
                prefs(context).edit().putString(KEY_LAYOUTS, cleaned).commit();
            }
            return book;
        }
        com.reteclock.core.layout.LayoutBook seeded = starters(context);
        setLayouts(context, seeded);
        return seeded;
    }

    /**
     * Puts the starter layouts back, without touching anything that is already there.
     *
     * A starter is only ever *added*. Restoring is not "throw mine away and begin again" — that
     * would be a button that destroys an evening's work while claiming to help — so a starter whose
     * name is already taken on that shelf is **refused**, and the ones that are missing arrive.
     *
     * @return how many were added; zero means every starter name was already in use
     */
    public static int restoreStarterLayouts(Context context) {
        com.reteclock.core.layout.LayoutBook book = layouts(context);
        com.reteclock.core.layout.LayoutBook wanted = starters(context);
        int added = 0;
        for (int i = 0; i < 2; i++) {
            boolean landscape = i == 1;
            for (int at = 0; at < wanted.size(landscape); at++) {
                com.reteclock.core.layout.LayoutPreset starter = wanted.get(landscape, at);
                if (starter.isAutomatic() || hasLayoutNamed(book, landscape, starter.name)) {
                    continue;
                }
                book = book.add(starter);
                added++;
            }
        }
        if (added > 0) {
            setLayouts(context, book);
        }
        return added;
    }

    /** Whether this shelf already holds a layout by this name, however it got there. */
    private static boolean hasLayoutNamed(com.reteclock.core.layout.LayoutBook book,
            boolean landscape, String name) {
        for (int i = 0; i < book.size(landscape); i++) {
            if (book.get(landscape, i).name.equals(name)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Moves each layout's picture folder to the name that layout now has.
     *
     * The old book and the new one hold the same layouts in the same order — cleaning changes names
     * and nothing else — so the two can be walked together.
     */
    private static void followRenamedFolders(Context context, String storedText) {
        try {
            // Read the names straight out of the stored text: parsing it into presets would clean
            // them, which is precisely the information wanted here — what they used to be called.
            for (String block : storedText.split("\n--\n")) {
                String was = null;
                boolean landscape = false;
                for (String raw : block.split("\n")) {
                    String line = raw.trim();
                    if (line.startsWith("name=")) {
                        was = line.substring("name=".length()).replace("\\n", " ")
                                .replace("\\\\", "\\");
                    } else if (line.startsWith("way=")) {
                        landscape = line.substring("way=".length()).trim().startsWith("l");
                    }
                }
                if (was == null) {
                    continue;
                }
                String now = com.reteclock.core.layout.LayoutName.isValid(was)
                        ? was : com.reteclock.core.layout.LayoutName.clean(was);
                if (!was.equals(now)) {
                    LayoutSkins.renamed(context, was, now, landscape);
                }
            }
        } catch (RuntimeException cannotFollow) {
            // A folder left under the old name is a folder nobody asks for, and the sweep on the
            // Layout screen takes it. Nothing here is worth failing a settings read over.
            return;
        }
    }

    /** The arrangements this app has always drawn, as presets to start from. */
    private static com.reteclock.core.layout.LayoutBook starters(Context context) {
        com.reteclock.core.layout.LayoutBook book =
                com.reteclock.core.layout.LayoutBook.empty();
        int shorter = FullScreen.shortEdge(context);
        int longer = FullScreen.longEdge(context);
        ClockOptions plain = options(context).withCalendar(false).withTimeOnly(false);
        ClockOptions withGrid = plain.withCalendar(true);

        for (int i = 0; i < 2; i++) {
            boolean landscape = i == 1;
            int w = landscape ? longer : shorter;
            int h = landscape ? shorter : longer;
            book = add(book, context.getString(R.string.layout_starter_clock), landscape,
                    com.reteclock.core.layout.Builtin.framed(w, h, plain));
            book = add(book, context.getString(R.string.layout_starter_calendar), landscape,
                    com.reteclock.core.layout.Builtin.framed(w, h, withGrid));
            book = add(book, context.getString(R.string.layout_starter_analog), landscape,
                    com.reteclock.core.layout.Builtin.clockFace(w, h, true));
            book = add(book, context.getString(R.string.layout_starter_flip), landscape,
                    com.reteclock.core.layout.Builtin.clockFace(w, h, false));
            book = add(book, context.getString(R.string.layout_starter_solo), landscape,
                    com.reteclock.core.layout.Builtin.soloDial());
            book = add(book, context.getString(R.string.layout_starter_almanac), landscape,
                    com.reteclock.core.layout.Builtin.flipAlmanac(w, h));
        }
        return book;
    }

    private static com.reteclock.core.layout.LayoutBook add(
            com.reteclock.core.layout.LayoutBook book, String name, boolean landscape,
            java.util.List<com.reteclock.core.layout.LayoutBox> boxes) {
        if (boxes == null || boxes.isEmpty()) {
            return book;
        }
        return book.add(com.reteclock.core.layout.LayoutPreset.of(name, landscape, boxes));
    }

    public static void setLayouts(Context context,
            com.reteclock.core.layout.LayoutBook book) {
        prefs(context).edit().putString(KEY_LAYOUTS, book.text()).commit();
    }

    /** The layouts played in turn, per way up (issue #53, RFC-0013). */
    public static com.reteclock.core.layout.LayoutSlides slides(Context context) {
        return com.reteclock.core.layout.LayoutSlides.parse(
                prefs(context).getString(KEY_LAYOUT_SLIDES, ""));
    }

    /**
     * Stores the list, counted from now: a change starts the show again at its first row, which is
     * what somebody who has just arranged it expects to see (RFC-0013 D2).
     */
    public static void setSlides(Context context, com.reteclock.core.layout.LayoutSlides slides) {
        prefs(context).edit().putString(KEY_LAYOUT_SLIDES,
                slides.anchoredAt(System.currentTimeMillis()).text()).commit();
    }

    /** The layouts a sideways swipe goes through, per way up (issue #70, R144). */
    public static com.reteclock.core.layout.LayoutSwipe swipe(Context context) {
        return com.reteclock.core.layout.LayoutSwipe.parse(
                prefs(context).getString(KEY_LAYOUT_SWIPE, ""));
    }

    public static void setSwipe(Context context, com.reteclock.core.layout.LayoutSwipe swipe) {
        prefs(context).edit().putString(KEY_LAYOUT_SWIPE, swipe.text()).commit();
    }

    /**
     * The timed list as it plays: off for a way up that turns by swiping, since a way up takes one
     * of the three turns (R144). What the clock, its pictures and the strip ask; the Layout slides
     * page edits {@link #slides} itself.
     */
    public static com.reteclock.core.layout.LayoutSlides playingSlides(Context context) {
        return com.reteclock.core.layout.LayoutSwipe.playing(slides(context), swipe(context));
    }

    /**
     * A swipe on the clock: the next layout of the swipe list ({@code step} 1) or the one before
     * (-1) becomes the layout chosen for this way up, kept as if chosen on the Layout page (owner,
     * 2026-10-16). False when swiping is off or nothing listed is on the shelf.
     */
    public static boolean swipeLayout(Context context, boolean landscape, int step) {
        com.reteclock.core.layout.LayoutBook book = layouts(context);
        String to = swipe(context).step(landscape, book.chosen(landscape).name, step,
                shelfNames(book, landscape));
        if (to == null) {
            return false;
        }
        for (int i = 0; i < book.size(landscape); i++) {
            if (book.get(landscape, i).name.equals(to)) {
                if (i == book.chosenIndex(landscape)) {
                    return false;
                }
                setLayouts(context, book.choose(landscape, i));
                return true;
            }
        }
        return false;
    }

    /** The names on one shelf, for asking which rows are playable. */
    public static java.util.Set<String> shelfNames(
            com.reteclock.core.layout.LayoutBook book, boolean landscape) {
        java.util.Set<String> names = new java.util.HashSet<String>();
        for (int i = 0; i < book.size(landscape); i++) {
            names.add(book.get(landscape, i).name);
        }
        return names;
    }

    /** The slide in force now for this way up, or null when slides are off or nothing plays. */
    public static com.reteclock.core.layout.LayoutSlides.Slide slideInForce(Context context,
            boolean landscape, long nowMillis) {
        com.reteclock.core.layout.LayoutSlides slides = playingSlides(context);
        if (!slides.isOn(landscape)) {
            return null;
        }
        return slides.current(landscape, nowMillis, shelfNames(layouts(context), landscape));
    }

    /**
     * The layout drawn for this way up: the slide in force, or the layout chosen on the *Layout*
     * page when there is none. The one place the clock, its pictures and the timer's strip all ask,
     * so a slide cannot change one of them without the others (RFC-0013).
     */
    public static com.reteclock.core.layout.LayoutPreset layoutInForce(Context context,
            boolean landscape) {
        com.reteclock.core.layout.LayoutBook book = layouts(context);
        com.reteclock.core.layout.LayoutSlides slides = playingSlides(context);
        if (slides.isOn(landscape)) {
            com.reteclock.core.layout.LayoutSlides.Slide slide = slides.current(landscape,
                    System.currentTimeMillis(), shelfNames(book, landscape));
            if (slide != null) {
                for (int i = 0; i < book.size(landscape); i++) {
                    if (book.get(landscape, i).name.equals(slide.layout)) {
                        return book.get(landscape, i);
                    }
                }
            }
        }
        return book.chosen(landscape);
    }

    /** How the date line under a wide clock is arranged (issue #42). */
    public static com.reteclock.core.DateOrder dateOrder(Context context) {
        return com.reteclock.core.DateOrder.parse(
                prefs(context).getString(KEY_DATE_ORDER, null));
    }

    public static void setDateOrder(Context context, com.reteclock.core.DateOrder order) {
        prefs(context).edit().putString(KEY_DATE_ORDER, order.text()).commit();
    }

    public static CustomMarkers markers(Context context) {
        return CustomMarkers.parse(prefs(context).getString(KEY_MARKERS, ""));
    }

    public static void setMarkers(Context context, CustomMarkers markers) {
        prefs(context).edit().putString(KEY_MARKERS, markers.text()).commit();
    }

    public static CustomNames customNames(Context context, int system) {
        return CustomNames.parse(
                prefs(context).getString(KEY_NAMES_MONTHS + system, ""),
                prefs(context).getString(KEY_NAMES_WEEKDAYS + system, ""));
    }

    public static void setCustomNames(Context context, int system, CustomNames names) {
        prefs(context).edit()
                .putString(KEY_NAMES_MONTHS + system, names.monthsText())
                .putString(KEY_NAMES_WEEKDAYS + system, names.weekdaysText())
                .commit();
    }
}
