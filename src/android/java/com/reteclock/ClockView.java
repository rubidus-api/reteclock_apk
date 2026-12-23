package com.reteclock;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.SystemClock;
import android.view.View;

import com.reteclock.core.BurnInShift;
import com.reteclock.core.ClockLayout;
import com.reteclock.core.layout.ClockFace;
import com.reteclock.core.MonthGrid;
import com.reteclock.core.OledCare;
import com.reteclock.core.ClockOptions;
import com.reteclock.core.ClockText;
import com.reteclock.core.ColonBlink;
import com.reteclock.core.FramePacer;
import com.reteclock.core.ImageFit;
import com.reteclock.core.SafeStart;
import com.reteclock.core.Slideshow;

/**
 * The clock face. Draws itself with a Canvas, so it needs no layout XML and no support library.
 *
 * Only framework APIs available since API 1 are used here, which keeps the view working from
 * Android 2.3 up to current releases.
 */
public class ClockView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint imagePaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    /** Its own paint, because the fade sets an alpha that must never touch anything else. */
    private final Paint fadePaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Handler handler = new Handler();
    // Reused every frame: Dalvik collects garbage on the UI thread, so the draw path allocates nothing.
    private final Paint.FontMetrics fontMetrics = new Paint.FontMetrics();

    /** How often an animated background redraws. GIFs rarely carry more frames than this. */
    private static final long ANIMATION_FRAME_MS = 40L;

    /** For the few lines this class says out loud; `adb logcat -s reteclock` is the whole story. */
    private static final String LOG = "reteclock";

    private static final Typeface SYSTEM_REGULAR = Typeface.create("sans-serif-light", Typeface.NORMAL);
    private static final Typeface SYSTEM_BOLD = Typeface.create("sans-serif", Typeface.BOLD);
    /** OLED care's face: the thinnest the system has (API 16+; older systems give their default). */
    private static final Typeface SYSTEM_THIN = Typeface.create("sans-serif-thin", Typeface.NORMAL);
    /** How far italic leans. Synthesised, because a user font has one weight and one slant. */
    private static final float ITALIC_SKEW = -0.25f;

    /** One font per field, null where the system face is wanted. Indexed by role. */
    private final java.util.Map<String, Typeface> userFonts = new java.util.HashMap<String, Typeface>();
    /** Decorations per field, alongside the fonts. Empty means the field carries none. */
    private final java.util.Set<String> boldRoles = new java.util.HashSet<String>();
    private final java.util.Set<String> italicRoles = new java.util.HashSet<String>();
    private final java.util.Set<String> underlineRoles = new java.util.HashSet<String>();
    private final java.util.Set<String> outlineRoles = new java.util.HashSet<String>();
    /**
     * The day the slide order was worked out for.
     *
     * A shuffled order is shuffled by the day, and the longest hold is a day, so both of them need
     * the list rebuilt when the date turns. Nothing else does: the pool has not changed, only what
     * the order of it should be this morning.
     */
    private int slidesDay;
    /** Whether the clock wanders to spare the panel; off leaves it dead centre. */
    private boolean burnInShift = true;
    /** Whether the role last given to applyStyle asked for an outline. */
    private boolean outlineNow;
    /** The outline's own brush; the text's paint keeps its fill and its shader. */
    private final Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    /**
     * Whether Android's high-contrast text is on, in which case the clock is drawn as shapes.
     *
     * See {@link HighContrastText}: while it is on the platform outlines every string itself and
     * throws away the paint's shader, so a picture used to fill the writing never appears and the
     * clock looks outlined whatever this app was asked for. Glyphs handed over as a path are not
     * text as far as that feature is concerned, and come out as they were meant to.
     */
    private boolean highContrast;
    /**
     * Whether the colon between the hour and the minute blinks once a second (issue #32).
     *
     * A drawing habit rather than a layout value, so it is read here and never reaches
     * {@link ClockOptions}: the line is measured and placed with its colon whatever the blink is
     * doing, and only the painting of that one character changes. Nothing moves.
     */
    private boolean blinkColon;
    /** OLED care in force: thin face, fixed dim colour, the fade around each minute. */
    private boolean oledCare;
    /** Whether the layout on screen has a colon at all — a tall clock stacks its lines and has none. */
    private boolean layoutHasColon;
    private final ClockFacePainter facePainter = new ClockFacePainter();
    private final ClockFace.Flip flip = new ClockFace.Flip();
    /** The glyphs of one string, reused: one path object rather than one per draw. */
    private final android.graphics.Path glyphPath = new android.graphics.Path();

    /**
     * The picture the background show was on when the settings were last re-read, and the moment
     * it began — so a rebuilt screen carries the show on instead of starting it again (issue #53).
     * Null when there is nothing to carry.
     */
    private String keptSlideName;
    private long keptSlideStartMs;
    private long keptSlideDurationMs;
    /** The same for the show that fills the writing. */
    private String keptTextName;
    private long keptTextStartMs;
    private long keptTextDurationMs;

    /** The background slideshow's files, in name order; empty for the plain black clock. */
    private final java.util.List<java.io.File> slides = new java.util.ArrayList<java.io.File>();
    /** The timing of the show, or null until the first draw begins it. */
    private Slideshow slideshow;
    /**
     * The slide on screen while it animates; a still is pre-rendered into {@link #slideBitmap}
     * instead and its decode is let go, so at rest only one screen-sized bitmap is held.
     */
    private BackgroundImage slide;
    /** A still slide, already fitted to the screen: drawing it is one unscaled blit. */
    private Bitmap slideBitmap;
    /**
     * How long the slide on screen is up for, kept so a show of one image can start it again
     * without reading and decoding the same file every time round.
     */
    private long slideDurationMs;
    /** Whether the current slide decoded to something drawable. */
    private boolean slideVisible;
    /** How long a still slide holds, from the settings. */
    private long stillMs;
    /** An {@link ImageFit} mode, read with the backgrounds. */
    private int backgroundFit;

    /** How long one background cross-fades into the next. */
    private static final long FADE_MS = 500L;
    /** The outgoing image, captured at the moment of the change, drawn over the new one thinning. */
    private Bitmap snapshot;
    private boolean fadeEnabled;
    /** When the running fade began; any time at least FADE_MS ago means no fade is running. */
    private long fadeStart = Long.MIN_VALUE / 2L;

    /** The text-fill show's files, in pool order; empty for plain white text. */
    private final java.util.List<java.io.File> textSlides = new java.util.ArrayList<java.io.File>();
    /** The timing of the text-fill show, or null until the first draw begins it. */
    private Slideshow textShow;
    /** The image the glyphs are filled with right now, or null for plain white text. */
    private BackgroundImage foreground;
    /** What the text paint actually samples: the still itself, or the animation's current frame. */
    private BitmapShader foregroundShader;
    /** The offscreen frame an animated foreground is rendered into, at the movie's own size. */
    private Bitmap foregroundFrame;
    private Canvas foregroundFrameCanvas;
    private final Matrix foregroundMatrix = new Matrix();
    /** The size the shader's matrix was computed for, so a rotation recomputes it. */
    private int foregroundForW;
    private int foregroundForH;

    /** What the glyphs are painted in when no image fills them; never equal to the background. */
    private int textColor = com.reteclock.core.ClockColors.DEFAULT_TEXT;
    /** What shows where no image does: the empty clock, letterbox bars, the fade's floor. */
    private int backgroundColor = com.reteclock.core.ClockColors.DEFAULT_BACKGROUND;
    /** Whether this clock's window can show the wallpaper — the clock's, not the screensaver's. */
    private boolean wallpaperAllowed;

    /** Said by the clock, whose window can show the phone's wallpaper (issue #65). */
    void allowWallpaper(boolean allowed) {
        wallpaperAllowed = allowed;
    }

    private ClockOptions options;
    private ClockLayout layout;
    /**
     * Sizes and cell positions, worked out when the fonts, options or screen change.
     *
     * Never rebuilt while drawing: the whole point is that no measurement depends on the time, so
     * the clock neither resizes nor slides as the digits change.
     */
    private ClockLayout.Plan plan;
    private boolean running;

    /**
     * A run that leaves the imported images and fonts alone, because the run before this one never
     * became healthy. Set by whoever creates the view; see {@link SafeStart}.
     */
    private final boolean safeMode;
    /** When this run of the clock began, for the grace period the images wait out. */
    private long startedAtMs = Long.MIN_VALUE / 2L;
    /** What the moving pictures are costing, and therefore how often to ask for the next frame. */
    private final FramePacer pacer = new FramePacer();
    /**
     * Whether the animations have been given up on for this run — only when even the slowest pace
     * cannot be met. The pictures stay, frozen at the frame they reached; what stops is the
     * redrawing. Short of that, a costly picture is slowed down rather than stopped.
     */
    private boolean heavy;
    /** Whether the text fill has a frame yet, and which moment it holds if it was frozen. */
    private boolean foregroundDrawn;
    private long lastForegroundMs;
    /** The bitmap the shader was made over, so a new picture gets a new shader. */
    private Bitmap foregroundShaderSource;
    /**
     * How much of the view the timer's strip covers, on the left in landscape and at the top in
     * portrait.
     *
     * The clock draws its background across the whole view — so a picture runs behind the strip and
     * the screen is one image rather than two — and lays its text out inside what is left. Keeping
     * these apart is the whole trick: the picture does not care about the strip, and the digits
     * must not sit under it.
     */
    private int insetLeft;
    private int insetTop;
    /**
     * And the far edges, for a strip that is not on the left or the top.
     *
     * The timer used to be on the left when the phone lay down and on the top when it stood up, and
     * two numbers said all there was to say. A drawn layout may put it on any of the four
     * (RFC-0005, D9), so the clock has to be able to be told about the other two as well.
     */
    private int insetRight;
    private int insetBottom;

    /** The sayings, read once from the app's own resources, and which one is showing. */
    private java.util.List<com.reteclock.core.Quotes.Saying> sayings;
    private int sayingAt = -1;
    /** The day it was chosen for. */
    private long sayingDay;
    private final android.graphics.RectF quoteArea = new android.graphics.RectF();

    /** How many months away from this one the calendar is being looked at. */
    private int monthOffset;
    /** The day the week is taken to begin on — 0 Sunday, 1 Monday, 6 Saturday — and how the
     * month is written. */
    private int weekStart;
    /** Where the clock's local time comes from, and the rule that shifts it in summer. */
    private int timeSource = Settings.TIME_SOURCE_PHONE;
    private int standardOffset;
    private com.reteclock.core.SummerTime summerRule;
    private int headerStyle = MonthGrid.HEADER_NAME;
    /** Where the paging arrows last were, so a touch can be tested against them. */
    private final android.graphics.RectF backArrow = new android.graphics.RectF();
    private final android.graphics.RectF forwardArrow = new android.graphics.RectF();

    /** The frame of the background animation drawn last, so freezing it keeps that frame. */
    private long lastFrameMs;
    /** The screen this device's prepared files were baked for; one pack serves both orientations. */
    private int preparedEdge;

    /** Told each time the clock reaches a new second, for whoever else counts in seconds. */
    public interface OnSecond {
        void second(long nowMs);
    }

    /**
     * Who else wants the tick.
     *
     * The clock already wakes once a second and knows when the next one is; anything else that
     * needs the same rhythm — the bells — rides on it rather than starting a timer of its own,
     * which on these phones is a second wake-up per second for no more information.
     */
    private OnSecond onSecond;

    public void setOnSecond(OnSecond listener) {
        onSecond = listener;
    }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!running) {
                return;
            }
            if (onSecond != null) {
                onSecond.second(System.currentTimeMillis());
            }
            invalidate();
            // A moving image or a running fade needs frames; a still clock needs one redraw per
            // second. The once-a-second tick also advances the slideshow, to within a second —
            // close enough for slides that hold for many.
            long now = System.currentTimeMillis();
            long delay = fastFrames(SystemClock.elapsedRealtime())
                    ? pacer.delayMs()
                    : blinkColon && layoutHasColon
                            // Twice a second while the colon blinks, and only then: a tall clock
                            // has no colon, so it keeps the one redraw a second it always had.
                            ? ColonBlink.millisToNextChange(now)
                            : ClockText.millisToNextSecond(now);
            if (oledCare && !OledCare.fading(now)) {
                // The fade begins on time, not up to a second late. During it the frame pacer
                // above sets the rhythm; asking here then would answer zero and spin.
                delay = Math.min(delay, Math.max(1L, OledCare.millisToNextFade(now)));
            }
            handler.postDelayed(this, delay);
        }
    };

    public ClockView(Context context) {
        this(context, false);
    }

    /**
     * A view that, in safe mode, draws the clock and nothing else: no background pictures, no image
     * inside the glyphs, no imported font. That is the state the settings can always be reached
     * from, and it is what the next start uses when the last one never became healthy.
     */
    public ClockView(Context context, boolean safeMode) {
        super(context);
        this.safeMode = safeMode;
        options = Settings.options(context);
        loadCalendar(context);
        loadTypeface(context);
        loadImages(context);
        loadColors(context);
        // Parts are positioned by their left edge, since a line can be several of them.
        paint.setTextAlign(Paint.Align.LEFT);
    }

    /** How the calendar is to be read: which day leads the week, and how the month is written. */
    private void loadCalendar(Context context) {
        burnInShift = Settings.burnInShiftInForce(context);
        weekStart = Settings.calendarWeekStart(context);
        timeSource = Settings.timeSource(context);
        standardOffset = Settings.utcOffsetMinutes(context);
        summerRule = Settings.summerTimeRule(context);
        headerStyle = Settings.calendarHeaderStyle(context);
        monthOffset = 0;
    }

    /**
     * Reads the two colours. The settings screen refuses an equal pair; ClockColors is the second
     * line of defence, flipping the text to whatever stays visible.
     */
    private void loadColors(Context context) {
        backgroundColor = com.reteclock.core.ClockColors.opaque(
                Settings.colorInForce(context, Settings.KEY_BACKGROUND_COLOR));
        textColor = com.reteclock.core.ClockColors.resolveText(
                Settings.colorInForce(context, Settings.KEY_TEXT_COLOR), backgroundColor);
        // Over the phone's wallpaper the clock has no ground of its own (issue #65); the colour is
        // still what the text is kept readable against.
        boolean landscape = context.getResources().getConfiguration().orientation
                == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        setBackgroundColor(!safeMode && wallpaperAllowed
                && Settings.wallpaperInForce(context, landscape)
                ? android.graphics.Color.TRANSPARENT : backgroundColor);
        paint.setColor(textColor);
    }

    /** Re-reads the options, e.g. after the user comes back from the settings screen. */
    public void reloadOptions() {
        options = Settings.options(getContext());
        highContrast = HighContrastText.isOn(getContext());
        blinkColon = Settings.blinkColonInForce(getContext());
        loadCalendar(getContext());
        loadTypeface(getContext());
        loadImages(getContext());
        loadColors(getContext());
        layout = null;
        plan = null;
        invalidate();
    }

    /**
     * Reads the background slideshow's file list and the text-fill image.
     *
     * Slides are decoded one at a time as the show reaches them, not all up front — ten camera
     * photos would not fit an old device's heap together. The show itself starts on the first
     * draw, which is the first moment there is a frame time to start it at.
     */
    private void loadImages(Context context) {
        rememberWhereTheShowsAre();
        preparedEdge = PreparedImages.screenEdge(context);
        releaseSlide();
        releaseForeground();
        slides.clear();
        textSlides.clear();
        if (!safeMode) {
            // Which way up decides which layout is chosen, and the chosen layout may carry its own
            // pictures — see Settings.backgroundFiles and RFC-0010.
            boolean landscape = context.getResources().getConfiguration().orientation
                    == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
            slides.addAll(Settings.backgroundFiles(context, landscape));
            textSlides.addAll(Settings.textFiles(context, landscape));
        }
        slidesDay = Settings.today(context);
        stillMs = Settings.backgroundStillSeconds(context) * 1000L;
        backgroundFit = Settings.backgroundFit(context);
        fadeEnabled = Settings.backgroundFade(context);
        slideshow = null;
        slideBitmap = null;
        slideVisible = false;
        snapshot = null;
        fadeStart = Long.MIN_VALUE / 2L;

        textShow = null;
        foreground = null;
        dropForegroundShader();
        updateLayerType();
    }

    /**
     * Keeps the picture each show is on, and when it began, across a reload (issue #53).
     *
     * A show that is not running yet keeps whatever was remembered before: with layout slides
     * playing, a slide that shows no background empties the list for a while, and the picture the
     * clock was on should still be waiting when a slide with a background comes round again.
     */
    private void rememberWhereTheShowsAre() {
        if (slideshow != null && slideshow.index() < slides.size()) {
            keptSlideName = slides.get(slideshow.index()).getName();
            keptSlideStartMs = slideshow.startedAtMs();
            keptSlideDurationMs = slideshow.durationMs();
        }
        if (textShow != null && textShow.index() < textSlides.size()) {
            keptTextName = textSlides.get(textShow.index()).getName();
            keptTextStartMs = textShow.startedAtMs();
            keptTextDurationMs = textShow.durationMs();
        }
    }

    /** Where a remembered picture sits in a list of files now, or -1 when it is not among them. */
    private static int indexOf(java.util.List<java.io.File> files, String name) {
        if (name == null) {
            return -1;
        }
        for (int i = 0; i < files.size(); i++) {
            if (name.equals(files.get(i).getName())) {
                return i;
            }
        }
        return -1;
    }

    /** Lets go of the text-fill image, closing whatever file it had open. */
    private void releaseForeground() {
        if (foreground != null) {
            foreground.release();
            foreground = null;
        }
    }

    /** Forgets everything derived from the current text-fill image. */
    private void dropForegroundShader() {
        foregroundShader = null;
        foregroundShaderSource = null;
        foregroundFrame = null;
        foregroundFrameCanvas = null;
        foregroundDrawn = false;
        foregroundForW = 0;
        foregroundForH = 0;
    }

    /**
     * Whether anything on screen is still being redrawn as an animation, which is what asks for
     * frames in milliseconds. Once the animations have been stood down nothing is: the pictures
     * are there, they simply do not move, and the clock goes back to one redraw a second.
     */
    private boolean animating() {
        return !heavy && ((slide != null && slide.animated())
                || (foreground != null && foreground.animated()));
    }

    /**
     * Whether the drawing still needs a software canvas.
     *
     * Hardly ever, now. Both the background and the text fill render their frames into small
     * offscreen bitmaps that are then blitted or sampled, so the view stays hardware-drawn; only a
     * live Movie that could not get a buffer has to draw itself onto the canvas, which a Movie can
     * only do in software.
     *
     * The text fill used to hold the whole view on a software layer to be sure its shader re-read
     * the bitmap it samples. That cost every pixel of the screen, every frame, on the processor —
     * on a tablet it was the single most expensive thing the app did. The shader now samples a
     * bitmap whose contents change, which Android tracks by generation id and re-uploads; the
     * screenshots on API 19 show the fill moving without the layer.
     */
    private boolean needsSoftwareLayer() {
        // The text fill is never a reason: whatever draws it is handed a canvas over a bitmap of
        // ours, which a Movie is perfectly happy with. Only a background Movie left without a
        // buffer ends up drawing onto the screen's own canvas, and only that needs the layer.
        return slide != null && slide.needsSoftwareCanvas();
    }

    /** Whether a cross-fade is mid-flight. */
    private boolean fading(long nowMs) {
        return nowMs - fadeStart < FADE_MS;
    }

    /** Whether the next frame is wanted in milliseconds rather than at the next second. */
    private boolean fastFrames(long nowMs) {
        return animating() || fading(nowMs)
                || (oledCare && OledCare.fading(System.currentTimeMillis()));
    }

    /**
     * Movie can only draw on a software canvas, so an animated image puts the view on a software
     * layer; anything else takes the layer away again. The software layer also keeps the animated
     * text shader honest: it samples a bitmap redrawn every frame, which a hardware texture cache
     * would be free to ignore. setLayerType arrived in API 11 — on API 9 and 10 there is no
     * hardware acceleration to switch off. Re-checked at every slide change, since one slide can
     * move and the next not.
     */
    private void updateLayerType() {
        if (android.os.Build.VERSION.SDK_INT >= 11) {
            int wanted = needsSoftwareLayer() ? LAYER_TYPE_SOFTWARE : LAYER_TYPE_NONE;
            if (getLayerType() != wanted) {
                setLayerType(wanted, null);
            }
        }
    }

    /** Starts the once-per-second redraw. */
    public void start() {
        if (running) {
            return;
        }
        flip.reset();
        running = true;
        // The grace period runs from here, so coming back from the settings always buys another
        // window in which the clock is certain to answer a long press.
        startedAtMs = SystemClock.elapsedRealtime();
        handler.post(tick);
    }

    /** Stops redrawing so a background clock costs nothing, and closes what it had open. */
    public void stop() {
        running = false;
        handler.removeCallbacks(tick);
        // A paused clock has no business holding a file open. Coming back re-reads the settings
        // and opens whatever the show needs again.
        releaseSlide();
        releaseForeground();
        dropForegroundShader();
        slideshow = null;
        textShow = null;
        slideVisible = false;
        // Two screenfuls, for as long as a clock behind another page lives (RFC-0020, finding 5).
        slideBitmap = null;
        snapshot = null;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        rebuild(w, h);
    }


    /**
     * A month, drawn in the space the layout set aside for it.
     *
     * Eight rows: the year and month with an arrow at each end, the seven weekday headings, then
     * six weeks — always six, so paging through the months does not make the grid breathe. It is
     * drawn with the clock's own paint, which is what makes it obey the text colour and, when one
     * is set, the picture filling the digits: the calendar is the clock's writing, not a widget
     * sitting on top of it.
     */
    private void drawCalendar(Canvas canvas, float[] rect) {
        float left = rect[0];
        float top = rect[1];
        float width = rect[2];
        float height = rect[3];
        if (width <= 0f || height <= 0f) {
            return;
        }

        int rows = MonthGrid.ROWS + 2;
        float cellWidth = width / MonthGrid.COLUMNS;
        float rowHeight = height / rows;
        float size = Math.min(rowHeight * 0.66f, cellWidth * 0.52f);

        MonthGrid grid = monthShown();
        applyStyle(ClockLayout.ROLE_CALENDAR_TITLE, size);
        paint.setTextAlign(Paint.Align.CENTER);

        // The header: the month between two arrows, each given a whole column to be touched in.
        // A renamed month can be far longer than "Aug", so the title gives up size to stay between
        // the arrows rather than running out past them (the weekday headings below do the same).
        String header = grid.header(headerStyle);
        float titleRoom = width - 2f * cellWidth;
        float titleWidth = paint.measureText(header);
        if (titleWidth > titleRoom && titleRoom > 0) {
            applyStyle(ClockLayout.ROLE_CALENDAR_TITLE, size * titleRoom / titleWidth);
            paint.setTextAlign(Paint.Align.CENTER);
        }
        float headerBase = top + rowHeight / 2f - (paint.ascent() + paint.descent()) / 2f;
        write(canvas, header, left + width / 2f, headerBase);
        applyStyle(ClockLayout.ROLE_CALENDAR_TITLE, size);
        paint.setTextAlign(Paint.Align.CENTER);
        write(canvas, "<", left + cellWidth / 2f, headerBase);
        write(canvas, ">", left + width - cellWidth / 2f, headerBase);
        backArrow.set(left, top, left + cellWidth, top + rowHeight);
        forwardArrow.set(left + width - cellWidth, top, left + width, top + rowHeight);

        // The headings are words where the days are one or two digits, so at the grid's own size
        // "Sun Mon Tue" runs together into one lump. They are measured and shrunk until the widest
        // of them clears its column with air on both sides — the columns themselves never move, so
        // the grid stays a grid.
        applyStyle(ClockLayout.ROLE_CALENDAR_WEEKDAY, size);
        paint.setTextAlign(Paint.Align.CENTER);
        String[] names = grid.weekdayNames();
        float widest = 0f;
        for (String name : names) {
            widest = Math.max(widest, paint.measureText(name));
        }
        float room = cellWidth * 0.84f;
        float nameSize = widest > room ? size * (room / widest) : size;
        applyStyle(ClockLayout.ROLE_CALENDAR_WEEKDAY, nameSize);
        paint.setTextAlign(Paint.Align.CENTER);
        float namesBase = top + rowHeight * 1.5f - (paint.ascent() + paint.descent()) / 2f;
        for (int column = 0; column < MonthGrid.COLUMNS; column++) {
            write(canvas, names[column], left + cellWidth * (column + 0.5f), namesBase);
        }
        applyStyle(ClockLayout.ROLE_CALENDAR_DAY, size);
        paint.setTextAlign(Paint.Align.CENTER);

        boolean showsCellDates = options.gregorianBadge
                && grid.system() != com.reteclock.core.Calendars.GREGORIAN;

        // Today, as a day number rather than a year and a month: the grid may be drawing any of
        // sixteen calendars, and a day number is the one thing they all agree about.
        int todayJdn = todayJdn();
        boolean thisMonth = grid.holdsDay(todayJdn);
        int todayDay = todayJdn - grid.firstJdn() + 1;
        for (int row = 0; row < MonthGrid.ROWS; row++) {
            float base = top + rowHeight * (row + 2.5f) - (paint.ascent() + paint.descent()) / 2f;
            for (int column = 0; column < MonthGrid.COLUMNS; column++) {
                int day = grid.dayAt(row, column);
                if (day == 0) {
                    continue;
                }
                boolean today = thisMonth && day == todayDay;
                applyStyle(ClockLayout.ROLE_CALENDAR_DAY, size);
                paint.setTextAlign(Paint.Align.CENTER);
                float centreX = left + cellWidth * (column + 0.5f);

                if (!today) {
                    write(canvas, String.valueOf(day), centreX, base);
                    continue;
                }
                // Today is knocked out of a filled box rather than underlined: the numerals are
                // cut clean through the colour, so whatever is behind the clock — a picture, a
                // GIF — shows through the digits themselves. On a layer of its own, because
                // clearing pixels needs somewhere to clear them from.
                float boxHalfW = Math.min(cellWidth, rowHeight) * 0.46f;
                // With the Gregorian dates in the corners, today's box gives up the bottom of its
                // square so the badge under it has somewhere to be. White on white is not a subtle
                // bug: the badge simply vanished on the one day of the month anybody looks at.
                float boxHalfH = rowHeight * (showsCellDates ? 0.34f : 0.44f);
                float centreY = top + rowHeight * (row + 2.5f);
                android.graphics.RectF box = new android.graphics.RectF(
                        centreX - boxHalfW, centreY - boxHalfH,
                        centreX + boxHalfW, centreY + boxHalfH);
                int layer = canvas.saveLayer(box.left - 2f, box.top - 2f,
                        box.right + 2f, box.bottom + 2f, null, Canvas.ALL_SAVE_FLAG);
                android.graphics.Paint fill =
                        new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
                fill.setColor(textColor);
                canvas.drawRoundRect(box, boxHalfH * 0.35f, boxHalfH * 0.35f, fill);
                android.graphics.Xfermode was = paint.getXfermode();
                paint.setXfermode(new android.graphics.PorterDuffXfermode(
                        android.graphics.PorterDuff.Mode.CLEAR));
                if (highContrast) {
                    // The same reason as everywhere else: with high-contrast text on, the platform
                    // would draw its own outline into the hole this is cutting.
                    glyphPath.reset();
                    Paint.Align align = paint.getTextAlign();
                    paint.setTextAlign(Paint.Align.LEFT);
                    String number = String.valueOf(day);
                    paint.getTextPath(number, 0, number.length(),
                            centreX - paint.measureText(number) / 2f, base, glyphPath);
                    paint.setTextAlign(align);
                    canvas.drawPath(glyphPath, paint);
                } else {
                    canvas.drawText(String.valueOf(day), centreX, base, paint);
                }
                paint.setXfermode(was);
                canvas.restoreToCount(layer);
            }
        }
        // The Gregorian date of every square, small, in its lower left — the same option that puts
        // it under the big date (RFC-0003, D14). A month grid in another calendar is where somebody
        // most wants the translation: it answers "and which day of my own month is that" for the
        // whole month at once rather than only for today.
        //
        // In a pass of its own, after the numerals, because today is drawn as a filled box and a
        // badge painted before it disappears underneath — which is exactly what happened the first
        // time this was tried.
        if (showsCellDates) {
            for (int row = 0; row < MonthGrid.ROWS; row++) {
                for (int column = 0; column < MonthGrid.COLUMNS; column++) {
                    int day = grid.dayAt(row, column);
                    if (day == 0) {
                        continue;
                    }
                    drawCellDate(canvas, grid.firstJdn() + day - 1,
                            left + cellWidth * column, top + rowHeight * (row + 3f), size);
                }
            }
        }
        paint.setTextAlign(Paint.Align.LEFT);
    }

    /**
     * The day's saying, in the strip along the bottom.
     *
     * Up to three lines, sized so that they fill the strip; the words and the name are one string,
     * so a short saying by somebody with a long name breaks where it has to rather than by a rule
     * about which half matters. Drawn with the clock's paint in the saying's own font, so it takes
     * the text colour and the picture filling the digits like every other line.
     */
    private void drawSaying(Canvas canvas, float[] rect) {
        if (sayings == null) {
            loadSayings();
        }
        if (sayings.isEmpty()) {
            return;
        }
        // One a day, on a clock that is never left too (R57). One asked for by touch stays until the
        // day changes.
        long day = today();
        if (sayingAt < 0 || day != sayingDay) {
            sayingAt = com.reteclock.core.Quotes.forDay(day, sayings.size());
            sayingDay = day;
        }
        String text = sayings.get(sayingAt).toString();

        float left = rect[0];
        float top = rect[1];
        float width = rect[2];
        float height = rect[3];
        quoteArea.set(left, top, left + width, top + height);

        // The largest lettering that still says the whole thing. One line is the biggest letters
        // the strip can hold but the fewest characters; three lines are a third the height each
        // and three times the room. So the three are tried from biggest to smallest and the first
        // that fits without an ellipsis wins — and a saying that fits nowhere is drawn at the
        // three-line size, which is the most of it anyone will get.
        final com.reteclock.core.QuoteLines.Width measure =
                new com.reteclock.core.QuoteLines.Width() {
                    @Override
                    public float of(String value) {
                        return paint.measureText(value);
                    }
                };
        java.util.List<String> best = null;
        float bestSize = 0f;
        for (int lineCount = 1; lineCount <= 3; lineCount++) {
            float size = height / lineCount * 0.85f;
            applyStyle(ClockLayout.ROLE_QUOTE, size);
            java.util.List<String> lines =
                    com.reteclock.core.QuoteLines.wrap(text, width, lineCount, measure);
            if (lines.isEmpty()) {
                continue;
            }
            best = lines;
            bestSize = size;
            if (!lines.get(lines.size() - 1).endsWith("...")) {
                break;
            }
        }

        if (best == null || best.isEmpty()) {
            return;
        }

        applyStyle(ClockLayout.ROLE_QUOTE, bestSize);
        paint.setTextAlign(Paint.Align.CENTER);
        float lineHeight = height / best.size();
        for (int i = 0; i < best.size(); i++) {
            paint.getFontMetrics(fontMetrics);
            float base = top + lineHeight * (i + 0.5f)
                    - (fontMetrics.ascent + fontMetrics.descent) / 2f;
            write(canvas, best.get(i), left + width / 2f, base);
        }
        paint.setTextAlign(Paint.Align.LEFT);
    }

    private void loadSayings() {
        String text = "";
        try {
            java.io.InputStream in = getResources().openRawResource(R.raw.quotes);
            try {
                java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                }
                text = new String(out.toByteArray(), "UTF-8");
            } finally {
                in.close();
            }
        } catch (java.io.IOException e) {
            // Nothing to show is better than a clock that will not start.
        }
        sayings = com.reteclock.core.Quotes.parse(text);
    }

    private long today() {
        long now = System.currentTimeMillis();
        return com.reteclock.core.Quotes.dayNumber(now, offsetAt(now) * 60000);
    }

    /**
     * The offset the clock reads an instant at.
     *
     * The phone's own zone unless the user said otherwise — which they would only do because the
     * phone's zone rules are out of date, which on this app's oldest devices they are (RFC-0004).
     */
    private int offsetAt(long epochMillis) {
        if (timeSource == Settings.TIME_SOURCE_PHONE) {
            return java.util.TimeZone.getDefault().getOffset(epochMillis) / 60000;
        }
        return com.reteclock.core.SummerTime.offsetAt(epochMillis, standardOffset, summerRule);
    }

    /** The day number the clock is standing in. */
    private int todayJdn() {
        long now = System.currentTimeMillis();
        return com.reteclock.core.CivilTime.jdnOf(now, offsetAt(now));
    }

    /**
     * Answers a touch on the saying with another saying.
     *
     * Any saying but the one already showing — see {@link com.reteclock.core.Quotes#another} —
     * because a shuffle that can land on what is there reads as a button that did not work.
     */
    boolean nextSaying(float x, float y) {
        if (layout == null || layout.quoteRect() == null || sayings == null || sayings.isEmpty()) {
            return false;
        }
        if (!quoteArea.contains(x - insetLeft, y - insetTop)) {
            return false;
        }
        sayingAt = com.reteclock.core.Quotes.another(sayingAt, sayings.size(), Math.random());
        invalidate();
        return true;
    }

    /** The month being looked at: this one, or however far the arrows have been pressed. */
    private MonthGrid monthShown() {
        MonthGrid grid = MonthGrid.ofDay(options.calendarSystem, todayJdn(), weekStart,
                options.nameStyle, options.weekdayStyle, options.names);
        for (int step = 0; step < monthOffset; step++) {
            grid = grid.next();
        }
        for (int step = 0; step > monthOffset; step--) {
            grid = grid.previous();
        }
        return grid;
    }

    /**
     * Answers a touch that landed on one of the paging arrows.
     *
     * The clock's own tap opens the menu, so the arrows have to be asked first — and they are only
     * there at all when the calendar is.
     */
    boolean pageCalendar(float x, float y) {
        if (layout == null || layout.calendarRect() == null) {
            return false;
        }
        float px = x - insetLeft;
        float py = y - insetTop;
        if (backArrow.contains(px, py)) {
            // The arrows stop at the ends of the span this project promises to be right about:
            // paging on would be a calendar claiming an accuracy nothing has checked (RFC-0004, E6).
            if (monthShown().firstJdn() - 1 < com.reteclock.core.CivilTime.FIRST_JDN) {
                return true;
            }
            monthOffset--;
        } else if (forwardArrow.contains(px, py)) {
            MonthGrid shown = monthShown();
            if (shown.firstJdn() + shown.length() > com.reteclock.core.CivilTime.LAST_JDN) {
                return true;
            }
            monthOffset++;
        } else {
            return false;
        }
        invalidate();
        return true;
    }

    /** Back to this month — what the clock should show when nobody is looking at it. */
    void resetCalendarPaging() {
        if (monthOffset != 0) {
            monthOffset = 0;
            invalidate();
        }
    }

    /**
     * Works out the layout and, with it, the sizes and cells every field will use.
     *
     * This is the expensive part — it measures every string each field can ever show, in that
     * field's own font — and it is why the draw path does none of that. Called when the screen size
     * changes and when the settings do, which is the only time any of it can change.
     */
    /** Tells the clock how much of itself the timer's strip is covering. */
    void setContentInset(int left, int top) {
        setContentInset(left, top, 0, 0);
    }

    /** How much of the view something else is using, on each side. */
    void setContentInset(int left, int top, int right, int bottom) {
        if (left == insetLeft && top == insetTop
                && right == insetRight && bottom == insetBottom) {
            return;
        }
        insetLeft = left;
        insetTop = top;
        insetRight = right;
        insetBottom = bottom;
        layout = null;
        plan = null;
        invalidate();
    }

    private void rebuild(int w, int h) {
        // The background is the size of the view; the text is laid out in what the strip leaves.
        refreshSlideForSize(w, h);
        int usableW = Math.max(1, w - insetLeft - insetRight);
        int usableH = Math.max(1, h - insetTop - insetBottom);
        ClockLayout.Metrics metrics = new ClockLayout.Metrics() {
            @Override
            public float width(String role, String text, float textSize) {
                applyStyle(role, textSize);
                return paint.measureText(text);
            }
        };
        layout = drawn(usableW, usableH, metrics);
        if (layout == null) {
            layout = ClockLayout.of(usableW, usableH, options);
        }
        // Worked out once with the layout rather than at every tick: it decides the redraw cadence.
        flip.reset();
        layoutHasColon = hasColon(layout);
        plan = layout.plan(metrics);
    }

    /**
     * The layout the user drew for this way up, or null to let the app arrange it (RFC-0005).
     *
     * Null covers four cases and they are all the same case: there is no drawn layout to use.
     * Automatic is chosen; the chosen preset leaves this orientation to the app; the preset draws
     * nothing at all; or something in it threw. The last one is why this is wrapped: a layout is
     * data the user typed into, and it may travel here from another phone in a package. A clock
     * that will not draw because of a file is the one fault the clock face gives no way back from,
     * so the built-in arrangement is always underneath.
     */
    private ClockLayout drawn(int w, int h, ClockLayout.Metrics metrics) {
        if (safeMode) {
            // A run that never came back leaves its mark, and this run does not repeat whatever it
            // was doing. A drawn layout is one of the things it may have been doing: it is the
            // user's own arithmetic, arriving through a file, in numbers nobody checked by drawing
            // them. So a safe start is arranged by the app, exactly as it loads no imported
            // pictures or fonts (R84). The layout is not thrown away — it comes back next time.
            return null;
        }
        try {
            com.reteclock.core.layout.LayoutPreset preset =
                    Settings.layoutInForce(getContext(), w > h);
            if (preset.isAutomatic()) {
                return null;
            }
            java.util.List<com.reteclock.core.layout.LayoutBox> boxes = preset.boxes();
            ClockLayout composed = com.reteclock.core.layout.Composed.of(boxes, w, h, options,
                    metrics);
            return composed == null || composed.slots().isEmpty() ? null : composed;
        } catch (RuntimeException broken) {
            return null;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        if (layout == null || plan == null) {
            rebuild(w, h);
        }

        long instant = System.currentTimeMillis();
        ClockText time = ClockText.at(instant, offsetAt(instant), options);

        // Midnight: a new day is a new shuffle, and a show that holds a picture for a day has just
        // finished holding it.
        if (!slides.isEmpty() && time.jdn != slidesDay) {
            loadImages(getContext());
        }

        int maxShift = burnInShift ? BurnInShift.maxShiftPx(w, h) : 0;
        long elapsed = SystemClock.elapsedRealtime();
        // Timed only while something moves: on a still clock this would be one syscall a second
        // spent measuring a frame nobody is worried about.
        boolean timed = animating();
        long began = timed ? elapsed : 0L;

        // Every start draws the bare clock first. Decoding an image is the one thing here that can
        // take longer than the eye allows, so the grace period is a window in which the clock is
        // certain to answer a long press — whatever the pictures turn out to cost afterwards.
        boolean imagesReady = SafeStart.imagesReady(elapsed - startedAtMs);

        // The background sits under everything and does not follow the burn-in shift: a shifted
        // full-screen image would expose a black edge every cycle, and an image is not the kind of
        // fixed bright shape the shift exists to smear.
        if (imagesReady && !slides.isEmpty()) {
            if (slideshow == null) {
                slideshow = new Slideshow(slides.size());
                int kept = indexOf(slides, keptSlideName);
                advanceTo(kept < 0 ? 0 : kept, elapsed);
                if (kept >= 0 && slideshow.index() == kept) {
                    // The same picture it was on, with the time it has already been up: a show
                    // rebuilt every few minutes by layout slides still reaches its second picture.
                    slideshow.resume(kept, keptSlideDurationMs, keptSlideStartMs);
                    slideDurationMs = slideshow.durationMs();
                }
                keptSlideName = null;
            } else if (slideshow.due(elapsed)) {
                advanceTo(slideshow.next(), elapsed);
            }
            if (slide != null) {
                lastFrameMs = slideshow.frameMs(elapsed);
                drawFitted(canvas, slide, lastFrameMs);
            } else if (slideVisible && slideBitmap != null) {
                canvas.drawBitmap(slideBitmap, 0f, 0f, imagePaint);
            }
            // The outgoing image, thinning over whatever replaced it — the cross-fade.
            if (fading(elapsed) && snapshot != null) {
                fadePaint.setAlpha(Slideshow.fadeOutAlpha(elapsed - fadeStart, FADE_MS));
                canvas.drawBitmap(snapshot, 0f, 0f, fadePaint);
            }
        }

        // The text-fill show runs on the same clockwork as the background's: an animated image
        // plays through once, a still holds for the chosen time, a show of one loops. No fade —
        // a shader has no alpha of its own to thin.
        if (imagesReady && !textSlides.isEmpty()) {
            if (textShow == null) {
                textShow = new Slideshow(textSlides.size());
                int kept = indexOf(textSlides, keptTextName);
                advanceText(kept < 0 ? 0 : kept, elapsed);
                if (kept >= 0 && textShow.index() == kept) {
                    textShow.resume(kept, keptTextDurationMs, keptTextStartMs);
                }
                keptTextName = null;
            } else if (textShow.due(elapsed)) {
                advanceText(textShow.next(), elapsed);
            }
        }
        if (foreground != null) {
            updateForegroundShader(Math.max(1, w - insetLeft - insetRight),
                    Math.max(1, h - insetTop - insetBottom),
                    textShow == null ? 0L : textShow.frameMs(elapsed));
        }
        paint.setShader(foreground != null ? foregroundShader : null);

        // Under OLED care the drift keeps the wall clock's minutes, and the writing dims around
        // each one (OledCare): the step is taken while the text is faint, with the digits changing.
        long drift = oledCare ? instant : elapsed;
        paint.setAlpha(oledCare ? OledCare.textAlpha(instant) : Color.alpha(textColor));
        canvas.save();
        canvas.translate(insetLeft + BurnInShift.offsetX(drift, maxShift),
                insetTop + BurnInShift.offsetY(drift, maxShift));

        for (ClockLayout.Slot slot : layout.slots()) {
            if (ClockFace.isFace(slot.role)) {
                drawFace(canvas, slot, time);
                continue;
            }
            String[] pieces = piecesFor(slot, time);
            if (pieces == null) {
                continue;
            }
            // Everything about size and place was settled when the fonts were. All that is left is
            // to centre the text of the moment inside the cell reserved for its widest case, so a
            // narrow reading sits where a wide one would and nothing moves as the clock ticks.
            float size = plan.textSize(slot);
            // Where the marker is drawn beside this line and the layout kept room for it — the
            // time-only clock — the line and the marker are centred *together*. What the marker
            // actually takes can only be measured, and the slack would otherwise pile up on the
            // right. Measured here, before any field's own style is applied, because measuring
            // means setting the paint to the marker's style.
            float markerSlack = 0f;
            if (slot.rightLimit > 0f && time.meridiem != null
                    && ClockLayout.ROLE_HOUR_MINUTE.equals(slot.role)) {
                float kept = slot.rightLimit - (slot.centerX + slot.maxWidth / 2f);
                markerSlack = Math.max(0f, kept - meridiemRoom(time.meridiem, size)) / 2f;
            }
            // The badge belongs to the line, not to one of its parts: "Sat, Mor 24" is two parts
            // with no slack between them, and the room to put a badge in is at the line's ends.
            boolean carriesDate = false;
            float lineLeft = Float.MAX_VALUE;
            float lineRight = -Float.MAX_VALUE;
            float textLeftmost = Float.MAX_VALUE;
            float textRightmost = -Float.MAX_VALUE;
            float lineBaseline = 0f;
            for (int i = 0; i < slot.parts.size(); i++) {
                ClockLayout.Part part = slot.parts.get(i);
                applyStyle(part.role, size);
                float cellStart = plan.cellStart(slot, part);
                float cellWidth = plan.cellWidth(slot, part);
                // Measured with the colon whatever the blink is doing: the width and the place
                // are the line's, not the moment's, so the digits cannot shift half a second at a
                // time. Only what is painted changes.
                float textWidth = paint.measureText(pieces[i]);
                paint.getFontMetrics(fontMetrics);
                float baseline = slot.centerY - (fontMetrics.ascent + fontMetrics.descent) / 2f;
                float textLeft = cellStart + (cellWidth - textWidth) / 2f;
                textLeft += markerSlack;
                write(canvas, blinked(slot, i, pieces[i], instant), textLeft, baseline);

                if (isDateRole(part.role)) {
                    carriesDate = true;
                }
                lineLeft = Math.min(lineLeft, cellStart);
                lineRight = Math.max(lineRight, cellStart + cellWidth);
                textLeftmost = Math.min(textLeftmost, textLeft);
                textRightmost = Math.max(textRightmost, textLeft + textWidth);
                lineBaseline = baseline;
            }
            if (time.gregorianBadge != null && carriesDate) {
                drawGregorianBadge(canvas, time.gregorianBadge, lineLeft, lineRight,
                        textLeftmost, textRightmost, lineBaseline, size);
            }
            if (time.meridiem != null && ClockLayout.ROLE_HOUR_MINUTE.equals(slot.role)) {
                drawMeridiemBeside(canvas, time.meridiem, textRightmost,
                        ClockLayout.meridiemLimit(slot), lineBaseline, size);
            }
        }
        if (layout.calendarRect() != null) {
            drawCalendar(canvas, layout.calendarRect());
        }
        if (layout.quoteRect() != null) {
            drawSaying(canvas, layout.quoteRect());
        }
        canvas.restore();
        // The shader must not leak into measurement or into a later draw without a foreground.
        paint.setShader(null);

        if (timed) {
            pacer.sample(SystemClock.elapsedRealtime() - began);
            if (pacer.givenUp()) {
                standDownAnimation();
            }
        }
    }

    /**
     * AM or PM, small, just past the minute where the time reads across one line.
     *
     * On the **same baseline** as the digits, so the two sit flat together, and inside width the
     * layout kept back for it — {@code ClockLayout} narrows the box a twelve-hour time may use, so
     * this is drawn in reserved space rather than in whatever slack happened to be left. That
     * matters: the first version borrowed the slack and landed on the date column beside it.
     *
     * Where the hour and the minute are stacked instead, this is not used at all: there the marker
     * is a line of its own under the minute, placed by the layout like any other field.
     */
    /**
     * How much room the marker really wants beside a line: its gap and its own width.
     *
     * Measured with the marker's own style, because a user font can be far wider than the system
     * one at the same size — the same reason {@link #drawMeridiemBeside} is willing to shrink it.
     */
    private float meridiemRoom(String text, float timeSize) {
        float size = timeSize * 0.30f;
        applyStyle(ClockLayout.ROLE_MERIDIEM, size);
        return size * 0.35f + paint.measureText(text);
    }

    private void drawMeridiemBeside(Canvas canvas, String text, float textRight, float lineRight,
            float baseline, float timeSize) {
        // Its own field, drawn the way every other field is drawn. It used to be a paint built here
        // that copied the hour's typeface and nothing else, so the marker could not be given a font
        // of its own and no decoration ever reached it.
        float size = timeSize * 0.30f;
        applyStyle(ClockLayout.ROLE_MERIDIEM, size);
        paint.setTextAlign(Paint.Align.LEFT);
        float gap = size * 0.35f;
        float width = paint.measureText(text);
        // The layout keeps back a fixed slice of the line for this. A user font can be far wider
        // than the system one at the same size, so if the marker does not fit the room reserved
        // for it, it gives up size rather than climbing over the minute beside it.
        float room = lineRight - textRight - gap;
        if (room > 0 && width > room) {
            applyStyle(ClockLayout.ROLE_MERIDIEM, size * room / width);
            paint.setTextAlign(Paint.Align.LEFT);
            width = paint.measureText(text);
        }
        float left = textRight + gap;
        if (left + width > lineRight) {
            left = Math.max(textRight, lineRight - width);
        }
        write(canvas, text, left, baseline);
    }

    /**
     * The Gregorian month and day of one square of the grid, written small in its lower left.
     *
     * Plain text rather than the knocked-out box the big badge uses: at this size a box would be a
     * smudge, and there are up to thirty-one of them on the screen at once. It is drawn in the
     * clock's own colour at a third of the numeral's size, which on the smallest screen this app
     * runs on is still legible and, more importantly, still ignorable — it is an annotation on
     * somebody else's calendar, not a second calendar.
     */
    private void drawCellDate(Canvas canvas, int jdn, float cellLeft, float cellBottom,
            float numeralSize) {
        int[] date = com.reteclock.core.Gregorian.parts(jdn);
        String text = (date[1] < 10 ? "0" : "") + date[1] + "." + (date[2] < 10 ? "0" : "") + date[2];
        float size = numeralSize * 0.34f;
        applyStyle(ClockLayout.ROLE_CALENDAR_DAY, size);
        paint.setTextAlign(Paint.Align.LEFT);
        write(canvas, text, cellLeft + size * 0.15f, cellBottom - size * 0.15f);
    }

    /** Which fields the Gregorian badge belongs under: the ones that carry the date. */
    private static boolean isDateRole(String role) {
        return ClockLayout.ROLE_MONTH_DAY.equals(role)
                || ClockLayout.ROLE_WEEKDAY_DATE.equals(role);
    }

    /**
     * The Gregorian month and day, reversed out of a small box beside the date.
     *
     * Knocked out rather than written, in the same idiom as today's square in the grid: the digits
     * are cut clean through the colour, so a picture behind the clock shows through them.
     *
     * Where it goes was settled on a phone rather than on paper, and both of the obvious answers
     * were wrong. **Under the date** lands squarely on the year line beneath — the lines are packed
     * with no gap to sit in. **Beside one part of the line** lands on the next part, because
     * "Sat, Mor 24" is two pieces with nothing between them. What works is beside the *line*: the
     * text is centred in cells sized for the widest date it could ever show, so the slack is at the
     * two ends. Left if it fits, right if it does not, and under it only if neither end has room —
     * which is the case where the line is already as wide as the screen and something has to give.
     */
    private void drawGregorianBadge(Canvas canvas, String text, float lineLeft, float lineRight,
            float textLeft, float textRight, float baseline, float dateSize) {
        float size = dateSize * 0.34f;
        android.graphics.Paint mark =
                new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        mark.setTypeface(paint.getTypeface());
        mark.setTextSize(size);
        float width = mark.measureText(text);
        android.graphics.Paint.FontMetrics metrics = mark.getFontMetrics();
        float padX = size * 0.22f;
        float padY = size * 0.10f;
        float boxWidth = width + padX * 2f;
        float boxHeight = -metrics.ascent + metrics.descent + padY * 2f;
        float gap = size * 0.45f;

        float left;
        float top = baseline - boxHeight;
        if (textLeft - lineLeft >= boxWidth + gap) {
            left = textLeft - gap - boxWidth;
        } else if (lineRight - textRight >= boxWidth + gap) {
            left = textRight + gap;
        } else {
            left = lineLeft;
            top = baseline + size * 0.25f;
        }

        android.graphics.RectF box =
                new android.graphics.RectF(left, top, left + boxWidth, top + boxHeight);
        int layer = canvas.saveLayer(box.left - 2f, box.top - 2f, box.right + 2f, box.bottom + 2f,
                null, Canvas.ALL_SAVE_FLAG);
        android.graphics.Paint fill =
                new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        fill.setColor(textColor);
        canvas.drawRoundRect(box, size * 0.18f, size * 0.18f, fill);
        mark.setXfermode(new android.graphics.PorterDuffXfermode(
                android.graphics.PorterDuff.Mode.CLEAR));
        canvas.drawText(text, box.left + padX, box.top + padY - metrics.ascent, mark);
        canvas.restoreToCount(layer);
    }

    /**
     * Stops moving the pictures, because even the slowest pace costs more than this device can pay.
     *
     * The background is frozen at the frame it reached — rendered once into the screen-sized
     * bitmap a still slide would have used — and the text fill keeps whatever frame it is showing.
     * Nothing disappears; the clock simply goes back to one redraw a second, which is what it takes
     * for a long press to be delivered and for the settings to be reachable.
     */
    private void standDownAnimation() {
        if (heavy) {
            return;
        }
        heavy = true;
        // Said out loud, because from the outside a stood-down animation and one that never
        // started look identical, and that cost two rounds of guessing to tell apart.
        android.util.Log.i(LOG, "animation stood down: frames cost more than "
                + FramePacer.HOPELESS_MS + "ms each");
        if (slide != null && slide.animated()) {
            freezeSlide();
        }
        // The layer is swapped after this draw finishes rather than inside it: the canvas being
        // drawn on right now belongs to the very layer that is going away.
        handler.post(new Runnable() {
            @Override
            public void run() {
                updateLayerType();
            }
        });
    }

    /**
     * Renders the moving background's current frame into the screen bitmap and lets the animation
     * go. If the bitmap cannot be had, the animation is kept and drawn once a second instead —
     * slow, but still the picture the user chose.
     */
    private void freezeSlide() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        if (slideBitmap == null || slideBitmap.getWidth() != w || slideBitmap.getHeight() != h) {
            slideBitmap = screenBitmap(w, h);
            if (slideBitmap == null) {
                return;
            }
        }
        slideBitmap.eraseColor(backgroundColor);
        drawFitted(new Canvas(slideBitmap), slide, lastFrameMs);
        releaseSlide();
    }

    /**
     * Moves the slideshow to this slide, decoding it now — one slide is in memory at a time.
     *
     * A file that will not decode is skipped, trying each in turn so one bad file cannot stop the
     * show. If nothing decodes, the screen stays black for one still-time and the show tries
     * again — the cost of retrying is one decode attempt per slide per interval, and it means a
     * transient failure heals on its own.
     *
     * With the fade on, the outgoing image is captured at screen size first, and thins over the
     * incoming one — or over black, when the incoming one would not decode, which is still a
     * gentler exit than vanishing.
     */
    private void advanceTo(int index, long nowMs) {
        // A show of one image comes back to the image it is already showing. Reading the file and
        // decoding it again for that is pure waste — and on a slow phone with a GIF it was worse
        // than waste: a multi-megabyte decode on the UI thread every play-through, which is what
        // made the clock stop answering. Start the same slide again instead.
        if (slideVisible && index == slideshow.index() && (slide != null || slideBitmap != null)) {
            android.util.Log.d(LOG, "background show restarts slide " + index
                    + " for " + slideDurationMs + "ms, pace " + pacer.delayMs() + "ms");
            slideshow.begin(index, slideDurationMs, nowMs);
            return;
        }
        boolean fade = fadeEnabled && slideVisible && captureSnapshot(nowMs);
        slideVisible = false;
        releaseSlide();
        for (int tried = 0; tried < slides.size(); tried++) {
            int at = (index + tried) % slides.size();
            BackgroundImage decoded = openSlide(slides.get(at));
            if (decoded != null) {
                show(decoded);
                slideDurationMs = Slideshow.slideDurationMs(decoded.durationMs(), stillMs);
                slideshow.begin(at, slideDurationMs, nowMs);
                if (fade) {
                    fadeStart = nowMs;
                }
                updateLayerType();
                return;
            }
        }
        slide = null;
        slideDurationMs = Math.max(stillMs, Slideshow.MIN_SLIDE_MS);
        slideshow.begin(index, stillMs, nowMs);
        if (fade) {
            fadeStart = nowMs;
        }
        updateLayerType();
    }

    /**
     * One slide, opened from what the settings screen prepared for it if that is there.
     *
     * The prepared file holds frames already the right size and already in the screen's pixel
     * format, so playing it needs no decoding at all — which is what makes an animation affordable
     * on an old phone. Anything not yet prepared, or that could not be, falls back to decoding the
     * original here.
     */
    /** Whether this picture is one a layout carries rather than one from the shared pool. */
    private boolean carried(java.io.File source) {
        java.io.File parent = source == null ? null : source.getParentFile();
        java.io.File skins = LayoutSkins.root(getContext());
        return parent != null && parent.getParentFile() != null
                && parent.getParentFile().equals(skins);
    }

    private BackgroundImage openSlide(java.io.File source) {
        // A prepared pack is named after the picture, and a picture a layout carries is a copy that
        // shares its name with the pool's. They are the same bytes when the copy is taken and may
        // not be later, so a carried picture is decoded live rather than trusting a pack that was
        // baked from something else. It is one decode, and it is always the right one.
        java.io.File pack = carried(source) ? null
                : PreparedImages.packToPlay(getContext(), source.getName(), preparedEdge);
        // The step decides whether there is a baked file to look for at all: at the top one the
        // platform plays the file itself and nothing is baked (RFC-0011, step 4).
        return BackgroundImage.open(source, pack, Settings.imageQuality(getContext()));
    }

    /**
     * A turned screen invalidates everything pre-rendered at the old size: the fade is cut short
     * — its snapshot shows the old orientation — and a still slide is decoded again and fitted to
     * the new one. An animation just fits itself at the next draw.
     */
    private void refreshSlideForSize(int w, int h) {
        if (fading(SystemClock.elapsedRealtime())
                && snapshot != null && (snapshot.getWidth() != w || snapshot.getHeight() != h)) {
            fadeStart = Long.MIN_VALUE / 2L;
            snapshot = null;
        }
        if (slideshow != null && slideVisible && slide == null && slideBitmap != null
                && (slideBitmap.getWidth() != w || slideBitmap.getHeight() != h)) {
            BackgroundImage decoded = openSlide(slides.get(slideshow.index()));
            if (decoded == null) {
                slideVisible = false;
            } else {
                show(decoded);
            }
        }
    }

    /**
     * Takes the new slide on screen. An animated one is kept and drawn live; a still is rendered
     * once into a screen-sized bitmap and its decode is dropped, so drawing it costs one blit and
     * holding it costs one screenful — the decode happens again only if the screen turns.
     *
     * If the screen bitmap cannot be had, the decode is simply kept and fitted at draw time, the
     * way an animation always is.
     */
    private void show(BackgroundImage decoded) {
        slideVisible = true;
        // Once the animations have been stood down, a moving slide arrives as its first frame:
        // the still path below renders it once and never asks this device for another frame.
        if (decoded.animated() && !heavy) {
            // Settled here, before anything is drawn, because whether the offscreen buffer could
            // be had is what decides whether the view needs a software layer.
            decoded.attachTo(this);
            decoded.prepareFrames(getWidth(), getHeight());
            slide = decoded;
            return;
        }
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            slide = decoded;
            return;
        }
        if (slideBitmap == null || slideBitmap.getWidth() != w || slideBitmap.getHeight() != h) {
            slideBitmap = screenBitmap(w, h);
            if (slideBitmap == null) {
                slide = decoded;
                return;
            }
        }
        slideBitmap.eraseColor(backgroundColor);
        drawFitted(new Canvas(slideBitmap), decoded, 0L);
        // Rendered into the screen bitmap, the picture itself is no longer needed: what it holds —
        // a decode, or an open prepared file — goes now rather than at the garbage collector's
        // convenience.
        decoded.release();
        slide = null;
    }

    /** Lets go of the slide on screen, closing whatever file it had open. */
    private void releaseSlide() {
        if (slide != null) {
            slide.release();
            slide = null;
        }
    }

    /**
     * What is on screen right now, at screen size, for fading out. False when there is nothing
     * to capture into.
     */
    private boolean captureSnapshot(long nowMs) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return false;
        }
        if (snapshot == null || snapshot.getWidth() != w || snapshot.getHeight() != h) {
            snapshot = screenBitmap(w, h);
            if (snapshot == null) {
                return false;
            }
        }
        snapshot.eraseColor(backgroundColor);
        Canvas canvas = new Canvas(snapshot);
        if (slide != null) {
            drawFitted(canvas, slide, slideshow.frameMs(nowMs));
        } else if (slideBitmap != null) {
            canvas.drawBitmap(slideBitmap, 0f, 0f, imagePaint);
        }
        return true;
    }

    /** One screen-sized buffer, or null on a heap that cannot spare one — then there is no fade. */
    private static Bitmap screenBitmap(int w, int h) {
        try {
            return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        } catch (OutOfMemoryError e) {
            return null;
        }
    }

    /** Draws this image fitted to the whole view, on whichever canvas — the screen or a buffer. */
    private void drawFitted(Canvas canvas, BackgroundImage image, long frameMs) {
        ImageFit.Placement place = ImageFit.of(getWidth(), getHeight(),
                image.width(), image.height(), backgroundFit);
        if (place == null) {
            return;
        }
        canvas.save();
        canvas.translate(place.dx, place.dy);
        canvas.scale(place.scaleX, place.scaleY);
        image.draw(canvas, frameMs, imagePaint);
        canvas.restore();
    }

    /**
     * Moves the text-fill show to this image, decoding it now, skipping what will not decode —
     * the same walk the background does. Nothing decodes: white text until the next turn.
     */
    private void advanceText(int index, long nowMs) {
        // The picture already in the writing takes its turn again without being read again, as the
        // background's does in advanceTo (RFC-0020, finding 9).
        if (foreground != null && index == textShow.index()) {
            textShow.begin(index,
                    Slideshow.slideDurationMs(foreground.durationMs(), stillMs), nowMs);
            return;
        }
        // Let go of before the next is opened: two pictures at once is what an old heap has no room for.
        releaseForeground();
        dropForegroundShader();
        for (int tried = 0; tried < textSlides.size(); tried++) {
            int at = (index + tried) % textSlides.size();
            BackgroundImage decoded = openSlide(textSlides.get(at));
            if (decoded != null) {
                android.util.Log.d(LOG, "text fill takes slide " + at
                        + ", animated=" + decoded.animated()
                        + ", prepared frames=" + decoded.preparedFrames());
                // Its own buffer, settled before anything is drawn — the same offscreen path the
                // background takes, so a live Movie in the glyphs costs no more than in the sky.
                decoded.attachTo(this);
                decoded.prepareFrames(getWidth(), getHeight());
                foreground = decoded;
                textShow.begin(at,
                        Slideshow.slideDurationMs(decoded.durationMs(), stillMs), nowMs);
                updateLayerType();
                return;
            }
        }
        textShow.begin(index, stillMs, nowMs);
        updateLayerType();
    }

    /**
     * Keeps the shader the glyphs are filled with current.
     *
     * A still image needs work only when the screen size changes: one shader, its matrix mapping
     * the image over the whole screen, cover-cropped and centred. An animated one is rendered
     * into an offscreen bitmap every frame — at the show's frame time, so a GIF plays through
     * once per turn and a show of one loops — and the shader samples that bitmap. The shader object is
     * reused: the view is on a software layer whenever the foreground animates, so the paint
     * reads the bitmap's pixels live rather than from a stale texture.
     *
     * The shader is in the canvas's coordinates at draw time, so the burn-in shift moves the
     * image with the glyphs and the picture does not swim inside the text at each step.
     */
    private void updateForegroundShader(int w, int h, long frameMs) {
        boolean resized = w != foregroundForW || h != foregroundForH;
        if (foreground.animated()) {
            // Stood down, the fill keeps the frame it has: one render, then left alone.
            long at = heavy && foregroundDrawn ? lastForegroundMs : frameMs;
            Bitmap source = foreground.frameBitmap(at);
            if (source == null) {
                // No buffer to render into: fall back to a frame of our own, which is also the
                // only case where the view still needs a software layer.
                source = ownForegroundFrame(frameMs);
                if (source == null) {
                    releaseForeground();
                    foregroundShader = null;
                    updateLayerType();
                    return;
                }
            }
            lastForegroundMs = at;
            foregroundDrawn = true;
            if (foregroundShader == null || source != foregroundShaderSource) {
                // One shader over the bitmap the picture keeps refilling. Its contents change
                // under the shader, which Android tracks and re-uploads; what must not change is
                // the bitmap object, or the shader would be sampling last slide's picture.
                foregroundShaderSource = source;
                foregroundShader = new BitmapShader(source,
                        Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                resized = true;
            }
        } else if (foregroundShader == null) {
            Bitmap source = foreground.still();
            if (source == null) {
                // A prepared file whose frame could not be read: plain text, not a crash.
                releaseForeground();
                updateLayerType();
                return;
            }
            foregroundShaderSource = source;
            foregroundShader = new BitmapShader(source,
                    Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        }
        if (resized) {
            ImageFit.Placement place = ImageFit.of(w, h,
                    foreground.width(), foreground.height(), ImageFit.COVER);
            // A placement that cannot be worked out — a picture reporting no size, a screen with
            // none yet — would leave the shader mapping every pixel of the glyph onto one point of
            // the image, which draws letters with nothing inside them. Invisible text is never the
            // better answer: give the fill up and let the clock draw in its own colour.
            if (place == null || place.scaleX <= 0f || place.scaleY <= 0f) {
                releaseForeground();
                dropForegroundShader();
                updateLayerType();
                return;
            }
            foregroundMatrix.setScale(place.scaleX, place.scaleY);
            foregroundMatrix.postTranslate(place.dx, place.dy);
            foregroundShader.setLocalMatrix(foregroundMatrix);
            foregroundForW = w;
            foregroundForH = h;
        }
    }

    /**
     * The last resort for an animated fill: a bitmap of our own for the picture to be drawn into.
     * Only a live Movie that could not make its own buffer gets here, and that is the one case the
     * software layer still exists for.
     */
    private Bitmap ownForegroundFrame(long frameMs) {
        if (foregroundFrame == null) {
            try {
                foregroundFrame = Bitmap.createBitmap(foreground.width(), foreground.height(),
                        Bitmap.Config.ARGB_8888);
            } catch (OutOfMemoryError e) {
                // A frame too big for this device's heap means white text, not a dead clock.
                return null;
            }
            foregroundFrameCanvas = new Canvas(foregroundFrame);
        }
        foregroundFrame.eraseColor(Color.TRANSPARENT);
        foreground.draw(foregroundFrameCanvas, frameMs, imagePaint);
        return foregroundFrame;
    }

    /**
     * Reads the chosen font. A file that is not a usable font leaves the system faces in place
     * rather than a broken clock; the settings screen refuses such files on import, and this is the
     * second line of defence for a file that goes bad afterwards.
     */
    private void loadTypeface(Context context) {
        highContrast = HighContrastText.isOn(context);
        blinkColon = Settings.blinkColonInForce(context);
        oledCare = Settings.oledCare(context);
        boldRoles.clear();
        italicRoles.clear();
        underlineRoles.clear();
        outlineRoles.clear();
        userFonts.clear();
        if (oledCare) {
            // One thin system face, no bold, no outline, no underline: every one of those lights
            // more pixels. Italic is kept — a slant lights none. The user's fonts and styles stay
            // stored and come back when OLED care is off.
            for (String role : Settings.FONT_ROLES) {
                if (Settings.italic(context, role)) {
                    italicRoles.add(role);
                }
            }
            return;
        }
        for (String role : Settings.FONT_ROLES) {
            if (Settings.bold(context, role)) {
                boldRoles.add(role);
            }
            if (Settings.italic(context, role)) {
                italicRoles.add(role);
            }
            if (Settings.underline(context, role)) {
                underlineRoles.add(role);
            }
            if (Settings.outline(context, role)) {
                outlineRoles.add(role);
            }
        }

        // A font file can hang or crash the clock as readily as a picture can, so a safe run draws
        // with the system faces and leaves the imported ones untouched until the user says so.
        if (safeMode) {
            return;
        }
        // One Typeface per font file, not per field. Six fields usually name the same font, and
        // createFromFile parses the file every time it is called — six parses of one file, on a
        // phone where that file may be several megabytes, at every start and every return from the
        // settings. The faces are immutable, so sharing one between fields is free.
        java.util.Map<String, Typeface> byFile = new java.util.HashMap<String, Typeface>();
        for (String role : Settings.FONT_ROLES) {
            java.io.File file = Settings.fontFileFor(context, role);
            if (file == null) {
                continue;
            }
            String key = file.getPath();
            Typeface face = byFile.get(key);
            if (face == null && !byFile.containsKey(key)) {
                try {
                    face = Typeface.createFromFile(file);
                } catch (RuntimeException e) {
                    // A file that stops loading leaves that field on the system face rather than
                    // taking the whole clock down.
                    face = null;
                }
                byFile.put(key, face);
            }
            if (face != null) {
                userFonts.put(role, face);
            }
        }
    }


    /**
     * The strings for one line, separators included, or null when the line has nothing to show.
     *
     * The separator belongs to the part it precedes, so it is drawn in the font of the part before
     * it — the colon of the time reads as part of the time, not as a piece of the minute.
     */
    private static String[] piecesFor(ClockLayout.Slot slot, ClockText time) {
        int count = slot.parts.size();
        String[] pieces = new String[count];
        boolean anything = false;
        for (int i = 0; i < count; i++) {
            ClockLayout.Part part = slot.parts.get(i);
            String text = textFor(part.role, time);
            if (text == null) {
                return null;
            }
            // Punctuation goes on the end of the piece before it, drawn in that field's font,
            // because a comma or a colon belongs to what it follows. The whitespace does not: it is
            // reserved as a gap by the plan and nothing is painted there, so underlining a field
            // cannot underline the space beside it.
            if (i > 0) {
                String punctuation = ClockLayout.visibleOf(part.separatorBefore);
                if (!punctuation.isEmpty()) {
                    pieces[i - 1] = pieces[i - 1] + punctuation;
                }
            }
            pieces[i] = text;
            anything = anything || !text.isEmpty();
        }
        return anything ? pieces : null;
    }

    /**
     * The piece as it should be painted this instant: without its colon, on the dark half of a
     * blink (issue #32).
     *
     * The colon was appended to the piece it follows, so hiding it is taking the last character
     * off — and only when that character is the time's colon. A comma in the date and the spaces
     * in the small line are punctuation too, and they do not blink.
     */
    private String blinked(ClockLayout.Slot slot, int index, String piece, long nowMs) {
        if (!blinkColon || index + 1 >= slot.parts.size()) {
            return piece;
        }
        String punctuation = ClockLayout.visibleOf(slot.parts.get(index + 1).separatorBefore);
        if (!":".equals(punctuation) || ColonBlink.showsAt(nowMs)) {
            return piece;
        }
        return ColonBlink.without(piece, punctuation);
    }

    private void drawFace(Canvas canvas, ClockLayout.Slot slot, ClockText time) {
        int ink = (textColor & 0x00ffffff) | (paint.getAlpha() << 24);
        boolean seconds = ClockFace.seconds(slot.role);
        if (ClockFace.analog(slot.role)) {
            facePainter.analog(canvas, slot.centerX, slot.centerY, slot.maxWidth, time.civil,
                    seconds, ink);
        } else {
            int reading = Integer.parseInt(time.hour) * 10000 + time.civil.minute * 100
                    + time.civil.second;
            long localSecond = time.jdn * 86400L + time.civil.hour * 3600
                    + time.civil.minute * 60 + time.civil.second;
            flip.update(localSecond, reading);
            facePainter.flip(canvas, slot.centerX, slot.centerY, slot.maxWidth, slot.textSize,
                    flip, seconds, time.civil.millis, ink, backgroundColor);
            if (running && flip.moving(seconds, time.civil.millis)) {
                postInvalidateDelayed(32);
            }
        }
    }

    /** Whether anything on this layout has a colon to blink. */
    private static boolean hasColon(ClockLayout layout) {
        for (ClockLayout.Slot slot : layout.slots()) {
            for (int i = 1; i < slot.parts.size(); i++) {
                if (":".equals(ClockLayout.visibleOf(slot.parts.get(i).separatorBefore))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Sets the paint up for one field: its font and its decorations. */
    private void applyStyle(String role, float textSize) {
        Typeface font = userFonts.get(role);
        // Weight comes from the field's own bold toggle and from nothing else. The layout used to
        // make the hour and minute bold whatever the user wanted, which meant bold could be turned
        // on but never off for the two fields most likely to want a light face.
        boolean wantBold = boldRoles.contains(role);
        if (font != null) {
            // A user font has one weight, so bold over it is synthesised.
            paint.setTypeface(font);
            paint.setFakeBoldText(wantBold);
        } else {
            paint.setTypeface(oledCare ? SYSTEM_THIN : wantBold ? SYSTEM_BOLD : SYSTEM_REGULAR);
            paint.setFakeBoldText(false);
        }
        paint.setTextSkewX(italicRoles.contains(role) ? ITALIC_SKEW : 0f);
        paint.setUnderlineText(underlineRoles.contains(role));
        paint.setTextSize(textSize);
        outlineNow = outlineRoles.contains(role);
    }

    /**
     * Draws a string in whatever style {@link #applyStyle} last set, outline and all.
     *
     * Every string the clock draws goes through here — the time, the calendar, the saying — because
     * an outline cannot be a flag on the paint: it is the same string drawn twice, a wide stroke
     * first and the fill over it. Having one place to do that is what makes the decoration
     * available to all three rather than to whichever one it was written in.
     *
     * The stroke is the opposite of the text colour, so it shows against the text whatever the
     * text is, and it is what makes writing legible over a picture that happens to match it.
     */
    private void write(Canvas canvas, String text, float x, float y) {
        if (highContrast) {
            writeAsShapes(canvas, text, x, y);
            return;
        }
        if (outlineNow) {
            applyOutlinePaint();
            canvas.drawText(text, x, y, outlinePaint);
        }
        canvas.drawText(text, x, y, paint);
    }

    /**
     * The same string, drawn as shapes rather than as text.
     *
     * Only while Android's high-contrast text is on. A path keeps the shader — which is the picture
     * inside the writing — and gets no outline the app did not ask for. What the rasteriser would
     * have done for us has to be done here instead: the alignment, the synthesised bold, and the
     * underline, which is a flag on the paint and not part of a glyph's outline.
     */
    private void writeAsShapes(Canvas canvas, String text, float x, float y) {
        if (text == null || text.isEmpty()) {
            return;
        }
        float width = paint.measureText(text);
        float left = x;
        if (paint.getTextAlign() == Paint.Align.CENTER) {
            left = x - width / 2f;
        } else if (paint.getTextAlign() == Paint.Align.RIGHT) {
            left = x - width;
        }
        Paint.Align was = paint.getTextAlign();
        paint.setTextAlign(Paint.Align.LEFT);
        glyphPath.reset();
        paint.getTextPath(text, 0, text.length(), left, y, glyphPath);
        paint.setTextAlign(was);

        if (outlineNow) {
            applyOutlinePaint();
            canvas.drawPath(glyphPath, outlinePaint);
        }
        if (paint.isFakeBoldText()) {
            // Fake bold is a rasteriser trick and does not reach a path, so the weight it would
            // have added is put back by stroking the same shape.
            Paint.Style style = paint.getStyle();
            float stroke = paint.getStrokeWidth();
            paint.setStyle(Paint.Style.FILL_AND_STROKE);
            paint.setStrokeWidth(paint.getTextSize() * 0.03f);
            canvas.drawPath(glyphPath, paint);
            paint.setStyle(style);
            paint.setStrokeWidth(stroke);
        } else {
            canvas.drawPath(glyphPath, paint);
        }
        if (paint.isUnderlineText()) {
            float thickness = Math.max(1f, paint.getTextSize() * 0.055f);
            float top = y + paint.getTextSize() * 0.12f;
            canvas.drawRect(left, top, left + width, top + thickness, paint);
        }
    }

    /** The stroke behind a string: the app's own outline, set up from the text's paint. */
    private void applyOutlinePaint() {
        outlinePaint.setTypeface(paint.getTypeface());
        outlinePaint.setTextSize(paint.getTextSize());
        outlinePaint.setTextSkewX(paint.getTextSkewX());
        outlinePaint.setTextAlign(paint.getTextAlign());
        outlinePaint.setFakeBoldText(paint.isFakeBoldText());
        outlinePaint.setUnderlineText(paint.isUnderlineText());
        outlinePaint.setStyle(Paint.Style.STROKE);
        outlinePaint.setStrokeJoin(Paint.Join.ROUND);
        outlinePaint.setStrokeWidth(Math.max(1f, paint.getTextSize() * 0.09f));
        outlinePaint.setColor(com.reteclock.core.ClockColors.opposite(textColor));
    }

    private static String textFor(String role, ClockText time) {
        if (ClockLayout.ROLE_HOUR_MINUTE.equals(role)) {
            return time.hourMinute;
        }
        if (ClockLayout.ROLE_HOUR.equals(role)) {
            return time.hour;
        }
        if (ClockLayout.ROLE_MINUTE.equals(role)) {
            return time.minute;
        }
        if (ClockLayout.ROLE_MERIDIEM.equals(role)) {
            // Null on a 24-hour clock, and a null piece makes the whole line disappear, which is
            // exactly right: there is no marker to draw and no space to hold for one.
            return time.meridiem;
        }
        if (ClockLayout.ROLE_SECOND.equals(role)) {
            return time.secondLabel;
        }
        if (ClockLayout.ROLE_WEEKDAY.equals(role)) {
            return time.weekday;
        }
        if (ClockLayout.ROLE_MONTH_DAY.equals(role)) {
            return time.monthDay;
        }
        if (ClockLayout.ROLE_YEAR.equals(role)) {
            return time.year;
        }
        if (ClockLayout.ROLE_WEEKDAY_DATE.equals(role)) {
            return time.weekdayDate;
        }
        if (ClockLayout.ROLE_SMALL_LINE.equals(role)) {
            return time.smallLine;
        }
        return null;
    }
}
