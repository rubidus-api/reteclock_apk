package com.reteclock;

import android.app.Activity;
import android.app.ProgressDialog;
import android.os.Handler;
import android.os.Looper;

/**
 * Slow work for a settings screen (RFC-0019, finding 7).
 *
 * Reading a package, applying it, writing one and adding many pictures can take seconds on an old
 * phone; on the main thread that is "not responding". This runs one job at a time on its own
 * thread behind a progress dialog, and hands the result back on the main thread only while the
 * screen is still there. A second job asked for while one runs is refused, so a double tap does
 * not import twice.
 */
final class SettingsWork {
    interface Job<T> {
        T run() throws Exception;
    }

    interface Done<T> {
        /** On the main thread, with the job's result, or its failure and a null result. */
        void done(T result, Exception failure);
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private final Activity activity;
    private boolean busy;
    private boolean detached;
    private ProgressDialog progress;

    SettingsWork(Activity activity) {
        this.activity = activity;
    }

    boolean busy() {
        return busy;
    }

    /** Starts the job; false, and nothing started, when one is already running. */
    <T> boolean start(int message, final Job<T> job, final Done<T> done) {
        if (busy) {
            return false;
        }
        busy = true;
        progress = new ProgressDialog(activity);
        progress.setMessage(activity.getString(message));
        progress.setIndeterminate(true);
        progress.setCancelable(false);
        progress.show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                T result = null;
                Exception failure = null;
                try {
                    result = job.run();
                } catch (Exception e) {
                    failure = e;
                } catch (OutOfMemoryError e) {
                    failure = new java.io.IOException("out of memory");
                }
                final T answer = result;
                final Exception problem = failure;
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        dismiss();
                        if (!detached && !activity.isFinishing()) {
                            done.done(answer, problem);
                        }
                    }
                });
            }
        }, "settings-work").start();
        return true;
    }

    /**
     * The screen is going: no result is delivered to it. The job itself runs to its end, because
     * an import stopped half way is what the journal exists to undo, not something to cause.
     */
    void detach() {
        detached = true;
        dismiss();
    }

    private void dismiss() {
        if (progress == null) {
            return;
        }
        try {
            progress.dismiss();
        } catch (RuntimeException gone) {
            // Its window has already gone.
        }
        progress = null;
    }
}
