package com.reteclock;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;

import java.util.List;

import com.reteclock.core.LaunchRoute;
import com.reteclock.core.TimerPreset;
import com.reteclock.core.Tones;

/**
 * Full-screen clock activity.
 *
 * Launched from the home screen, from a desk dock, or by {@link PowerConnectionReceiver} when the
 * device starts charging. It keeps the screen on for as long as it is visible.
 *
 * A long press opens the settings screen. Since nothing on screen says so, the clock says it once
 * on launch — but only when the user opened it themselves, and only until they have been there.
 */
public class ClockActivity extends WebActivity {

    /** Set by {@link PowerConnectionReceiver} so the clock knows it may show over the lock screen. */
    public static final String EXTRA_DOCK = "com.reteclock.DOCK";

    private ClockView view;
    /** Which slide is in force, asked once a second (issue #53). */
    private SlideWatch slideWatch;
    /** Whether the clock is asleep, asked once a second (issue #54). */
    private SleepWatch sleepWatch;
    /** The bells, riding the clock's own tick. */
    private BellRinger bells;
    /** The player the timer's own cues use; the bells have one of their own. */
    private final SoundPlayer cuePlayer = new SoundPlayer();
    /** The timer's strip beside the clock, or null when the timer is switched off. */
    private TimerView timer;
    /** Everything on screen: the clock, the strip, and the sheet the flash uses. */
    private FrameLayout root;
    /** The size {@link #layOutScreen} last placed things for, so a different one places them again. */
    private int laidOutW;
    private int laidOutH;
    private View flash;
    private TimerSounds sounds;
    private TimerVoice voice;
    /** This run leaves the imported images and fonts alone; the run before it never came back. */
    private boolean safeMode;
    private final android.os.Handler handler = new android.os.Handler();

    /**
     * Clears the mark this run left, once it has lasted long enough to be worth trusting.
     *
     * Late enough that the pictures have been decoded and drawn many times over: whatever is going
     * to hang the clock has had its chance by then, and a run that gets here really was healthy.
     */
    private final Runnable reportHealthy = new Runnable() {
        @Override
        public void run() {
            Settings.setRunUnfinished(ClockActivity.this, false);
        }
    };

    /**
     * The way to the clock from anywhere in the app: the one already in the task, with whatever was
     * opened over it closed. Without CLEAR_TOP every press put another clock on top of the last, and
     * each kept its pictures (RFC-0020, finding 5).
     */
    static Intent intent(android.content.Context context) {
        return new Intent(context, ClockActivity.class).addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }

