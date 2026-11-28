package com.reteclock.core;

/**
 * What a picture or a font must be to come in, whichever door it comes through (RFC-0019,
 * finding 3).
 *
 * The device's own picker and a settings package used to answer differently, so a clock could
 * accept a photograph and then refuse the backup it had made of it. A package is now checked no
 * more strictly than the picker takes files in: a still is never decoded at full size, so any
 * readable size is accepted; an animation is decoded frame by frame, so its frames and pixels are
 * bounded, above what an old phone's memory lets the picker play.
 */
public final class MediaRules {
    /** Any one file: the picker's own read limit. */
    public static final long FILE_BYTES = 32L * 1024 * 1024;
    /** An animation's canvas: 4096 × 4096. */
    public static final long ANIMATION_CANVAS = 16L * 1024 * 1024;
    /** Every frame's pixels added up, so a file cannot ask for unbounded decoding work. */
    public static final long ANIMATION_PIXELS = 1L << 30;
    public static final int ANIMATION_FRAMES = 4096;

    private MediaRules() {
    }

    /** Null when a still of this size may come in; otherwise the reason, in a sentence. */
    public static String still(int width, int height) {
        if (width < 1 || height < 1) {
            return "is not a picture this device can read";
        }
        // No size limit beyond the file's: a still is only ever decoded sampled down, which is
        // how the picker took it in the first place.
        return null;
    }

    /**
     * Whether a file's first four bytes are a font's: TrueType ({@code 00 01 00 00}), OpenType
     * ({@code OTTO}), a collection ({@code ttcf}) or an Apple TrueType font ({@code true}). The name
     * is not asked: the picker never asked it either.
     */
    public static boolean font(byte[] head) {
        if (head == null || head.length < 4) {
            return false;
        }
        if (head[0] == 0 && head[1] == 1 && head[2] == 0 && head[3] == 0) {
            return true;
        }
        String tag = new String(head, 0, 4, java.nio.charset.Charset.forName("US-ASCII"));
        return tag.equals("OTTO") || tag.equals("ttcf") || tag.equals("true");
    }
}
