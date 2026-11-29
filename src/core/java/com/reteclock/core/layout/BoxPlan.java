package com.reteclock.core.layout;

import com.reteclock.core.ClockLayout;
import com.reteclock.core.ClockOptions;
import com.reteclock.core.ClockSamples;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * What a composed layout comes to on a screen of a given size (RFC-0005, R90).
 *
 * Four steps, in order: **measure** what each field would need, **place** each box from its anchor,
 * **fit** the text to the box it was given, and **report** what is wrong with the arrangement. The
 * drawing code stays as dumb as it is today: it is handed a rectangle and a text size per box.
 *
 * Two rules are older than this engine and are kept exactly:
 *
 * - **Nothing is clipped** (R23). A box smaller than the widest thing its field can ever draw does
 *   not cut the text off; the text comes down in size until it fits, the same way
 *   {@link ClockLayout#shrinkToFit} has always done it. Every field is measured at its worst case
 *   rather than at what it happens to say now, so nothing resizes as the clock ticks.
 * - **Only the view measures glyphs.** This asks through {@link ClockLayout.Metrics}, as the old
 *   layout does.
 *
 * Complaints are values, not log lines, because the editor shows them while the user is still on the
 * screen (D3). Overlap and running off the edge are *allowed*: it is the user's screen and a clock
 * deliberately overlapping its own seconds is a legitimate design. Being told is not being overruled.
 */
public final class BoxPlan {

    /** The text had to come down in size to fit the box it was given. */
    public static final int SHRUNK = 0;
    /** Part of the box is outside the screen. */
    public static final int OFF_SCREEN = 1;
    /** Two boxes cover some of the same ground. */
    public static final int OVERLAP = 2;
    /** Nothing at all would be drawn — the one mistake with no way back from the clock face. */
    public static final int NOTHING_DRAWN = 3;

    /** The timer's strip, as a field the engine places without looking inside it (D6, D9). */
    public static final String FIELD_TIMER = "timer";

    /**
     * The height a box arrives at when nothing has said otherwise, as a share of the shorter edge.
     *
     * A field has no natural *height*: a string is drawn at whatever size it is asked for. So a new
     * box has to start somewhere, and this is that somewhere — big enough to read across a room,
     * small enough that four of them fit on a phone. The user then drags it.
     */
    public static final float DEFAULT_HEIGHT_SHARE = 0.12f;

    /** Below this a field is not a clock any more, and the engine says so rather than drawing it. */
    private static final float TOO_SMALL_PX = 6f;

    /** One box, placed. */
    public static final class Placed {
        /** Which field is drawn here. */
        public final String field;
        /** Left, top, width, height, in pixels. */
        public final float[] rect;
        /** The size the text is drawn at, after fitting. */
        public final float textSize;
        /** Where the field's own drawing sits inside the rectangle — one of {@link Anchor}'s nine. */
        public final int align;

        Placed(String field, float[] rect, float textSize, int align) {
            this.field = field;
            this.rect = rect;
            this.textSize = textSize;
            this.align = align;
        }
    }

    /** Something the arrangement does that the user should be told about. */
    public static final class Complaint {
        public final int kind;
        /** The field it is about, or null for a complaint about the layout as a whole. */
        public final String field;
        /** The other field, where the complaint is about a pair. */
        public final String other;
        /** How much the text had to shrink, as a fraction of what it asked for; 1 when it did not. */
        public final float ratio;

        Complaint(int kind, String field, String other, float ratio) {
            this.kind = kind;
            this.field = field;
            this.other = other;
            this.ratio = ratio;
        }
    }

    private final List<Placed> placed;
    private final List<Complaint> complaints;

    private BoxPlan(List<Placed> placed, List<Complaint> complaints) {
        this.placed = Collections.unmodifiableList(placed);
        this.complaints = Collections.unmodifiableList(complaints);
    }

    public List<Placed> placed() {
        return placed;
    }

    public List<Complaint> complaints() {
        return complaints;
    }

    /** Works out where everything goes on a screen of this size. */
    public static BoxPlan of(List<LayoutBox> boxes, int screenW, int screenH,
            ClockOptions options, ClockLayout.Metrics metrics) {
        List<Placed> out = new ArrayList<Placed>();
        List<Complaint> said = new ArrayList<Complaint>();
        float defaultHeight = Math.min(screenW, screenH) * DEFAULT_HEIGHT_SHARE;

        // The timer and the saying are not boxes among the others: each takes a whole edge, and
        // everything else is placed in what is left (D9). Which edge is read off the box's own
        // anchor — a box anchored to the foot of the screen is a strip along the foot — and its
        // thickness is the size it was given on that axis.
        LayoutBox timerBox = findStrip(boxes, FIELD_TIMER);
        LayoutBox sayingBox = findStrip(boxes, ClockLayout.ROLE_QUOTE);
        Strips strips = strips(timerBox, sayingBox, screenW, screenH);
        float[] room = strips.content();

        if (timerBox != null && strips.timer() != null) {
            out.add(new Placed(FIELD_TIMER, strips.timer(),
                    strips.timer()[3], timerBox.align));
        }
        if (sayingBox != null && strips.saying() != null) {
            out.add(new Placed(ClockLayout.ROLE_QUOTE, strips.saying(),
                    strips.saying()[3], sayingBox.align));
        }

        for (LayoutBox box : boxes) {
            if (box == null || !box.shown) {
                continue;
            }
            if (box == timerBox || box == sayingBox) {
                continue;                       // already placed, as a strip
            }
            // The box's height is the size its field is drawn at: a line of text is as tall as its
            // type. Width is either the box's own or whatever that type needs.
            float[] rect;
            float textSize;
            if (ClockFace.isFace(box.field)) {
                rect = faceRect(box, room, defaultHeight);
                textSize = rect[3];
            } else {
                float height = box.heightOn(Math.round(room[3]), defaultHeight);
                textSize = height;
                // A field that is a line of several — the weekday with the date, the year with the
                // seconds — is measured as the line it is, or a box would be sized for its first field.
                float needed = Line.widest(box.field, options, metrics, textSize,
                        screenW > screenH);
                float width = box.widthOn(Math.round(room[2]), needed);

                if (needed > width && width > 0f) {
                    float fitted = ClockLayout.shrinkToFit(textSize, needed, width);
                    said.add(new Complaint(SHRUNK, box.field, null,
                            textSize > 0f ? fitted / textSize : 1f));
                    textSize = fitted;
                }
                if (textSize < TOO_SMALL_PX) {
                    said.add(new Complaint(SHRUNK, box.field, null, 0f));
                }

                // Placed against what the strips left, then moved into place on the screen. That is
                // what makes switching a strip on push the clock over rather than draw over it.
                rect = box.rectOn(Math.round(room[2]), Math.round(room[3]), width, height);
                rect[0] += room[0];
                rect[1] += room[1];
            }
            if (rect[0] < room[0] - 0.5f || rect[1] < room[1] - 0.5f
                    || rect[0] + rect[2] > room[0] + room[2] + 0.5f
                    || rect[1] + rect[3] > room[1] + room[3] + 0.5f) {
                said.add(new Complaint(OFF_SCREEN, box.field, null, 1f));
            }
            out.add(new Placed(box.field, rect, textSize, box.align));
        }

        for (int i = 0; i < out.size(); i++) {
            for (int j = i + 1; j < out.size(); j++) {
                if (overlaps(out.get(i).rect, out.get(j).rect)) {
                    said.add(new Complaint(OVERLAP, out.get(i).field, out.get(j).field, 1f));
                }
            }
        }
        if (out.isEmpty()) {
            said.add(new Complaint(NOTHING_DRAWN, null, null, 1f));
        }
        return new BoxPlan(out, said);
    }

    /** Move between screen pixels in the editors and the content area stored in a layout. */
    public static float[] contentRoom(List<LayoutBox> boxes, int w, int h) {
        LayoutBox timer = findStrip(boxes, FIELD_TIMER);
        LayoutBox quote = findStrip(boxes, ClockLayout.ROLE_QUOTE);
        return strips(timer, quote, w, h).content();
    }

    private static Strips strips(LayoutBox timer, LayoutBox quote, int w, int h) {
        return Strips.of(w, h, edgeOf(timer), thicknessOf(timer, w, h),
                edgeOf(quote), thicknessOf(quote, w, h));
    }

    /**
     * Where a box is on the screen, as the editors read it: where the clock draws it, or, for a
     * hidden box, where it would (R153). A strip is the edge it takes; everything else is a share
     * of the room the strips leave.
     */
    public static float[] rectOf(List<LayoutBox> boxes, LayoutBox box, int screenW, int screenH,
            ClockOptions options, ClockLayout.Metrics metrics) {
        float defaultHeight = Math.min(screenW, screenH) * DEFAULT_HEIGHT_SHARE;
        if (box.isStrip()) {
            Strips strips = strips(findStrip(boxes, FIELD_TIMER),
                    findStrip(boxes, ClockLayout.ROLE_QUOTE), screenW, screenH);
            float[] strip = FIELD_TIMER.equals(box.field) ? strips.timer() : strips.saying();
            return box.shown && strip != null ? strip : box.rectOn(screenW, screenH,
                    box.widthOn(screenW, screenW * 0.4f),
                    box.heightOn(screenH, screenH * DEFAULT_HEIGHT_SHARE));
        }
        float[] room = contentRoom(boxes, screenW, screenH);
        if (ClockFace.isFace(box.field)) {
            return faceRect(box, room, defaultHeight);
        }
        int w = Math.round(room[2]);
        int h = Math.round(room[3]);
        float height = box.heightOn(h, defaultHeight);
        float width = box.naturalWidth()
                ? Line.widest(box.field, options, metrics, height, screenW > screenH)
                : box.widthOn(w, 0f);
        float[] rect = box.rectOn(w, h, width, height);
        rect[0] += room[0];
        rect[1] += room[1];
        return rect;
    }

    /**
     * The box put at this rectangle of the screen, keeping its anchor: the way back from
     * {@link #rectOf}, and the only door the editors write a place through (R153). Written against
     * anything but what it is read from, every save under a strip moved and shrank the box.
     */
    public static LayoutBox place(List<LayoutBox> boxes, LayoutBox box, float[] rect, int screenW,
            int screenH) {
        if (box.isStrip()) {
            return box.placedAt(rect, screenW, screenH);
        }
        float[] room = contentRoom(boxes, screenW, screenH);
        if (ClockFace.isFace(box.field)) {
            return placeFace(box, rect, room);
        }
        int w = Math.max(1, Math.round(room[2]));
        int h = Math.max(1, Math.round(room[3]));
        float[] r = {rect[0] - room[0], rect[1] - room[1], rect[2], rect[3]};
        // No box is larger than the room: what hangs over is cut off at the side it hangs over,
        // so that the side that was not pulled stays where it is.
        for (int axis = 0; axis < 2; axis++) {
            float extent = axis == 0 ? w : h;
            if (r[axis + 2] > extent) {
                float end = r[axis] + r[axis + 2];
                float near = r[axis] < 0f ? Math.min(0f, end - extent) : r[axis];
                r[axis] = near;
                r[axis + 2] = extent;
            }
        }
        return box.placedAt(r, w, h);
    }

    public static float[] faceRect(LayoutBox box, float[] room, float defaultHeight) {
        int w = Math.round(room[2]), h = Math.round(room[3]);
        float height = box.heightOn(h, defaultHeight);
        float aspect = ClockFace.analog(box.field) ? 1f : ClockFace.seconds(box.field) ? 4f : 2.6f;
        float[] rect = box.rectOn(w, h, box.widthOn(w, height * aspect), height);
        rect[0] += room[0];
        rect[1] += room[1];
        return rect;
    }

    public static LayoutBox placeFace(LayoutBox box, float[] screenRect, float[] room) {
        float[] r = screenRect.clone();
        r[0] -= room[0];
        r[1] -= room[1];
        if (ClockFace.analog(box.field)) r[2] = r[3] = Math.min(r[2], r[3]);
        return box.placedAt(r, Math.max(1, Math.round(room[2])), Math.max(1, Math.round(room[3])));
    }

    /** The first box for this field that says it is a strip, or null when there is none. */
    /**
     * Where this layout puts the timer's strip, or null when it has not reserved an edge for it.
     *
     * The same arithmetic {@link #of} uses, asked on its own: the clock has to place the real strip
     * — a view with controls on it — in the room the layout left, and that room is worked out here
     * rather than guessed at by whoever is placing the view. See {@link TimerRoom}.
     */
    public static float[] timerStripOn(List<LayoutBox> boxes, int screenW, int screenH) {
        if (boxes == null) {
            return null;
        }
        LayoutBox timerBox = findStrip(boxes, FIELD_TIMER);
        if (timerBox == null) {
            return null;
        }
        LayoutBox sayingBox = findStrip(boxes, ClockLayout.ROLE_QUOTE);
        return strips(timerBox, sayingBox, screenW, screenH).timer();
    }

    private static LayoutBox findStrip(List<LayoutBox> boxes, String field) {
        for (LayoutBox box : boxes) {
            if (box != null && box.shown && box.isStrip() && field.equals(box.field)) {
                return box;
            }
        }
        return null;
    }

    /**
     * Which edge a strip's box is asking for, read off its anchor.
     *
     * Top or bottom wins over left or right when the anchor names both — a box anchored to the
     * bottom-left is at the bottom, which is the reading a person looking at the canvas would give
     * it. A strip anchored to the middle of the screen has not named an edge, and takes the foot,
     * because that is where a sentence goes.
     */
    private static int edgeOf(LayoutBox box) {
        if (box == null) {
            return Strips.NONE;
        }
        if (box.isStrip()) {
            return box.edge;
        }
        int vertical = Anchor.vertical(box.anchor);
        if (vertical == Anchor.TOP) {
            return Strips.TOP;
        }
        if (vertical == Anchor.BOTTOM) {
            return Strips.BOTTOM;
        }
        int horizontal = Anchor.horizontal(box.anchor);
        if (horizontal == Anchor.LEFT) {
            return Strips.LEFT;
        }
        if (horizontal == Anchor.RIGHT) {
            return Strips.RIGHT;
        }
        return Strips.BOTTOM;
    }

    /** How deep the strip is: the size the box was given on the axis its edge runs across. */
    private static float thicknessOf(LayoutBox box, int screenW, int screenH) {
        if (box == null) {
            return 0f;
        }
        int edge = edgeOf(box);
        return edge == Strips.TOP || edge == Strips.BOTTOM
                ? box.heightOn(screenH, screenH * DEFAULT_HEIGHT_SHARE)
                : box.widthOn(screenW, screenW * DEFAULT_HEIGHT_SHARE);
    }

    /**
     * The widest this field can ever draw at this size — its worst case, not what it says now.
     *
     * Public because the tests and the editor both want to ask it: "will this fit" is the question
     * behind every complaint, and it should be asked the same way everywhere.
     */
    public static float widestOf(String field, ClockOptions options,
            final ClockLayout.Metrics metrics, final float textSize) {
        final String role = field;
        return ClockSamples.widest(ClockSamples.of(field, options), new ClockSamples.Widths() {
            @Override
            public float of(String text) {
                return metrics.width(role, text, textSize);
            }
        });
    }

    /** Touching edge to edge is not overlapping; a shared pixel is. */
    private static boolean overlaps(float[] a, float[] b) {
        return a[0] < b[0] + b[2] - 0.001f
                && b[0] < a[0] + a[2] - 0.001f
                && a[1] < b[1] + b[3] - 0.001f
                && b[1] < a[1] + a[3] - 0.001f;
    }
}
