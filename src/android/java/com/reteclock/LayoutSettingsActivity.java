package com.reteclock;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import com.reteclock.core.ClockLayout;
import com.reteclock.core.ClockOptions;
import com.reteclock.core.DateOrder;
import com.reteclock.core.layout.LayoutBook;
import com.reteclock.core.layout.LayoutPreset;

/**
 * Where everything goes: which layout is in force, and the settings of the automatic one.
 *
 * RFC-0005, D7. The app's layout options were spread through the general settings — a switch for
 * the time alone, two sliders that move a boundary, a list that orders a line — and they are a
 * layout editor with a bad interface. Left beside a real one they would be a second place answering
 * the same question, and this app has been bitten by exactly that (issue #44: a switch that governed
 * one screen and not the rest).
 *
 * So there is one screen. At the top, which layout: **Automatic**, or one the user drew. Under it,
 * the settings of whichever is chosen. Nothing about what the automatic layout draws has changed —
 * it has stopped being "the layout" and become "the layout that decides for you".
 */
public final class LayoutSettingsActivity extends WebActivity {
    private final SettingsUi ui = SettingsUi.flat(this);

    private static final int BACKDROP = 0xFF101010;
    private static final int ROW = 0xFF242424;
    private static final int TEXT_WHITE = 0xFFF2F2F2;
    private static final int TEXT_DIM = 0xFF9A9A9A;
    private static final int ACCENT = 0xFF4DB6AC;
    private static final int DISABLED = 0xFF4A4A4A;

