package com.reteclock.core;

/**
 * What a picture or a font must be to come in, whichever door it comes through (RFC-0019,
 * finding 3).
 *
 * The device's own picker and a settings package used to answer differently, so a clock could
 * accept a photograph and then refuse the backup it had made of it. Both now ask here. A still is
 * never decoded at full size — it is sampled down — so its size is bounded only against absurd
 * headers; an animation is decoded frame by frame, so its frames and pixels are bounded, at what the
 * picker has always played.
 */
public final class MediaRules {
    /** Any one file: the picker's own read limit. */
    public static final long FILE_BYTES = 32L * 1024 * 1024;
    /** The longest side of a still the device will sample down. */
    public static final int STILL_EDGE = 16384;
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
        if (width > STILL_EDGE || height > STILL_EDGE) {
            return "is too large a picture (" + width + "×" + height + "); the limit is "
                    + STILL_EDGE + " pixels a side";
        }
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