    /** The charger may start a clock that is already here; its flags follow in onResume. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent != null && intent.getBooleanExtra(EXTRA_DOCK, false)) {
            setIntent(intent);
        }
    }

    /**
     * Sends a home-screen tap to the settings when that is where it belongs.
     *
     * The button opens the clock (issue #39), which is what the app did before an unusable picture
     * made a door necessary. Two things still open the door instead: the user asking for it, and a
     * run that never came back — the case the door was built for, which the mark now detects rather
     * than the launcher guarding against it. Anything that is not a person tapping the icon — the
     * dock, the charger, the screensaver — goes to the clock whatever else is true.
     */
    private boolean routeToSettings() {
        Intent intent = getIntent();
        boolean fromHomeScreen = intent != null && intent.hasCategory(Intent.CATEGORY_LAUNCHER);
        int route = LaunchRoute.of(fromHomeScreen, Settings.directStart(this),
                Settings.runUnfinished(this));
        if (route != LaunchRoute.SETTINGS) {
            return false;
        }
        startActivity(new Intent(this, SettingsActivity.class));
        finish();
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (routeToSettings()) {
            return;
        }

        // Which way up, before anything is laid out (issue #61). The manifest keeps the
        // configuration change to ourselves, so a change here arrives as onConfigurationChanged
        // and the screen is simply laid out again.
        applyScreenTurn();

        int flags = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_FULLSCREEN;
        // Asked to stay up: the same flags the charger already brings, but every time. The screen
        // never sleeps, the keyguard never covers the clock, and nothing takes it away — which is
        // what a clock on a wall, running a timer, is for.
        if (Settings.stayUnlocked(this)
                || (getIntent() != null && getIntent().getBooleanExtra(EXTRA_DOCK, false))) {
            flags |= WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON;
        }
        getWindow().addFlags(flags);

        // Read the mark before this run writes its own: it belongs to the run before this one.
        // A trial of a picture-quality step that never came back is read here, once: the step is
        // refused and the mark cleared, so the next run is not asked to walk into it again. This is
        // the far half of RFC-0011 — the near half is that the step was never written, so this run
        // is already drawing at the step that last worked.
        Settings.readUnfinishedTrial(this);
        // A run that did not survive at all also drops the quality one step, for the same reason a
        // safe start leaves the pictures alone: repeating what killed the last run is not a plan.
        if (Settings.runUnfinished(this)) {
            int at = Settings.imageQuality(this);
            if (at != com.reteclock.core.ImageQuality.FLOOR) {
                Settings.refuseImageStep(this, at);
            }
        }
        safeMode = com.reteclock.core.SafeStart.safeMode(Settings.runUnfinished(this));
        if (safeMode) {
            Settings.setSafeNotice(this, true);
        }

        view = new ClockView(this, safeMode);
        view.allowWallpaper(true);
        // A bell is not part of the clock's drawing, but it happens on the clock's second.
        bells = new BellRinger(this);
        slideWatch = new SlideWatch(this);
        sleepWatch = new SleepWatch(this);
        // A timer counting has the right of way over a bell — see BellRinger.Busy.
        bells.setBusy(new BellRinger.Busy() {
            @Override
            public boolean timerIsRunning() {
                return timer != null && timer.isRunning();
            }
        });
        // A bell that can be put off asks a question, and only this screen can be asked it: the
        // screensaver is not handed its touches, so there it rings and a touch stops it as before.
        bells.setRinging(new BellRinger.Ringing() {
            @Override
            public void bellIsRinging(com.reteclock.core.Bell bell) {
                showBellCard(bell);
            }
        });
        // A bell that woke the phone, rung here because this screen is showing (RFC-0012).
        bells.setWakeRinging(new BellRinger.WakeRinging() {
            @Override
            public void wakeIsRinging(com.reteclock.core.Bell bell) {
                showWakeCard(bell);
            }
        });
        // The components and the held wake-up are made to agree with the switch whenever the app
        // starts: an update, a restore or a crash can each have left them out of step.
        WakeBells.reconcile(this);
        view.setOnSecond(new ClockView.OnSecond() {
            @Override
            public void second(long nowMs) {
                bells.tick(nowMs);
                sayTheHour(nowMs);
                // A slide ending is a different layout, pictures and strip (issue #53).
                if (slideWatch.changed(nowMs)) {
                    view.reloadOptions();
                    layOutScreen();
                }
                // Falling asleep or waking by the schedule: the background, the strip and the
                // brightness all change together (issue #54).
                if (sleepWatch.changed(nowMs)) {
                    applySleep();
                }
            }
        });
        // A tap on the clock face stops whatever is sounding — a bell, an alarm rung on this screen,
        // a timer cue — and otherwise says the time if that was asked for (issue #57) and nothing
        // if it was not; the menu is behind a long press. It used to dim
        // the screen (issue #41) and, asleep, to wake the clock; the owner took both away once sleep
        // mode had its own button and brightness (RFC-0014 D4, revised 2026-09-15), so a hand
        // reaching for a ringing clock in the dark cannot also change what the clock looks like.
        // Clickable, but deliberately *not* focusable: this is the whole screen. A focus ring
        // around the clock face would be a teal rectangle on somebody's bedside table, and the
        // keys it would catch are already answered by onKeyDown. See KeyRoute and Focusable.
        view.setClickable(true);
        // Said outright: from Android 8 a clickable view is focusable unless told otherwise, so the
        // face took the focus from a keyboard, lit the whole screen with its focus colour, and ate
        // Enter and Space before the clock could answer them (issue #64).
        view.setFocusable(false);
        // The calendar's arrows are part of the clock's own face, so a touch is offered to them
        // before it is taken as "open the menu". They exist only while the calendar does.
        view.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, android.view.MotionEvent event) {
                int action = event.getAction();
                if (action == android.view.MotionEvent.ACTION_DOWN) {
                    // A ringing bell takes the touch before anything else does, and the touch is
                    // then spent: somebody reaching to stop a sound is not asking for a menu.
                    // Taken now, and the rest of the gesture with it: consuming only the press
                    // leaves the release to the view, which counts it as a tap and opens the menu
                    // on top of whatever the arrow just did.
                    ownGesture = silenceWhatIsSounding()
                            || view.pageCalendar(event.getX(), event.getY())
                            || view.nextSaying(event.getX(), event.getY());
                    swiping = false;
                    swipeOn = !ownGesture && Settings.swipe(ClockActivity.this).isOn(
                            getResources().getConfiguration().orientation
                                    == Configuration.ORIENTATION_LANDSCAPE);
                    downX = event.getX();
                    downY = event.getY();
                    return ownGesture;
                }
                if (!ownGesture && swipeOn) {
                    // A sideways swipe goes to the next layout of the swipe list or the one before
                    // (issue #70, R144). Once the touch has gone clearly across it is the swipe's:
                    // the view is told the touch is over, so no tap and no long press follow it.
                    float dx = event.getX() - downX, dy = event.getY() - downY;
                    float density = getResources().getDisplayMetrics().density;
                    // Claimed on the way, or on release for a flick so quick that no move came
                    // between the press and the release.
                    if (!swiping && ((action == android.view.MotionEvent.ACTION_MOVE
                            && com.reteclock.core.SwipeGesture.claims(dx, dy, density))
                            || (action == android.view.MotionEvent.ACTION_UP
                            && com.reteclock.core.SwipeGesture.step(dx, dy, view.getWidth(),
                                    density) != 0))) {
                        swiping = true;
                        android.view.MotionEvent cancel = android.view.MotionEvent.obtain(event);
                        cancel.setAction(android.view.MotionEvent.ACTION_CANCEL);
                        view.onTouchEvent(cancel);
                        cancel.recycle();
                    }
                    if (swiping) {
                        if (action == android.view.MotionEvent.ACTION_UP) {
                            swiping = false;
                            swipeLayout(com.reteclock.core.SwipeGesture.step(dx, dy,
                                    view.getWidth(), density));
                        } else if (action == android.view.MotionEvent.ACTION_CANCEL) {
                            swiping = false;
                        }
                        return true;
                    }
                }
                if (!ownGesture) {
                    return false;
                }
                if (action == android.view.MotionEvent.ACTION_UP
                        || action == android.view.MotionEvent.ACTION_CANCEL) {
                    ownGesture = false;
                }
                return true;
            }
        });
        // And, if the user asked for it, says what time it is (issue #57). The click only
        // arrives when the touch above let it through — so a tap that stopped a bell, or turned a
        // calendar page, does not also talk over what it just silenced.
        view.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                speakTheTime();
            }
        });
        view.setLongClickable(true);
        view.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                ClockMenu.show(ClockActivity.this);
                return true;
            }
        });

        // The screen is laid out for the size the root really is, and again whenever that turns out
        // to be different (issue #60). Before the first layout pass the root has no size yet and the
        // best guess is the whole screen; hiding the bars is what makes it so, and the pass after
        // is the proof.
        root = new FrameLayout(this) {
            @Override
            protected void onSizeChanged(int w, int h, int oldW, int oldH) {
                super.onSizeChanged(w, h, oldW, oldH);
                if (w > 0 && h > 0 && (w != laidOutW || h != laidOutH)) {
                    post(new Runnable() {
                        @Override
                        public void run() {
                            if (!isFinishing()) {
                                layOutScreen();
                            }
                        }
                    });
                }
            }
        };
        setContentView(root);
        layOutScreen();
        hideSystemBars();
        maybeHintAtSettings();
    }

    /**
     * Puts the clock on screen, with the timer's strip beside it when the timer is on: down the
     * left in landscape, across the top in portrait.
     *
     * Called again when the screen turns, because this activity handles its own configuration
     * changes and the strip has to change sides.
     */
    /** The layout a swipe went to is drawn as a slide ending is: options, layout, pictures, strip. */
    private void swipeLayout(int step) {
        boolean landscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        if (step == 0 || !Settings.swipeLayout(this, landscape, step)) {
            return;
        }
        view.reloadOptions();
        slideWatch.reload();
        layOutScreen();
    }

    private void layOutScreen() {
        applyWallpaper();
        // The strip is built afresh each time; the one being dropped must stop ticking, or it goes
        // on sounding its own copy of the run in the background.
        if (timer != null) {
            timer.retire();
        }
        root.removeAllViews();
        if (view.getParent() instanceof android.view.ViewGroup) {
            ((android.view.ViewGroup) view.getParent()).removeView(view);
        }

        boolean landscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        // The root's own size when it has one for this way up. Just after a turn it still has the
        // old one, and the guess stands in until the layout pass brings the new size back here.
        int rootW = root.getWidth();
        int rootH = root.getHeight();
        if (rootW > 0 && rootH > 0 && (rootW == rootH || (rootW > rootH) == landscape)) {
            laidOutW = rootW;
            laidOutH = rootH;
        } else {
            int[] screen = FullScreen.size(this);
            laidOutW = screen[0];
            laidOutH = screen[1];
        }
        boolean wantTimer = !safeMode && Settings.timerOn(this)
                && !Settings.timerPresets(this).isEmpty();

        // A television that overscans eats a border, and the saying and the date line live in it.
        // Zero unless the option is on: see SafeArea, and RFC-0009 Q2.
        int safe = com.reteclock.core.SafeArea.marginPx(
                getResources().getDisplayMetrics().widthPixels,
                getResources().getDisplayMetrics().heightPixels,
                Settings.safeArea(this));

        if (!wantTimer) {
            timer = null;
            view.setContentInset(safe, safe, safe, safe);
            root.addView(view, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        } else {
            timer = new TimerView(this);
            timer.setListener(timerListener);
            List<TimerPreset> presets = Settings.timerPresets(this);
            TimerPreset chosen = presets.get(Settings.timerChosen(this));
            timer.setPreset(chosen);
            // A timer started before the screen was left, or turned, carries on from where it is.
            timer.adopt(com.reteclock.core.TimerMemory.restore(chosen,
                    Settings.runPreset(this), Settings.runOrigin(this),
                    Settings.runPausedAt(this), android.os.SystemClock.elapsedRealtime()),
                    Settings.runStarted(this));
            // The L on the strip, and the bar one control shorter to make room for it.
            timer.setLogKept(Settings.timerLogKept(this));

            // Hiding empties the strip; it does not take it away. The clock keeps the shape and
            // the size it had, so nothing on it moves or reflows, and the hourglass stays on the
            // very pixel it was on. Only switching the timer off entirely gives the space back,
            // and that is the branch above.
            timer.setHidden(Settings.timerHiddenInForce(this, System.currentTimeMillis()));
            timer.setSleep(Settings.sleepButton(this), sleepWatch.asleep());
            // The strip's controls are drawn in the clock's own text colour, so the two belong to
            // the same clock rather than looking like a panel bolted on.
            int chosenText = Settings.colorInForce(this, Settings.KEY_TEXT_COLOR);
            int chosenBackground = com.reteclock.core.ClockColors.opaque(
                    Settings.colorInForce(this, Settings.KEY_BACKGROUND_COLOR));
            timer.setChrome(
                    com.reteclock.core.ClockColors.resolveText(chosenText, chosenBackground));

            // The clock is laid out at full size *under* the strip. Its background — a colour, or
            // a picture, or a GIF playing — therefore runs the whole width of the screen and the
            // strip sits in it rather than cutting it in two.
            //
            // Whether the *text* keeps clear of the strip depends on who arranged it, and that is
            // the whole of issue #52. See TimerRoom: the app's own arrangement is moved over,
            // because the app placed those digits and can place them elsewhere; a layout somebody
            // drew is not, because they placed every box against the whole screen in the editor
            // and the editor never showed the timer taking a bite out of it.
            int strip = stripThickness(landscape);
            int edge = landscape ? com.reteclock.core.layout.Strips.LEFT
                    : com.reteclock.core.layout.Strips.TOP;
            java.util.List<com.reteclock.core.layout.LayoutBox> drawnBoxes = drawnBoxes(landscape);
            // Placed against the clock's own size, which is the size its boxes are placed against.
            // The display metrics are the screen less the navigation bar, so a strip drawn at the
            // foot of the screen used to stop short of it by the bar and sit on the box above
            // (issue #60).
            com.reteclock.core.layout.TimerRoom room = com.reteclock.core.layout.TimerRoom.of(
                    drawnBoxes != null, drawnBoxes,
                    laidOutW, laidOutH, edge, strip, true);
            boolean overlaid = room.insetLeft == 0 && room.insetTop == 0
                    && room.insetRight == 0 && room.insetBottom == 0;

            root.addView(view, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            view.setContentInset(safe + room.insetLeft, safe + room.insetTop,
                    safe + room.insetRight, safe + room.insetBottom);

            FrameLayout.LayoutParams band;
            if (overlaid) {
                // Placed at the rectangle the layout's own arithmetic produced, in the screen's own
                // coordinates. No television margin is added: the layout was drawn against the
                // whole screen, and moving the strip in from an edge the boxes were placed against
                // would put it over one of them.
                band = new FrameLayout.LayoutParams(
                        Math.round(room.strip[2]), Math.round(room.strip[3]));
                band.gravity = Gravity.LEFT | Gravity.TOP;
                band.leftMargin = Math.round(room.strip[0]);
                band.topMargin = Math.round(room.strip[1]);
                // A hidden strip over somebody's layout takes nothing at all — not the pixels and
                // not the touches. Left as it is, it would swallow taps on whatever it lies over
                // and open the preset list from a part of the screen that shows a clock.
                if (Settings.timerHiddenInForce(this, System.currentTimeMillis())) {
                    timer.setVisibility(View.GONE);
                    // The moon is the one thing that stays, at the strip's near end.
                    float[] r = room.strip;
                    boolean across = r[2] >= r[3];
                    int size = Math.round(across ? r[3] : r[2]);
                    addSleepButton(Math.round(r[0]),
                            Math.round(across ? r[1] : r[1] + r[3] - r[2]), size, false);
                }
            } else {
                boolean vertical = edge == com.reteclock.core.layout.Strips.LEFT
                        || edge == com.reteclock.core.layout.Strips.RIGHT;
                band = vertical
                        ? new FrameLayout.LayoutParams(strip, FrameLayout.LayoutParams.MATCH_PARENT)
                        : new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, strip);
                band.gravity = (edge == com.reteclock.core.layout.Strips.RIGHT
                                ? Gravity.RIGHT : Gravity.LEFT)
                        | (edge == com.reteclock.core.layout.Strips.BOTTOM
                                ? Gravity.BOTTOM : Gravity.TOP);
                // The strip moves in with everything else: it is at an edge, which is the part of
                // the screen a television is eating.
                band.setMargins(safe, safe, safe, safe);
            }
            root.addView(timer, band);
        }

        if (timer == null && Settings.sleepButton(this)) {
            // No strip to carry the moon: it goes where the strip's near end would be — the top
            // left standing up, the bottom left lying down — so it does not move when the timer
            // is switched on or off.
            int size = stripThickness(landscape);
            addSleepButton(safe, landscape ? -1 : safe, size, landscape);
        }

        // The sheet the flash uses, above everything and invisible until it is wanted.
        flash = new View(this);
        flash.setBackgroundColor(Color.WHITE);
        flash.setVisibility(View.INVISIBLE);
        root.addView(flash, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }

    /** The setting can be changed while the clock is up, so the flags follow it on every return. */
    private void applyStayUnlocked() {
        int flags = WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON;
        if (Settings.stayUnlocked(this)
                || (getIntent() != null && getIntent().getBooleanExtra(EXTRA_DOCK, false))) {
            getWindow().addFlags(flags);
        } else {
            getWindow().clearFlags(flags);
        }
    }

    /**
     * Which edge the timer's strip is on: the layout's answer where there is one, or the app's.
     *
     * The app's own answer is the one it has always given — down the left lying down, across the
     * top standing up. A drawn layout can say otherwise, and a broken one says nothing: anything
     * unreadable falls back, for the same reason the clock's own drawing does.
     */
    /**
     * The boxes of the layout the user drew for this way up, or null to let the app arrange it.
     *
     * The same four cases {@link ClockView} treats as one — automatic, nothing for this
     * orientation, nothing drawn at all, or something that threw — because the answer here has to
     * agree with the answer there: whoever arranges the clock decides whether it is moved over for
     * the timer's strip.
     */
    private java.util.List<com.reteclock.core.layout.LayoutBox> drawnBoxes(boolean landscape) {
        if (safeMode) {
            return null;
        }
        try {
            com.reteclock.core.layout.LayoutPreset preset =
                    Settings.layoutInForce(this, landscape);
            if (preset == null || preset.isAutomatic()) {
                return null;
            }
            java.util.List<com.reteclock.core.layout.LayoutBox> boxes = preset.boxes();
            return boxes == null || boxes.isEmpty() ? null : boxes;
        } catch (RuntimeException broken) {
            return null;
        }
    }

    /** Asks Android for the way up the settings name; the system's own choice by default. */
    private void applyScreenTurn() {
        try {
            setRequestedOrientation(
                    com.reteclock.core.ScreenTurn.requested(Settings.screenTurn(this)));
        } catch (RuntimeException refused) {
            // A platform that will not be told keeps whatever it was doing, which is a clock the
            // right way up more often than not.
        }
    }

    private int stripThickness(boolean landscape) {
        android.util.DisplayMetrics metrics = getResources().getDisplayMetrics();
        int shorter = Math.min(metrics.widthPixels, metrics.heightPixels);
        // Eight per cent of the shorter edge. It was sixteen, and on a real phone that was a band
        // as wide as a thumb for what is, most of the time, a bar and three small numbers. Halving
        // it halves everything on it too: the controls and the lettering are both measured from the
        // strip's thickness, so there is one number here rather than three that must agree.
        int wanted = Math.round(shorter * 0.08f);
        int floor = Math.round(28f * metrics.density);
        int ceiling = Math.round(60f * metrics.density);
        return Math.max(floor, Math.min(wanted, ceiling));
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        // The phone may have gone from its light theme to its dark one, which is a colour change
        // here (issue #33) — the clock reads its colours again rather than waiting for a restart.
        view.reloadOptions();
        // The strip changes sides; the clock re-measures itself as it always did.
        layOutScreen();
        hideSystemBars();
    }

    /** What the strip asks the world for: sounds, speech, a flash, and the preset list. */
    /** Whether the touch in progress belongs to the calendar's arrows or to the saying. */
    /** A touch on the face that may be a sideways swipe, and where it began (R144). */
    private boolean swipeOn, swiping;
    private float downX, downY;
    private boolean ownGesture;

    /** The card a ringing bell raised, while it is up. One bell is asked about at a time. */
    private android.app.Dialog bellCard;

    /**
     * Raises the card for a bell that can be put off.
     *
     * A second bell arriving while the first card is up does not stack a second card: the sound is
     * the notice, and one question on screen is the whole point of asking one.
     */
    private void showBellCard(final com.reteclock.core.Bell bell) {
        if (bellCard != null && bellCard.isShowing()) {
            return;
        }
        if (isFinishing()) {
            return;
        }
        bellCard = BellCard.show(this, bell, new BellCard.Answer() {
            @Override
            public void putOff() {
                bells.putOff(bell, System.currentTimeMillis());
            }

            @Override
            public void stop() {
                bells.stopRinging(bell);
            }

            @Override
            public void unanswered() {
                bells.stopRinging(bell);
            }
        });
    }

    private android.app.Dialog wakeCard;

    /** The same card, for a wake bell; its answers go to the wake bells, not to the tick. */
    private void showWakeCard(com.reteclock.core.Bell bell) {
        if (isFinishing()) {
            bells.endWake(com.reteclock.core.WakeLog.STOPPED);
            return;
        }
        wakeCard = BellCard.show(this, bell, new BellCard.Answer() {
            @Override
            public void putOff() {
                bells.endWake(com.reteclock.core.WakeLog.PUT_OFF);
            }

            @Override
            public void stop() {
                bells.endWake(com.reteclock.core.WakeLog.STOPPED);
            }

            @Override
            public void unanswered() {
                bells.endWake(com.reteclock.core.WakeLog.UNANSWERED);
            }
        });
    }

    private final WakeBells.Host wakeHost = new WakeBells.Host() {
        @Override
        public void takeWake(com.reteclock.core.Bell bell, long dueEpochMillis) {
            bells.takeWake(bell, dueEpochMillis);
        }
    };

    /**
     * The phone's wallpaper behind the clock, or the black window the clock has always had
     * (issue #65). The platform draws the wallpaper — a live one too — under a window that asks
     * for it, so no permission and no copy of the picture are involved; the clock face is then
     * clear wherever it has no writing (see {@link ClockView#allowWallpaper}).
     */
    private void applyWallpaper() {
        boolean landscape = getResources().getConfiguration().orientation
                == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        boolean on = !safeMode && Settings.wallpaperInForce(this, landscape);
        if (on) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);
            getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);
            getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(Color.BLACK));
        }
    }

    /** When {@link #sayTheHour} last looked; reset on the way back, so a turned hour is not late. */
    private long hourLooked = com.reteclock.core.HourChime.NEVER;

    /**
     * The time said as each hour turns, if that is switched on (issue #67) — in the reading the tap
     * uses, at the Volume card's level for the spoken time. Not while the clock is asleep, while a
     * timer is counting (it has the right of way, as over a bell) or while a bell is ringing.
     */
    private void sayTheHour(long nowMs) {
        long last = hourLooked;
        hourLooked = nowMs;
        if (!Settings.speakHour(this) || !com.reteclock.core.HourChime.due(last, nowMs,
                Settings.offsetMinutes(this, nowMs))) {
            return;
        }
        if (sleepWatch.asleep() || timerRunning() || bells.isRinging() || bells.justRang()) {
            return;
        }
        float gain = Settings.soundGain(this, com.reteclock.core.SoundLevels.SPOKEN_TIME);
        if (gain <= 0f) {
            return;
        }
        if (voice == null) {
            voice = new TimerVoice(this);
        }
        voice.say(Settings.spokenTimeNow(this), android.os.SystemClock.elapsedRealtime(), gain);
    }

    @SuppressWarnings("deprecation")
    static boolean screenOn(android.content.Context context) {
        try {
            android.os.PowerManager power = (android.os.PowerManager)
                    context.getSystemService(android.content.Context.POWER_SERVICE);
            return power == null || power.isScreenOn();
        } catch (RuntimeException e) {
            return true;
        }
    }

    /** Pause, Resume or Stop on the timer's notification while the clock shows: take it up. */
    private final Runnable takeUpChangedRun = new Runnable() {
        @Override
        public void run() {
            handler.post(new Runnable() {
                @Override
                public void run() {
                    if (timer != null && TimerSoundService.takeChanged()) {
                        timer.handOver(storedRun(), Settings.runStarted(ClockActivity.this));
                    }
                }
            });
        }
    };

    /** The run written down, as the service may have left it. */
    private com.reteclock.core.TimerRun storedRun() {
        List<TimerPreset> presets = Settings.timerPresets(this);
        if (presets.isEmpty()) {
            return null;
        }
        return com.reteclock.core.TimerMemory.restore(presets.get(Settings.timerChosen(this)),
                Settings.runPreset(this), Settings.runOrigin(this), Settings.runPausedAt(this),
                android.os.SystemClock.elapsedRealtime());
    }

    /** Takes the card away with the screen, so it is not left over a window nobody is at. */
    private void dismissBellCard() {
        if (bellCard != null) {
            if (bellCard.isShowing()) {
                bellCard.dismiss();
            }
            bellCard = null;
        }
    }

    /**
     * Says what time it is, in the clock's own reckoning (issue #57).
     *
     * The reading comes from {@link com.reteclock.core.SpokenTime} rather than from the face: the
     * face may be padded, may be hiding its marker for want of room, and is in any case drawn for
     * an eye rather than an ear. The offset is the app's own, so a phone whose zone database is
     * out of date speaks the time the clock is showing.
     */
    private void speakTheTime() {
        float gain = Settings.soundGain(this, com.reteclock.core.SoundLevels.SPOKEN_TIME);
        if (!Settings.speakTime(this) || gain <= 0f) {
            return;
        }
        if (voice == null) {
            voice = new TimerVoice(this);
        }
        // The time alone, "13:30" or "1:30 PM": the engine reads it in its own language, which an
        // English sentence around it would stop a Korean or Persian voice from doing (T111).
        voice.say(Settings.spokenTimeNow(this), android.os.SystemClock.elapsedRealtime(), gain);
    }

    /**
     * Stops whatever the app is playing, and says whether there was anything to stop.
     *
     * A bell or a timer's own sound, either way: a touch that lands on a phone making a noise means
     * "enough", and it means that before it means anything else on this screen.
     */
    private boolean silenceWhatIsSounding() {
        boolean stopped = bells.silence();
        if (cuePlayer.isPlaying()) {
            cuePlayer.fadeOutAndStop();
            stopped = true;
        }
        // The timer's own sounds are the service's to play (R145), and to stop.
        if (TimerSoundService.silence()) {
            stopped = true;
        }
        return stopped;
    }

    private final TimerView.Listener timerListener = new TimerView.Listener() {
        @Override
        public void remember(com.reteclock.core.TimerRun run, long startEpochMs) {
            if (run == null) {
                Settings.forgetRun(ClockActivity.this);
            } else {
                Settings.rememberRun(ClockActivity.this,
                        com.reteclock.core.TimerMemory.identityOf(timer == null
                                ? null : timer.preset()),
                        com.reteclock.core.TimerMemory.originOf(run,
                                android.os.SystemClock.elapsedRealtime()),
                        com.reteclock.core.TimerMemory.pausedAtOf(run), startEpochMs);
            }
            TimerSoundService.sync(ClockActivity.this);
        }

        @Override
        public void runEnded(com.reteclock.core.TimerRun run, long startEpochMs, long elapsedMs) {
            logRun(ClockActivity.this, run, startEpochMs, elapsedMs);
        }

        @Override
        public void openTimerSettings() {
            Intent intent = new Intent(ClockActivity.this, TimerSettingsActivity.class);
            startActivity(intent);
        }

        @Override
        public void cue(Tones.Note[] pattern) {
            // A wake bell ringing on this screen has the right of way over the timer (F4); and the
            // service plays the cues, unless the platform would not start it (R145).
            if (bells.wakeActive() || TimerSoundService.plays()) {
                return;
            }
            if (sounds == null) {
                sounds = new TimerSounds(ClockActivity.this);
            }
            CueSound.cue(ClockActivity.this, sounds, pattern);
        }

        @Override
        public void sound(String name, Tones.Note[] fallback) {
            if (bells.wakeActive() || TimerSoundService.plays()) {
                return;
            }
            if (sounds == null) {
                sounds = new TimerSounds(ClockActivity.this);
            }
            CueSound.play(ClockActivity.this, cuePlayer, sounds, name, fallback);
        }

        @Override
        public void speak(String message) {
            if (message == null || message.isEmpty() || !CueSound.canSpeak(ClockActivity.this)
                    || bells.wakeActive() || TimerSoundService.plays()) {
                return;
            }
            if (voice == null) {
                voice = new TimerVoice(ClockActivity.this);
            }
            voice.say(message, android.os.SystemClock.elapsedRealtime(),
                    Settings.soundGain(ClockActivity.this,
                            com.reteclock.core.SoundLevels.TIMER_MESSAGES));
        }

        @Override
        public void flash() {
            flashScreen(3);
        }

        @Override
        public void choosePreset() {
            showPresetList();
        }

        @Override
        public void toggleSleep() {
            setAsleep(!sleepWatch.asleep());
        }
    };

    /**
     * The sleep button on its own square, laid over the clock.
     *
     * @param fromBottom place it {@code left} from the left and {@code safe} from the bottom
     *                   instead of at {@code top}
     */
    private void addSleepButton(int left, int top, int size, boolean fromBottom) {
        if (!Settings.sleepButton(this)) {
            return;
        }
        int chosenText = Settings.colorInForce(this, Settings.KEY_TEXT_COLOR);
        int chosenBackground = com.reteclock.core.ClockColors.opaque(
                Settings.colorInForce(this, Settings.KEY_BACKGROUND_COLOR));
        SleepButtonView button = new SleepButtonView(this,
                com.reteclock.core.ClockColors.resolveText(chosenText, chosenBackground),
                sleepWatch.asleep(), new SleepButtonView.Pressed() {
                    @Override
                    public void pressed() {
                        setAsleep(!sleepWatch.asleep());
                    }
                });
        FrameLayout.LayoutParams square = new FrameLayout.LayoutParams(size, size);
        square.leftMargin = left;
        if (fromBottom) {
            square.gravity = Gravity.LEFT | Gravity.BOTTOM;
            square.bottomMargin = left;
        } else {
            square.gravity = Gravity.LEFT | Gravity.TOP;
            square.topMargin = top;
        }
        root.addView(button, square);
    }

    /** Asleep or awake by hand, until the schedule's next edge (RFC-0014 D2). */
    private void setAsleep(boolean asleep) {
        Settings.setSleepPressed(this, asleep, System.currentTimeMillis());
        sleepWatch.reload();
        applySleep();
    }

    /**
     * Makes the screen agree with whether the clock is asleep: the background and the strip are
     * worked out again from the settings, and the brightness follows. Waking gives the phone its
     * own brightness back, whether it was sleep or a tap that had darkened it.
     */
    private void applySleep() {
        if (!sleepWatch.asleep()) {
            dimmed = false;
        }
        view.reloadOptions();
        layOutScreen();
        applyBrightness();
    }

    /**
     * Writes a run that has ended into the log, if a log is being kept and this ending is new.
     *
     * Shared by the clock and the screensaver because the rule is the same in both: a finished run
     * stays on the strip, and every view built afterwards notices it has finished, so the ending is
     * named — the preset, and when it began — and an ending already named is not written again.
     */
    static void logRun(android.content.Context context, com.reteclock.core.TimerRun run,
            long startEpochMs, long elapsedMs) {
        if (run == null || !Settings.timerLogKept(context)) {
            return;
        }
        String stamp = startEpochMs + "|" + com.reteclock.core.TimerMemory.identityOf(run.preset());
        if (Settings.runAlreadyLogged(context, stamp)) {
            return;
        }
        Settings.markRunLogged(context, stamp);
        TimerLog.write(context, run.preset(), startEpochMs, elapsedMs);
    }

    /** Three quick blinks of the whole screen: an interval has ended. */
    private void flashScreen(final int times) {
        if (flash == null || times <= 0) {
            return;
        }
        flash.setVisibility(View.VISIBLE);
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                flash.setVisibility(View.INVISIBLE);
                if (times > 1) {
                    handler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            flashScreen(times - 1);
                        }
                    }, 90L);
                }
            }
        }, 70L);
    }

    /** The hourglass: which preset should the controls start? */
    private void showPresetList() {
        final List<TimerPreset> presets = Settings.timerPresets(this);
        if (presets.isEmpty() || timer == null) {
            return;
        }
        // Putting the timer away — or bringing it back — is the first thing on the list, because
        // it is the one thing the hourglass can do that nothing else on the clock face can. When
        // the strip is already empty the item reads the other way round, so the same first line is
        // always the way out of whichever state you are in.
        final boolean wasHidden = Settings.timerHidden(this);
        final String[] names = new String[presets.size() + 1];
        names[0] = getString(wasHidden ? R.string.timer_unhide : R.string.timer_hide);
        for (int i = 0; i < presets.size(); i++) {
            names[i + 1] = presets.get(i).name + "   "
                    + com.reteclock.core.TimeReadout.of(presets.get(i).totalMs());
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle(R.string.timer_pick)
                .setItems(names, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        if (which == 0) {
                            // Showing again must not touch the run: a timer that is going comes
                            // back mid-count rather than starting over, which is the whole point
                            // of having hidden it rather than stopped it.
                            Settings.setTimerHidden(ClockActivity.this, !wasHidden);
                            layOutScreen();
                            return;
                        }
                        // Choosing a preset is also how the strip comes back: the hourglass is the
                        // way in and the way out, and there is nowhere else to look for it.
                        Settings.setTimerHidden(ClockActivity.this, false);
                        Settings.setTimerChosen(ClockActivity.this, which - 1);
                        layOutScreen();
                        if (timer != null) {
                            timer.setPreset(presets.get(which - 1));
                        }
                    }
                })
                .show();
    }

    /**
     * Says that a long press opens the settings, briefly.
     *
     * Not when the charger started the clock: that happens on a bedside stand, possibly in the
     * middle of the night, and a message nobody asked for has no business appearing there. And not
     * once the user has opened the settings, because then they know.
     */
    private void maybeHintAtSettings() {
        boolean startedByCharger =
                getIntent() != null && getIntent().getBooleanExtra(EXTRA_DOCK, false);
        // A safe run says so whatever started it: the user needs to know why their picture is gone
        // and where to go about it, and that outranks a quiet bedside.
        if (safeMode) {
            Toast.makeText(this, R.string.hint_safe_mode, Toast.LENGTH_LONG).show();
            return;
        }
        if (startedByCharger || Settings.hintSeen(this)) {
            return;
        }
        Toast.makeText(this, R.string.hint_touch, Toast.LENGTH_LONG).show();
    }

    /** Whether the screen is being held at {@link com.reteclock.core.ScreenDim#DIM}. */
    private boolean dimmed;

    /**
     * Dark, or the phone's own level again.
     *
     * A tap toggles; a key says which it wants, because a remote has a key for each way and being
     * asked to dim twice should leave the screen dim rather than bright.
     */
    private void setDim(boolean wanted) {
        dimmed = wanted;
        applyBrightness();
    }

    /**
     * The window's brightness: the sleep setting while asleep (unless it leaves brightness alone),
     * otherwise dark or the phone's own by the tap.
     */
    private void applyBrightness() {
        WindowManager.LayoutParams params = getWindow().getAttributes();
        int sleeping = Settings.sleepBrightness(this);
        if (sleepWatch.asleep() && sleeping != com.reteclock.core.SleepMode.BRIGHTNESS_UNCHANGED
                && !dimmed) {
            params.screenBrightness = com.reteclock.core.SleepMode.windowBrightness(sleeping);
        } else {
            params.screenBrightness = com.reteclock.core.ScreenDim.brightness(dimmed);
        }
        getWindow().setAttributes(params);
    }

    /**
     * The Menu key opens the settings (issue #40, R85).
     *
     * A phone that still has the key carries the label this clock's bare face cannot draw, and it
     * is the first thing somebody looking for the settings presses. {@link KeyRoute} names the one
     * key that is taken; everything else — Back above all — reaches the platform untouched, which
     * is what lets the clock be left.
     */
    @Override
    public boolean onKeyDown(int keyCode, android.view.KeyEvent event) {
        // A held centre key has to be seen as held: the platform sets the flag on the repeat, and
        // asking for it is what tells a press apart from a hold without a timer of our own.
        if (event != null && (keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER
                || keyCode == android.view.KeyEvent.KEYCODE_ENTER)) {
            event.startTracking();
        }
        // The user's own timer keys come first (issue #63): a key they chose means what they chose.
        if (timer != null) {
            int own = timerKeys().route(keyCode, event == null ? 0 : event.getRepeatCount(),
                    timerRunning());
            if (own == com.reteclock.core.TimerKeys.SWALLOW) {
                return true;
            }
            if (own != com.reteclock.core.KeyRoute.NOTHING) {
                return obey(own);
            }
        }
        boolean held = event != null && event.isLongPress();
        return obey(com.reteclock.core.KeyRoute.onClock(keyCode, held, timerRunning()))
                || super.onKeyDown(keyCode, event);
    }

    /**
     * The user's own timer keys, before anything on the screen sees them (issue #64).
     *
     * A key reaches {@link #onKeyDown} only if the view holding the focus passes it on, and a
     * focused button takes the keys that press it — Enter, and from Android 5 Space as well — so a
     * timer key chosen from those two clicked the sleep button or a timer control instead, on a
     * phone driven from a keyboard. A chosen key is the user's statement of what it means, so it is
     * answered here first, down and up alike; every other key goes the way it always went.
     */
    @Override
    public boolean dispatchKeyEvent(android.view.KeyEvent event) {
        if (event != null && timer != null && timerKeys().takes(event.getKeyCode())) {
            if (event.getAction() == android.view.KeyEvent.ACTION_DOWN) {
                onKeyDown(event.getKeyCode(), event);
            } else if (event.getAction() == android.view.KeyEvent.ACTION_UP) {
                onKeyUp(event.getKeyCode(), event);
            }
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    /** Read on each press rather than kept: the settings page is where it changes. */
    private com.reteclock.core.TimerKeys timerKeys() {
        return Settings.timerKeys(this);
    }

    /** Whether the strip is counting just now — the question the centre key's answer turns on. */
    private boolean timerRunning() {
        return timer != null && timer.isRunning();
    }

    /**
     * Does what the rule said, and says whether it did anything.
     *
     * Every one of these is something the face already does with a finger; nothing here is a second
     * way of working, only a second way of asking. See {@link com.reteclock.core.KeyRoute}.
     */
    private boolean obey(int route) {
        if (route == com.reteclock.core.KeyRoute.SETTINGS) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        if (route == com.reteclock.core.KeyRoute.MENU) {
            ClockMenu.show(this);
            return true;
        }
        if (route == com.reteclock.core.KeyRoute.UNDIM && sleepWatch.asleep()) {
            // The key that brightens is the tap's twin, and a tap wakes a sleeping clock.
            setAsleep(false);
            return true;
        }
        if (route == com.reteclock.core.KeyRoute.DIM || route == com.reteclock.core.KeyRoute.UNDIM) {
            setDim(route == com.reteclock.core.KeyRoute.DIM);
            return true;
        }
        if (timer == null) {
            // The timer is switched off, so its keys are nobody's: they go to the platform, where
            // a media key at least reaches whatever is playing.
            return false;
        }
        if (route == com.reteclock.core.KeyRoute.TIMER_START
                || route == com.reteclock.core.KeyRoute.TIMER_PAUSE) {
            timer.toggle();
            return true;
        }
        if (route == com.reteclock.core.KeyRoute.TIMER_STOP) {
            timer.stop();
            return true;
        }
        return false;
    }

    /**
     * And the release with it: the platform opens its own (empty) options panel on the Menu key's
     * way up, and a press that has already opened the settings must not also leave a panel behind.
     */
    @Override
    public boolean onKeyUp(int keyCode, android.view.KeyEvent event) {
        if (com.reteclock.core.KeyRoute.onClock(keyCode) == com.reteclock.core.KeyRoute.SETTINGS) {
            return true;
        }
        // A chosen timer key was answered on the way down; its release is not the platform's
        // either (a volume key would otherwise click, a page key scroll whatever has the focus).
        if (timer != null && timerKeys().takes(keyCode)) {
            return true;
        }
        // The centre key was answered on the way down; letting its release through would have the
        // platform click whatever happens to hold the focus.
        if (keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER
                || keyCode == android.view.KeyEvent.KEYCODE_ENTER) {
            return true;
        }
        return super.onKeyUp(keyCode, event);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemBars();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // The way up may have been changed on the settings page this is coming back from.
        applyScreenTurn();
        // The user may have just changed the options in the settings screen — including whether
        // the timer is on at all, which changes what is on screen.
        view.reloadOptions();
        // The bells may have been edited in the meantime, and whatever fell while they were being
        // edited is not rung on the way back.
        bells.reload();
        WakeBells.setHost(wakeHost);
        slideWatch.reload();
        sleepWatch.reload();
        applyStayUnlocked();
        layOutScreen();
        applyBrightness();
        view.start();
        hourLooked = com.reteclock.core.HourChime.NEVER;
        // The service plays the cues (R145); the strip draws. The run is the one written down when
        // the notification has paused, resumed or stopped it meanwhile, and the strip is told at
        // once if that happens while it shows.
        if (timer != null) {
            if (TimerSoundService.takeChanged()) {
                timer.handOver(storedRun(), Settings.runStarted(this));
            } else {
                timer.resumeDrawing();
            }
        }
        TimerSoundService.setOnChanged(takeUpChangedRun);
        TimerSoundService.sync(this);
        // The mark this run leaves if it never comes back.
        Settings.setRunUnfinished(this, true);
        handler.removeCallbacks(reportHealthy);
        handler.postDelayed(reportHealthy, com.reteclock.core.SafeStart.HEALTHY_MS);
    }

    @Override void webSettingsChanged() {
        if (view == null) return;
        applyScreenTurn();
        view.reloadOptions();
        if (bells != null) bells.reload();
        if (slideWatch != null) slideWatch.reload();
        if (sleepWatch != null) sleepWatch.reload();
        applyStayUnlocked();
        layOutScreen();
        applyBrightness();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }

    @Override
    protected void onPause() {
        view.stop();
        WakeBells.clearHost(wakeHost);
        dismissBellCard();
        if (wakeCard != null && wakeCard.isShowing()) {
            wakeCard.dismiss();
        }
        wakeCard = null;
        bells.stop();
        cuePlayer.stopNow();
        if (timer != null) {
            timer.pauseDrawing();
        }
        TimerSoundService.setOnChanged(null);
        if (voice != null) {
            voice.release();
            voice = null;
        }
        // Being put aside is proof the clock was answering, so the mark comes off here too — the
        // long press into the settings is exactly the case a hung clock never reaches.
        handler.removeCallbacks(reportHealthy);
        Settings.setRunUnfinished(this, false);
        super.onPause();
    }


    /**
     * Hides the status and navigation bars where the platform supports it.
     *
     * The flag constants are compile-time integers, so referring to them costs nothing on
     * platforms that do not know them; the runtime check keeps the call itself safe.
     */
    private void hideSystemBars() {
        if (Build.VERSION.SDK_INT >= 19) {
            view.setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        } else if (Build.VERSION.SDK_INT >= 14) {
            view.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LOW_PROFILE);
        }
    }
}
