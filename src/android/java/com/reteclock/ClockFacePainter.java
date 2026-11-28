package com.reteclock;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;

import com.reteclock.core.CivilTime;
import com.reteclock.core.layout.ClockFace;

/** Monochrome faces. All drawing is in local coordinates inside the caller's rectangle. */
final class ClockFacePainter {
    private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF card = new RectF();
    private final Paint.FontMetrics metrics = new Paint.FontMetrics();
    private static final String[] NUMBERS = {"0","1","2","3","4","5","6","7","8","9"};

    private static final CivilTime SAMPLE = CivilTime.of((10 * 3600 + 10 * 60 + 30) * 1000L, 0);
    private final ClockFace.Flip sampleDigits = new ClockFace.Flip();

    void preview(Canvas c, String role, float x, float y, float w, float h, int ink, int ground) {
        if (ClockFace.analog(role)) {
            analog(c, x, y, Math.min(w, h), SAMPLE, ClockFace.seconds(role), ink);
        } else {
            sampleDigits.update(0, 101030);
            flip(c, x, y, w, h, sampleDigits, ClockFace.seconds(role), 999, ink, ground);
        }
    }

    void analog(Canvas canvas, float x, float y, float side, CivilTime t, boolean seconds,
            int color) {
        canvas.save();
        canvas.translate(x, y);
        canvas.scale(side / 208f, side / 208f);
        pen.setColor(color);
        pen.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < 60; i++) {
            boolean quarter = i % 15 == 0;
            boolean hour = i % 5 == 0;
            pen.setStrokeWidth(quarter ? 4f : hour ? 2.6f : 1f);
            canvas.drawLine(0, -97, 0, quarter ? -82 : hour ? -87 : -94, pen);
            canvas.rotate(6);
        }
        hand(canvas, ClockFace.hourDegrees(t), 49, 7, 5);
        hand(canvas, ClockFace.minuteDegrees(t), 74, 4, 6);
        if (seconds) hand(canvas, t.second * 6, 84, 1.5f, 11);
        canvas.drawCircle(0, 0, 4.5f, pen);
        canvas.restore();
    }

    private void hand(Canvas canvas, float degrees, int length, float width, int tail) {
        canvas.save();
        canvas.rotate(degrees);
        pen.setStrokeWidth(width);
        canvas.drawLine(0, tail, 0, -length, pen);
        canvas.restore();
    }

    void flip(Canvas canvas, float x, float y, float w, float h, ClockFace.Flip flip,
            boolean seconds, int millis, int ink, int ground) {
        int count = seconds ? 6 : 4;
        int width = count * 64 - 4 + (count / 2 - 1) * 14;
        float scale = Math.min(w / width, h / 100f);
        canvas.save();
        canvas.translate(x - width * scale / 2, y - 50 * scale);
        canvas.scale(scale, scale);
        int paper = Color.argb(Color.alpha(ink),
                tint(Color.red(ground), Color.red(ink)),
                tint(Color.green(ground), Color.green(ink)),
                tint(Color.blue(ground), Color.blue(ink)));
        pen.setTypeface(Typeface.DEFAULT_BOLD);
        pen.setTextAlign(Paint.Align.CENTER);
        pen.setTextSize(74);
        pen.getFontMetrics(metrics);
        float baseline = 50 - (metrics.ascent + metrics.descent) / 2;
        float phase = ClockFace.Flip.progress(millis);
        for (int i = 0; i < count; i++) {
            int old = flip.digit(i, true), now = flip.digit(i, false);
            pen.setColor(paper);
            card.set(0, 0, 60, 100);
            canvas.drawRoundRect(card, 5, 5, pen);
            pen.setColor(ink);
            if (old == now || phase >= 1) {
                canvas.drawText(NUMBERS[now], 30, baseline, pen);
            } else {
                half(canvas, now, true, 1, baseline, ink, paper);
                half(canvas, old, false, 1, baseline, ink, paper);
                boolean upper = phase < .5f;
                float fold = (float) Math.abs(Math.cos(Math.PI * phase));
                half(canvas, upper ? old : now, upper, fold, baseline, ink, paper);
            }
            pen.setColor(ground);
            canvas.drawRect(0, 49.3f, 60, 50.7f, pen);
            canvas.translate(64, 0);
            if (i % 2 == 1 && i + 1 < count) {
                pen.setColor(ink);
                canvas.drawCircle(5, 37, 2.2f, pen);
                canvas.drawCircle(5, 63, 2.2f, pen);
                canvas.translate(14, 0);
            }
        }
        canvas.restore();
    }

    private static int tint(int ground, int ink) {
        return (ground * 8 + ink) / 9;
    }

    private void half(Canvas c, int digit, boolean upper, float scale, float baseline,
            int ink, int paper) {
        c.save();
        c.scale(1, scale, 30, 50);
        c.clipRect(0, upper ? 0 : 50, 60, upper ? 50 : 100);
        pen.setColor(paper);
        c.drawRoundRect(card, 5, 5, pen);
        pen.setColor(ink);
        c.drawText(NUMBERS[digit], 30, baseline, pen);
        c.restore();
    }
}
