package com.reteclock.core;

/** How long to wait before trying again: twice as long after each failure, up to a limit. */
public final class Backoff {

    private final long firstMs;
    private final long mostMs;
    private long waitMs;
    private long notBefore;

    public Backoff(long firstMs, long mostMs) {
        this.firstMs = firstMs;
        this.mostMs = mostMs;
    }

    public void failed(long nowMs) {
        waitMs = waitMs == 0 ? firstMs : Math.min(mostMs, waitMs * 2);
        notBefore = nowMs + waitMs;
    }

    /** It worked, or something changed that makes the next try worth making at once. */
    public void reset() {
        waitMs = 0;
        notBefore = 0;
    }

    public boolean waiting(long nowMs) {
        return waitMs > 0 && nowMs < notBefore;
    }
}