    private LinearLayout presetList;
    private LinearLayout automaticCard;
    private LinearLayout dateOrderList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BACKDROP);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14), dp(14), dp(14), dp(20));
        scroll.addView(root);

        root.addView(heading(getString(R.string.layout_title)));

        LinearLayout which = card();
        which.addView(subheading(getString(R.string.layout_which)));
        presetList = new LinearLayout(this);
        presetList.setOrientation(LinearLayout.VERTICAL);
        which.addView(presetList);
        which.addView(note(getString(R.string.layout_which_note)));
        which.addView(note(getString(R.string.layout_edit_note)));
        root.addView(which);

        automaticCard = card();
        root.addView(automaticCard);

        rebuildPresets();
        rebuildAutomatic();
        setContentView(scroll);
    }

    /** Whether the lists show what was stored when this screen was last in front. */
    private boolean drawnFresh = true;

    /**
     * The editor and the slides page write the same book. Every button here holds the book it was
     * drawn from, so the lists are drawn again on the way back or the next press would undo the
     * edit just made (RFC-0020, finding 2).
     */
    @Override
    protected void onResume() {
        super.onResume();
        if (!drawnFresh) {
            refresh();
        }
        drawnFresh = false;
    }

    /** The browser saved something while this screen shows; the same applies. */
    @Override
    void webSettingsChanged() {
        super.webSettingsChanged();
        refresh();
    }

    // ---- which layout ----------------------------------------------------------------------

    /**
     * Two lists, one for each way up, each entry with a picture of what it draws.
     *
     * The owner asked for the split, and it is how a person thinks about layouts: one drawn for an
     * upright phone says nothing about a sideways one. The pictures are there because a name does
     * not describe an arrangement — "Bedside" and "Bedside 2" are the same word twice.
     */
    private void rebuildPresets() {
        presetList.removeAllViews();
        final LayoutBook book = Settings.layouts(this);
        addShelf(false, book);
        addShelf(true, book);
    }

    private void addShelf(final boolean landscape, final LayoutBook book) {
        presetList.addView(subheading(getString(landscape
                ? R.string.layout_sideways_list : R.string.layout_upright_list)));
        // While slides play for this way up, the choice below is what comes back when they stop.
        if (Settings.playingSlides(this).isOn(landscape)) {
            TextView playing = note(getString(R.string.layout_slides_playing));
            playing.setTextColor(ACCENT);
            presetList.addView(playing);
        }

        for (int i = 0; i < book.size(landscape); i++) {
            final int index = i;
            final LayoutPreset preset = book.get(landscape, i);
            final boolean automatic = i == 0;

            LinearLayout entry = new LinearLayout(this);
            entry.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable face = new GradientDrawable();
            face.setColor(ROW);
            face.setCornerRadius(dp(6));
            entry.setBackgroundDrawable(face);
            entry.setPadding(dp(8), dp(6), dp(8), dp(8));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = dp(6);
            entry.setLayoutParams(params);

            // The name shares its line with two arrows and no more. Sharing it with four buttons
            // broke "Automatic" across two lines on a 320-wide screen, which is the width this app
            // is built for.
            LinearLayout title = new LinearLayout(this);
            title.setOrientation(LinearLayout.HORIZONTAL);
            title.setGravity(Gravity.CENTER_VERTICAL);
            RadioButton chosen = new RadioButton(this);
            chosen.setText(preset.name);
            chosen.setTextColor(TEXT_WHITE);
            chosen.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
            chosen.setChecked(i == book.chosenIndex(landscape));
            chosen.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            chosen.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Settings.setLayouts(LayoutSettingsActivity.this,
                            book.choose(landscape, index));
                    refresh();
                }
            });
            title.addView(chosen);
            title.addView(orderButton(R.string.date_order_up, R.string.date_order_up_desc,
                    index > 1, landscape, index, index - 1));
            title.addView(orderButton(R.string.date_order_down, R.string.date_order_down_desc,
                    index > 0 && index + 1 < book.size(landscape), landscape, index, index + 1));
            entry.addView(title);

            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);

            // Automatic is the way back when a drawn layout goes wrong, so it cannot be edited,
            // renamed, copied or deleted. Its buttons keep their room and lose their use, because a
            // row whose controls come and go is a row that jumps about under the finger.
            top.addView(button(getString(R.string.layout_edit), !automatic, new Runnable() {
                @Override
                public void run() {
                    android.content.Intent intent = new android.content.Intent(
                            LayoutSettingsActivity.this, LayoutEditorActivity.class);
                    intent.putExtra(LayoutEditorActivity.EXTRA_INDEX, index);
                    intent.putExtra(LayoutEditorActivity.EXTRA_LANDSCAPE, landscape);
                    startActivity(intent);
                }
            }));
            top.addView(button(getString(R.string.layout_copy), !automatic, new Runnable() {
                @Override
                public void run() {
                    LayoutBook grown = book.duplicate(landscape, index);
                    // A copy of a layout is a copy of what it carries: the two are separate skins
                    // from the moment they exist, so editing one cannot touch the other.
                    LayoutSkins.copied(LayoutSettingsActivity.this, book.get(landscape, index),
                            grown.get(landscape, grown.size(landscape) - 1));
                    Settings.setLayouts(LayoutSettingsActivity.this, grown);
                    refresh();
                }
            }));
            top.addView(button(getString(R.string.layout_delete), !automatic, new Runnable() {
                @Override
                public void run() {
                    confirmDelete(book, landscape, index);
                }
            }));
            entry.addView(top);

            LinearLayout more = new LinearLayout(this);
            more.setOrientation(LinearLayout.HORIZONTAL);
            more.addView(button(getString(R.string.layout_rename), !automatic, new Runnable() {
                @Override
                public void run() {
                    askName(book, landscape, index);
                }
            }));
            more.addView(button(getString(R.string.layout_pictures), !automatic, new Runnable() {
                @Override
                public void run() {
                    choosePictures(book, landscape, index);
                }
            }));
            more.addView(button(getString(R.string.layout_copy_other_way), !automatic,
                    new Runnable() {
                        @Override
                        public void run() {
                            LayoutBook grown = book.copyToOtherWay(landscape, index);
                            LayoutSkins.copied(LayoutSettingsActivity.this,
                                    book.get(landscape, index),
                                    grown.get(!landscape, grown.size(!landscape) - 1));
                            Settings.setLayouts(LayoutSettingsActivity.this, grown);
                            refresh();
                        }
                    }));
            entry.addView(more);

            LayoutPreview preview = new LayoutPreview(this, landscape,
                    preset.boxes(), Settings.options(this));
            LinearLayout.LayoutParams shot = new LinearLayout.LayoutParams(
                    landscape ? dp(230) : dp(96), LinearLayout.LayoutParams.WRAP_CONTENT);
            shot.topMargin = dp(6);
            preview.setLayoutParams(shot);
            entry.addView(preview);

            presetList.addView(entry);
        }

        // A way to start one from nothing (issue #49). Without it a layout could only be made by
        // copying another, so somebody who deleted them all was left with Automatic — which cannot
        // be edited — and no road back.
        presetList.addView(button(getString(R.string.layout_new), true, new Runnable() {
            @Override
            public void run() {
                newLayout(book, landscape);
            }
        }));

        // And a way back to the ones the app ships with, always — even from an empty shelf. It only
        // ever adds: a starter whose name is already here is refused rather than written over.
        presetList.addView(button(getString(R.string.layout_restore), true, new Runnable() {
            @Override
            public void run() {
                int added = Settings.restoreStarterLayouts(LayoutSettingsActivity.this);
                toast(added > 0
                        ? getString(R.string.layout_restore_done, added)
                        : getString(R.string.layout_restore_already));
                refresh();
            }
        }));
    }

    /** An arrow that moves a layout along its shelf; Automatic's, and the ends', are dimmed. */
    private View orderButton(int label, int said, boolean enabled, final boolean landscape,
            final int from, final int to) {
        View arrow = button(getString(label), enabled, new Runnable() {
            @Override
            public void run() {
                Settings.setLayouts(LayoutSettingsActivity.this,
                        Settings.layouts(LayoutSettingsActivity.this).move(landscape, from, to));
                // Posted: the rebuild takes away the button being pressed (issue #43).
                presetList.post(new Runnable() {
                    @Override
                    public void run() {
                        rebuildPresets();
                    }
                });
            }
        });
        arrow.setContentDescription(getString(said));
        return arrow;
    }

    private void toast(String message) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show();
    }

    /**
     * A new layout, starting from what the app would have arranged itself.
     *
     * Not an empty one: a preset with no boxes *is* Automatic, so an empty new layout would be a
     * layout that draws the app's arrangement and pretends to be the user's. Starting from the
     * built-in boxes gives something that already looks like the clock and can be moved about —
     * which is what somebody pressing "New layout" wants, and it is also the only starting point
     * that cannot be blank on a screen where blank means broken.
     */
    private void newLayout(LayoutBook book, boolean landscape) {
        int[] screen = FullScreen.size(this);
        int width = screen[0];
        int height = screen[1];
        int wide = landscape ? Math.max(width, height) : Math.min(width, height);
        int tall = landscape ? Math.min(width, height) : Math.max(width, height);
        java.util.List<com.reteclock.core.layout.LayoutBox> boxes =
                com.reteclock.core.layout.Builtin.of(wide, tall, Settings.options(this));
        LayoutBook grown = book.add(LayoutPreset.of(getString(R.string.layout_new_name),
                landscape, boxes));
        Settings.setLayouts(this, grown.choose(landscape, grown.size(landscape) - 1));
        refresh();
    }

    /**
     * Which pictures this layout carries: a list of the pool, ticked twice over.
     *
     * Two columns, because a picture serves in one of two ways — behind the clock, or inside its
     * writing — and the same picture may reasonably do either. Ticking copies it into the layout's
     * own folder; unticking throws that copy away and leaves the pool alone (RFC-0010, D1).
     */
    private void choosePictures(final LayoutBook book, final boolean landscape, final int index) {
        final LayoutPreset preset = book.get(landscape, index);
        final java.util.List<com.reteclock.core.FontLibrary.Entry> pool =
                Settings.orderedImages(this);
        if (pool.isEmpty()) {
            toast(getString(R.string.layout_pictures_none));
            return;
        }
        final java.util.List<String> backgrounds = new java.util.ArrayList<String>(
                preset.pictures(LayoutPreset.PICTURE_BACKGROUND));
        final java.util.List<String> text = new java.util.ArrayList<String>(
                preset.pictures(LayoutPreset.PICTURE_TEXT));

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(12), dp(8), dp(12), dp(8));
        TextView heading = subheading(getString(R.string.layout_pictures_columns));
        list.addView(heading);

        for (int i = 0; i < pool.size(); i++) {
            final String name = pool.get(i).name;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);

            row.addView(pictureTick(backgrounds, name));
            row.addView(pictureTick(text, name));

            TextView label = new TextView(this);
            label.setText(name);
            label.setTextColor(TEXT_WHITE);
            label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            label.setSingleLine(true);
            label.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
            label.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(label);
            list.addView(row);
        }

        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);

        new AlertDialog.Builder(this)
                .setTitle(preset.name)
                .setView(scroll)
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        carry(book, landscape, index, backgrounds, text);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /** One tick that adds this picture's name to a list, or takes it out again. */
    private CheckBox pictureTick(final java.util.List<String> into, final String name) {
        CheckBox tick = new CheckBox(this);
        tick.setChecked(into.contains(name));
        tick.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton button, boolean checked) {
                if (checked) {
                    if (!into.contains(name)) {
                        into.add(name);
                    }
                } else {
                    into.remove(name);
                }
            }
        });
        return tick;
    }

    /**
     * Makes it so: copies in what was ticked, throws away what was not, and writes the layout.
     *
     * The copying is the slow part and it happens here rather than as each box is ticked, so a
     * picker that is opened and cancelled costs nothing at all.
     */
    private void carry(LayoutBook book, boolean landscape, int index,
            java.util.List<String> backgrounds, java.util.List<String> text) {
        LayoutPreset preset = book.get(landscape, index);
        java.util.List<String> keptBackgrounds = new java.util.ArrayList<String>();
        java.util.List<String> keptText = new java.util.ArrayList<String>();
        for (int i = 0; i < backgrounds.size(); i++) {
            String stored = LayoutSkins.take(this, preset, backgrounds.get(i));
            if (stored != null) {
                keptBackgrounds.add(stored);
            }
        }
        for (int i = 0; i < text.size(); i++) {
            String stored = LayoutSkins.take(this, preset, text.get(i));
            if (stored != null) {
                keptText.add(stored);
            }
        }
        // Anything the folder holds that nothing points at any more is gone, not orphaned.
        java.util.List<String> wanted = new java.util.ArrayList<String>(keptBackgrounds);
        wanted.addAll(keptText);
        java.util.List<String> onDisc = LayoutSkins.inFolder(this, preset);
        for (int i = 0; i < onDisc.size(); i++) {
            if (!wanted.contains(onDisc.get(i))) {
                LayoutSkins.drop(this, preset, onDisc.get(i));
            }
        }
        Settings.setLayouts(this, book.replace(landscape, index,
                preset.withPictures(keptBackgrounds, keptText)));
        refresh();
    }

    private void askName(final LayoutBook book, final boolean landscape, final int index) {
        final EditText field = new EditText(this);
        field.setText(book.get(landscape, index).name);
        field.setHint(R.string.layout_name_rule);
        field.setSingleLine(true);
        new AlertDialog.Builder(this)
                .setTitle(R.string.layout_rename)
                .setView(field)
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String wanted = field.getText().toString().trim();
                        // The name is a folder and a zip entry, so it is refused here rather than
                        // quietly repaired: somebody typing a name should be told the rule, not
                        // handed a different name than the one they typed (LayoutName, T094).
                        String wrong = com.reteclock.core.layout.LayoutName.complaint(wanted);
                        if (wrong != null) {
                            toast(wrong);
                            return;
                        }
                        LayoutBook renamed = book.rename(landscape, index, wanted);
                        // The folder follows the name, or the layout loses what it was carrying.
                        LayoutSkins.renamed(LayoutSettingsActivity.this,
                                book.get(landscape, index).name,
                                renamed.get(landscape, index).name, landscape);
                        Settings.setLayouts(LayoutSettingsActivity.this, renamed);
                        // A slide naming the layout follows the new name (RFC-0013 D5).
                        Settings.setSlides(LayoutSettingsActivity.this,
                                Settings.slides(LayoutSettingsActivity.this).renamed(landscape,
                                        book.get(landscape, index).name,
                                        renamed.get(landscape, index).name));
                        // And so does the swipe list's row (R144).
                        Settings.setSwipe(LayoutSettingsActivity.this,
                                Settings.swipe(LayoutSettingsActivity.this).renamed(landscape,
                                        book.get(landscape, index).name,
                                        renamed.get(landscape, index).name));
                        refresh();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /** Deleting a drawn layout throws away work, so it is asked about rather than done. */
    private void confirmDelete(final LayoutBook book, final boolean landscape, final int index) {
        new AlertDialog.Builder(this)
                .setMessage(getString(R.string.layout_delete_ask, book.get(landscape, index).name))
                .setPositiveButton(R.string.layout_delete, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String gone = book.get(landscape, index).name;
                        LayoutSkins.forget(LayoutSettingsActivity.this,
                                book.get(landscape, index));
                        Settings.setLayouts(LayoutSettingsActivity.this,
                                book.remove(landscape, index));
                        // Its rows go with it, as a rename takes them along: a list naming a
                        // layout that is gone is refused by the web form and by an import
                        // (RFC-0019, finding 2).
                        Settings.setSlides(LayoutSettingsActivity.this,
                                Settings.slides(LayoutSettingsActivity.this)
                                        .without(landscape, gone));
                        Settings.setSwipe(LayoutSettingsActivity.this,
                                Settings.swipe(LayoutSettingsActivity.this)
                                        .without(landscape, gone));
                        refresh();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void refresh() {
        rebuildPresets();
        rebuildAutomatic();
    }

    // ---- the automatic layout's own settings ----------------------------------------------

    /**
     * The settings that steer the automatic arrangement, shown only while it is the one in force.
     *
     * They keep their stored keys and their behaviour exactly; only where they are asked has moved.
     */
    private void rebuildAutomatic() {
        automaticCard.removeAllViews();
        LayoutBook book = Settings.layouts(this);
        if (!book.chosen(false).isAutomatic() && !book.chosen(true).isAutomatic()) {
            automaticCard.addView(subheading(getString(R.string.layout_drawn)));
            automaticCard.addView(note(getString(R.string.layout_drawn_note)));
            addSayingSources();
            return;
        }
        automaticCard.addView(subheading(getString(R.string.layout_automatic)));

        final CheckBox timeOnly = ui.check(R.string.settings_time_only, Settings.timeOnly(this), new SettingsUi.Flip() {
            @Override
            public void set(boolean checked) {
                Settings.setTimeOnly(LayoutSettingsActivity.this, checked);
            }
        });
        automaticCard.addView(timeOnly);
        automaticCard.addView(note(getString(R.string.settings_time_only_note)));

        automaticCard.addView(subheading(getString(R.string.settings_ratio)));
        automaticCard.addView(ratioRow(R.string.settings_ratio_wide,
                Settings.KEY_TIME_PERCENT_WIDE));
        automaticCard.addView(ratioRow(R.string.settings_ratio_tall,
                Settings.KEY_TIME_PERCENT_TALL));
        automaticCard.addView(note(getString(R.string.settings_ratio_note)));

        automaticCard.addView(subheading(getString(R.string.settings_date_order)));
        dateOrderList = new LinearLayout(this);
        dateOrderList.setOrientation(LinearLayout.VERTICAL);
        automaticCard.addView(dateOrderList);
        rebuildDateOrder();
        automaticCard.addView(note(getString(R.string.settings_date_order_note)));

        // The saying along the bottom is the automatic arrangement's to place: a drawn layout shows
        // one wherever it has a saying box, whatever this says. It lived on General settings until
        // 2026-09-15, where it looked as though it switched the saying off everywhere.
        final CheckBox saying = ui.check(R.string.settings_quote, Settings.quoteOn(this), new SettingsUi.Flip() {
            @Override
            public void set(boolean checked) {
                Settings.setQuoteOn(LayoutSettingsActivity.this, checked);
            }
        });
        automaticCard.addView(saying);
        automaticCard.addView(note(getString(R.string.settings_quote_note)));
        addSayingSources();
    }

    /**
     * Where the sayings come from. They are somebody else's work, even if nobody's copyright, so
     * they are cited in full on the page where a saying is placed — for the automatic arrangement
     * and for a drawn layout's saying box alike.
     */
    private void addSayingSources() {
        automaticCard.addView(subheading(getString(R.string.settings_quote_sources)));
        automaticCard.addView(note(getString(R.string.settings_quote_source1)));
        automaticCard.addView(note(getString(R.string.settings_quote_source2)));
        automaticCard.addView(note(getString(R.string.settings_quote_source3)));
        automaticCard.addView(note(getString(R.string.settings_quote_rights)));
    }

    /** A labelled slider for one orientation's share, 20 to 90 per cent. */
    private View ratioRow(final int label, final String key) {
        LinearLayout block = new LinearLayout(this);
        block.setOrientation(LinearLayout.VERTICAL);
        block.setPadding(0, dp(4), 0, 0);

        final int floor = Math.round(ClockOptions.MIN_TIME_FRACTION * 100f);
        final int ceiling = Math.round(ClockOptions.MAX_TIME_FRACTION * 100f);
        final TextView caption = note(getString(label, Settings.timePercent(this, key)));
        block.addView(caption);

        final android.widget.SeekBar bar = new android.widget.SeekBar(this);
        bar.setMax(ceiling - floor);
        bar.setProgress(Settings.timePercent(this, key) - floor);
        bar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(android.widget.SeekBar seekBar, int progress,
                    boolean fromUser) {
                int percent = floor + progress;
                caption.setText(getString(label, percent));
                if (fromUser) {
                    Settings.setTimePercent(LayoutSettingsActivity.this, key, percent);
                }
            }

            @Override
            public void onStartTrackingTouch(android.widget.SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(android.widget.SeekBar seekBar) {
            }
        });
        block.addView(bar);
        return block;
    }

    /** The order of the landscape date line: one row per item, moved with two arrows (issue #43). */
    private void rebuildDateOrder() {
        dateOrderList.removeAllViews();
        final java.util.List<String> fields = Settings.dateOrder(this).fields();
        for (int i = 0; i < fields.size(); i++) {
            final int index = i;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            GradientDrawable face = new GradientDrawable();
            face.setColor(ROW);
            face.setCornerRadius(dp(6));
            row.setBackgroundDrawable(face);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = dp(4);
            row.setLayoutParams(params);

            TextView label = new TextView(this);
            label.setText(dateFieldLabel(fields.get(i)));
            label.setTextColor(TEXT_WHITE);
            label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
            label.setPadding(dp(12), dp(12), dp(8), dp(12));
            label.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(label);

            row.addView(moveButton(R.string.date_order_up, index > 0, index, index - 1));
            row.addView(moveButton(R.string.date_order_down, index + 1 < fields.size(),
                    index, index + 1));
            dateOrderList.addView(row);
        }
    }

    private View moveButton(int label, boolean enabled, final int from, final int to) {
        return button(getString(label), enabled, new Runnable() {
            @Override
            public void run() {
                Settings.setDateOrder(LayoutSettingsActivity.this,
                        Settings.dateOrder(LayoutSettingsActivity.this).move(from, to));
                // Posted, so the rebuild happens after the click has finished being delivered to
                // the very button it takes off the screen — issue #43, and its lesson.
                dateOrderList.post(new Runnable() {
                    @Override
                    public void run() {
                        rebuildDateOrder();
                    }
                });
            }
        });
    }

    private String dateFieldLabel(String role) {
        if (ClockLayout.ROLE_WEEKDAY.equals(role)) {
            return getString(R.string.date_field_weekday);
        }
        if (ClockLayout.ROLE_MONTH_DAY.equals(role)) {
            return getString(R.string.date_field_month_day);
        }
        if (ClockLayout.ROLE_YEAR.equals(role)) {
            return getString(R.string.date_field_year);
        }
        return getString(R.string.date_field_second);
    }

    // ---- the furniture -------------------------------------------------------------------

    /** A small pressable label. Disabled ones stay, dimmed, so no row changes width. */
    private View button(String label, boolean enabled, final Runnable onPress) {
        TextView view = new TextView(this);
        view.setText(label);
        view.setTextColor(enabled ? ACCENT : DISABLED);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(12), dp(12), dp(12), dp(12));
        if (!enabled) {
            return view;
        }
        GradientDrawable resting = new GradientDrawable();
        resting.setColor(Color.TRANSPARENT);
        resting.setCornerRadius(dp(6));
        GradientDrawable pressed = new GradientDrawable();
        pressed.setColor(0x334DB6AC);
        pressed.setCornerRadius(dp(6));
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[] {android.R.attr.state_pressed}, pressed);
        states.addState(new int[] {}, resting);
        view.setBackgroundDrawable(states);
        Focusable.make(view);
        view.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onPress.run();
            }
        });
        return view;
    }

    private LinearLayout card() {
        return ui.flatCard();
    }

    private TextView heading(String text) {
        return ui.text(text, ACCENT, 18f, 0, 10);
    }

    private TextView subheading(String text) {
        return ui.text(text, TEXT_DIM, 13f, 0, 2);
    }

    private TextView note(String text) {
        return ui.text(text, TEXT_DIM, 12f, 4, 0);
    }

    private int dp(int value) {
        return ui.dp(value);
    }
}
