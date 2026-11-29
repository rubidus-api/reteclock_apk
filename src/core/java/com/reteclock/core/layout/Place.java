package com.reteclock.core.layout;

/**
 * Putting one box against a side of the screen, or in the middle of it, in one press (R152).
 *
 * Not {@link Align}, which lines several boxes up with each other, and not {@link LayoutBox#align},
 * which is where the writing sits inside its box. This is where the box sits.
 *
 * It is a one-off: what is written is the box's own place, and nothing remembers that a button put
 * it there. Only the axis asked about is touched. That axis is measured from the side asked for, so
 * the offset <em>is</em> the margin — exact whatever the size of the box, and still the same margin
 * on another screen. A drag keeps the anchor a box had ({@link LayoutBox#placedAt}); this does not,
 * because naming a side is naming what the box is measured from. The size is left alone, so a box
 * as wide as its field wants to be stays that.
 *
 * Margins are fractions of the room the edge strips leave ({@link BoxPlan#contentRoom}), which is
 * the whole screen when there are none: it is what every box is placed in.
 */
public final class Place {

    private Place() {
    }

    /**
     * The box put against a side, {@code margin} away from it, or in the middle.
     *
     * @param across true for left, centre, right; false for top, middle, bottom
     * @param side   {@link Anchor#LEFT}, {@link Anchor#CENTRE} or {@link Anchor#RIGHT}, or the
     *               vertical three, which are the same numbers
     * @param margin ignored in the middle
     * @param rect   where the box is drawn now: left, top, width, height
     * @param room   what the strips leave: left, top, width, height
     */
    public static LayoutBox on(LayoutBox box, boolean across, int side, float margin, float[] rect,
            float[] room) {
        float offset = side == Anchor.CENTRE ? 0f : margin(margin, across, rect, room);
        return across
                ? box.at(Anchor.of(side, Anchor.vertical(box.anchor)), offset, box.y)
                : box.at(Anchor.of(Anchor.horizontal(box.anchor), side), box.x, offset);
    }

    /** The margin that will be used: never outwards, and never so much that the box goes off. */
    public static float margin(float wanted, boolean across, float[] rect, float[] room) {
        float extent = Math.round(across ? room[2] : room[3]);
        float size = across ? rect[2] : rect[3];
        float most = extent <= 0f ? 0f
                : (float) Math.floor((1f - size / extent) * LayoutBox.STEPS + 0.01f)
                        / LayoutBox.STEPS;
        if (wanted != wanted || wanted < 0f || most <= 0f) {
            return 0f;
        }
        return wanted > most ? most : wanted;
    }

    /** The margin a box has now on this axis: none when it is measured from the middle. */
    public static float marginOf(LayoutBox box, boolean across) {
        int side = across ? Anchor.horizontal(box.anchor) : Anchor.vertical(box.anchor);
        return side == Anchor.CENTRE ? 0f : Math.max(0f, across ? box.x : box.y);
    }
}
