package com.reteclock;

import android.content.Context;
import android.content.Intent;

/**
 * Every settings page, once, in the order they are listed (RFC-0019 phase 3).
 *
 * <p>The settings home and the main menu are both built from this table, so they cannot disagree:
 * a page added here is on both, in the same group and under the same name, and a page that is not
 * here is on neither. Before, the menu was the only map, in the order the pages were added, and a
 * second list on a settings page would have been a second menu to keep in step with the first.
 */
final class SettingsPages {

    /** One page: its group on the home, its name, the line that says what is on it, its door. */
    static final class Page {
        final int group;
        final int name;
        final int line;
        final Class<?> screen;
        /** A page of {@link SettingsActivity}, or -1 for a screen of its own. */
        final int page;

        Page(int group, int name, int line, Class<?> screen, int page) {
            this.group = group;
            this.name = name;
            this.line = line;
            this.screen = screen;
            this.page = page;
        }

        Intent intent(Context context) {
            Intent intent = new Intent(context, screen);
            if (page >= 0) {
                intent.putExtra(SettingsActivity.EXTRA_PAGE, page);
            }
            return intent;
        }
    }

    private static final Page[] PAGES = {
        // What the clock shows, and how.
        new Page(R.string.home_group_clock, R.string.menu_settings, R.string.home_line_clock,
                SettingsActivity.class, SettingsActivity.PAGE_MAIN),
        new Page(R.string.home_group_clock, R.string.menu_layout, R.string.home_line_layout,
                LayoutSettingsActivity.class, -1),
        new Page(R.string.home_group_clock, R.string.menu_slides, R.string.home_line_slides,
                LayoutSlidesActivity.class, -1),
        new Page(R.string.home_group_clock, R.string.menu_timedate_settings,
                R.string.home_line_timedate, TimeDateSettingsActivity.class, -1),
        new Page(R.string.home_group_clock, R.string.menu_fonts, R.string.home_line_fonts,
                SettingsActivity.class, SettingsActivity.PAGE_FONTS),
        new Page(R.string.home_group_clock, R.string.menu_pictures, R.string.home_line_pictures,
                SettingsActivity.class, SettingsActivity.PAGE_PICTURES),
        // What it says and rings.
        new Page(R.string.home_group_sounds, R.string.menu_sounds, R.string.home_line_sounds,
                SoundSettingsActivity.class, -1),
        new Page(R.string.home_group_sounds, R.string.menu_speech, R.string.home_line_speech,
                SpeechSettingsActivity.class, -1),
        new Page(R.string.home_group_sounds, R.string.menu_alarms, R.string.home_line_alarms,
                AlarmSettingsActivity.class, -1),
        new Page(R.string.home_group_sounds, R.string.menu_sun, R.string.home_line_sun,
                SunSettingsActivity.class, -1),
        new Page(R.string.home_group_sounds, R.string.menu_religious, R.string.home_line_religious,
                ReligiousSettingsActivity.class, -1),
        // The timer.
        new Page(R.string.home_group_timer, R.string.menu_timer_settings, R.string.home_line_timer,
                TimerSettingsActivity.class, -1),
        // When it comes up, and when it goes dark.
        new Page(R.string.home_group_starting, R.string.menu_starting, R.string.home_line_starting,
                SettingsActivity.class, SettingsActivity.PAGE_STARTING),
        // Taking the settings elsewhere, or reaching them from elsewhere.
        new Page(R.string.home_group_moving, R.string.menu_carry, R.string.home_line_carry,
                SettingsActivity.class, SettingsActivity.PAGE_CARRY),
        new Page(R.string.home_group_moving, R.string.web_title, R.string.home_line_web,
                WebSettingsActivity.class, -1),
    };

    private SettingsPages() {
    }

    static Page[] all() {
        return PAGES.clone();
    }

    /** The settings home: where every page is listed, grouped, with a line each. */
    static Intent home(Context context) {
        return new Intent(context, SettingsActivity.class);
    }
}
