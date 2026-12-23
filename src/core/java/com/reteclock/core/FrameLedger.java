package com.reteclock.core;

import java.util.ArrayList;
import java.util.List;

/**
 * What one pass over an animation wrote, and how much more there was (RFC-0020, finding 14).
 *
 * The walk goes on past a full budget to learn how many frames there really are. Those frames are
 * counted here and never listed: a header naming a frame the file does not hold is a file the clock
 * refuses. Once one frame has been left out nothing after it is written either, or the file would
 * hold an animation with a hole in it.
 */
public final class FrameLedger {

    /** The most frames one prepared file may hold. */
    public static final int MAX_FRAMES = 512;

    private final int room;
    private final long budget;
    private final List<Integer> ends = new ArrayList<Integer>();
    private final List<Integer> lengths = new ArrayList<Integer>();
    private int total;
    private long bytes;

    public FrameLedger(int room, long budgetBytes) {
        this.room = Math.max(1, Math.min(MAX_FRAMES, room));
        this.budget = budgetBytes;
    }

    /** Counts a new frame; true when it is to be written, false when there is no more room. */
    public boolean add(int endMs, int length) {
        boolean fits = whole() && ends.size() < room && bytes + length <= budget;
        total++;
        bytes += length;
        if (fits) {
            ends.add(Integer.valueOf(endMs));
            lengths.add(Integer.valueOf(length));
        }
        return fits;
    }

    /** The frame before goes on until here. Nothing to say when that frame was left out. */
    public void hold(int endMs) {
        if (whole() && !ends.isEmpty()) {
            ends.set(ends.size() - 1, Integer.valueOf(endMs));
        }
    }

    /** The last frame written stays up to the end of the animation. */
    public void holdToEnd(int durationMs) {
        int last = ends.size() - 1;
        if (last >= 0 && ends.get(last).intValue() < durationMs) {
            ends.set(last, Integer.valueOf(durationMs));
        }
    }

    /** Whether everything counted was written. */
    public boolean whole() {
        return total == ends.size();
    }

    /** Every frame there is, written or not. */
    public int total() {
        return total;
    }

    /** What every frame would take together, written or not. */
    public long totalBytes() {
        return bytes;
    }

    public List<Integer> ends() {
        return ends;
    }

    public List<Integer> lengths() {
        return lengths;
    }

    /**
     * How far apart to look at an animation so that no more than {@link #MAX_FRAMES} come of it:
     * the usual step, unless a walk at that step found too many.
     */
    public static int sampleMs(int usualMs, int durationMs, int found) {
        if (found <= MAX_FRAMES) {
            return usualMs;
        }
        return Math.max(usualMs, (durationMs + MAX_FRAMES - 1) / MAX_FRAMES);
    }
}
