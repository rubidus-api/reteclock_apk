package com.reteclock;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The furniture of the settings screens, held once (RFC-0019 Part B, phase 2).
 *
 * <p>Every settings screen used to carry its own copy of {@code card}, {@code title},
 * {@code footer}, {@code divider} and {@code dp}, and the copies had drifted apart. They come in
 * two looks, and both are kept exactly as they were drawn:
 *
 * <ul>
 *   <li>{@link #cards} — a rounded, outlined card that carries its own upper-case heading, sizes
 *       truncated from dp (General, Timer, Speech, Religious days, Sunrise/sunset, Alarms,
 *       Sounds);
 *   <li>{@link #flat} — a flat card with no heading of its own, sizes rounded from dp (Layouts,
 *       Layout slides, Time and date, the field list).
 * </ul>
 *
 * <p>Where one screen's copy differed from the others (General's larger title and wider card,
 * Speech's taller subheading), the difference is a parameter here and stays on that screen as a
 * one-line choice, not as a copy of the body.
 */
final class SettingsUi {
    static final int TEXT_WHITE = 0xFFF2F2F2;
    static final int TEXT_DIM = 0xFF9E9E9E;
    static final int ACCENT = 0xFF4DB6AC;
    static final int CARD = 0xFF161616;
    static final int CARD_STROKE = 0xFF262626;
    static final int DIVIDER = 0xFF272727;
    /** The flat look's card and its dimmer text. */
    static final int FLAT_CARD = 0xFF1C1C1C;
    static final int FLAT_DIM = 0xFF9A9A9A;

    /** A checkbox's write: the setter, and anything the screen redraws after it. */
    interface Flip {
        void set(boolean on);
    }

    private final Context context;
    private final boolean rounded;

    private SettingsUi(Context context, boolean rounded) {
        this.context = context;
        this.rounded = rounded;
    }

    /** The outlined-card look: sizes truncated from dp, as {@code TypedValue} gives them. */
    static SettingsUi cards(Context context) {
        return new SettingsUi(context, false);
    }

    /** The flat look: sizes rounded from dp. */
    static SettingsUi flat(Context context) {
        return new SettingsUi(context, true);
    }

    int dp(int value) {
        return rounded ? roundDp(context, value) : dp(context, value);
    }

    /** dp to pixels, truncated, as {@code TypedValue} gives it (the outlined-card look). */
    static int dp(Context context, int value) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                context.getResources().getDisplayMetrics());
    }

    /** dp to pixels, rounded (the flat look). */
    static int roundDp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    /** Plain text: colour, size in sp and the padding above and below it. */
    TextView text(CharSequence text, int color, float sp, int top, int bottom) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextColor(color);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        view.setPadding(0, dp(top), 0, dp(bottom));
        return view;
    }

    /** The screen's name at the top of its page. */
    TextView title(String text, float sp) {
        TextView view = text(text, TEXT_WHITE, sp, 0, 12);
        view.setPadding(dp(4), 0, 0, dp(12));
        return view;
    }

    /** An outlined card under an upper-case heading, with the standard padding. */
    LinearLayout card(String name) {
        return card(name, 12, 10, 12);
    }

    /** An outlined card: side padding, top and bottom padding, and the gap under it, in dp. */
    LinearLayout card(String name, int side, int vertical, int gap) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable face = new GradientDrawable();
        face.setColor(CARD);
        face.setCornerRadius(dp(10));
        face.setStroke(1, CARD_STROKE);
        card.setBackgroundDrawable(face);
        card.setPadding(dp(side), dp(vertical), dp(side), dp(vertical));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(gap);
        card.setLayoutParams(params);
        TextView heading = text(name.toUpperCase(java.util.Locale.US), ACCENT, 12f, 0, 6);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(heading);
        return card;
    }

    /** A flat card with no heading of its own. */
    LinearLayout flatCard() {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundColor(FLAT_CARD);
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(10);
        card.setLayoutParams(params);
        return card;
    }

    /** The dim small print under a control. */
    TextView footer(String text) {
        TextView view = text(text, TEXT_DIM, 12f, 2, 2);
        view.setGravity(Gravity.LEFT);
        return view;
    }

    /** A one-pixel line across the card, with this much space above and below it in dp. */
    View divider(int margin) {
        View line = new View(context);
        line.setBackgroundColor(DIVIDER);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 1);
        params.topMargin = dp(margin);
        params.bottomMargin = dp(margin);
        line.setLayoutParams(params);
        return line;
    }

    /**
     * A checkbox that shows a stored flag and writes it back through {@code flip} when it is
     * changed: the six lines every screen used to repeat for each one.
     */
    CheckBox check(int label, boolean checked, final Flip flip) {
        CheckBox box = new CheckBox(context);
        box.setText(label);
        box.setTextColor(TEXT_WHITE);
        box.setChecked(checked);
        box.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton button, boolean on) {
                flip.set(on);
            }
        });
        return box;
    }
}
