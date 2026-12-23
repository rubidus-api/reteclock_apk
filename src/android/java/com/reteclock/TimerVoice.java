package com.reteclock;

import android.content.Context;
import android.content.Intent;
import android.speech.tts.TextToSpeech;

import com.reteclock.core.VoiceState;

/**
 * The interval's message, spoken.
 *
 * Speech is optional in every sense. The engine is only created when a preset actually has
 * something to say and the timer is in its sound mode; a device with no engine loses the messages
 * and nothing else; and because initialising takes a moment, a message asked for before the engine
 * is ready waits for it — but only briefly, since a message for an interval that has already ended
 * would be spoken over the next one.
 *
 * Three ways for an old phone to have no speech, and the awkward one is an engine with no voice
 * data: it starts, it accepts the text, and nothing is said. The language is therefore checked as
 * well as the initialisation, and what is learned is written down so the settings screen can tell
 * the user rather than leaving them to wonder. See {@link VoiceState}.
 */
final class TimerVoice {

    /** After this long, a message that could not be spoken is dropped rather than queued. */
    private static final long STALE_MS = 5000L;

    private final Context context;
    private TextToSpeech engine;
    private boolean ready;
    private boolean broken;
    /** What was asked for before the engine was ready, and when. */
    private String pending;
    private long pendingAtMs;
    private float pendingGain = 1f;
    /** The stream spoken on; the engine's own (music) unless somebody says otherwise. */
    private int stream = -1;

    TimerVoice(Context context) {
        this.context = context.getApplicationContext();
    }

    /** Speaks on this stream from now on: the alarm stream for the timer's messages (R145). */
    void setStream(int stream) {
        this.stream = stream;
    }

    /**
     * Says this, when it can, at {@code gain} of the engine's usual loudness. Empty or a gain of
     * nought says nothing and starts no engine.
     */
    void say(String text, long nowMs, float gain) {
        if (text == null || text.isEmpty() || broken || gain <= 0f) {
            return;
        }
        if (ready) {
            speak(text, gain);
            return;
        }
        pending = text;
        pendingAtMs = nowMs;
        pendingGain = gain;
        start();
    }

    /** Which engine the listeners belong to; one let go may still answer. */
    private int started;
    /** Whether the engine being started replaces one that stopped answering. */
    private boolean again;

    private void start() {
        if (engine != null) {
            return;
        }
        final int mine = ++started;
        try {
            TextToSpeech.OnInitListener listener = new TextToSpeech.OnInitListener() {
                @Override
                public void onInit(int status) {
                    if (mine != started) {
                        return;
                    }
                    if (again && status != TextToSpeech.SUCCESS) {
                        // It spoke before, so it is not a phone without speech: perhaps the update is
                        // still going on. The next sentence tries again.
                        release();
                        return;
                    }
                    if (status != TextToSpeech.SUCCESS) {
                        broken = true;
                        Settings.rememberVoice(context, VoiceState.INIT_FAILED,
                                VoiceState.LANG_UNKNOWN);
                        return;
                    }
                    // An engine can start and still have nothing to say it with; asking the
                    // language is the only way to tell that apart from working speech.
                    int language = language();
                    Settings.rememberVoice(context, VoiceState.INIT_OK, language);
                    if (language != VoiceState.LANG_OK) {
                        broken = true;
                        return;
                    }
                    ready = true;
                    String waiting = pending;
                    pending = null;
                    if (waiting != null
                            && android.os.SystemClock.elapsedRealtime() - pendingAtMs < STALE_MS) {
                        speak(waiting, pendingGain);
                    }
                }
            };
            // The engine the user chose, where the platform lets one be named (API 14). A chosen
            // engine that has since been uninstalled gets the phone's default from the platform.
            String chosen = Settings.ttsEngine(context);
            if (android.os.Build.VERSION.SDK_INT >= 14 && !chosen.isEmpty()) {
                engine = new TextToSpeech(context, listener, chosen);
            } else {
                engine = new TextToSpeech(context, listener);
            }
        } catch (RuntimeException e) {
            broken = true;
        }
    }

    /** What the engine says about the language it would speak in. */
    private int language() {
        try {
            // The language chosen in the settings, or the phone's own.
            int result = engine.setLanguage(Settings.ttsLocale(context));
            if (result == TextToSpeech.LANG_MISSING_DATA) {
                return VoiceState.LANG_MISSING;
            }
            if (result == TextToSpeech.LANG_NOT_SUPPORTED) {
                return VoiceState.LANG_UNSUPPORTED;
            }
            return VoiceState.LANG_OK;
        } catch (RuntimeException e) {
            return VoiceState.LANG_UNSUPPORTED;
        }
    }

    /**
     * Whether any speech engine is installed at all, asked of the package manager so the answer
     * needs no engine to be started and is available the moment the settings screen opens.
     */
    static boolean engineInstalled(Context context) {
        try {
            // The action's constant is API 14; the action itself is as old as speech on Android.
            Intent intent = new Intent("android.intent.action.TTS_SERVICE");
            return !context.getPackageManager().queryIntentServices(intent, 0).isEmpty();
        } catch (RuntimeException e) {
            return false;
        }
    }

    @SuppressWarnings("deprecation")
    private void speak(String text, float gain) {
        try {
            // The form that exists from API 4; its replacement arrived at API 21 and this app
            // compiles against 19. The volume parameter is API 11, and asked for only below full,
            // so a voice at its usual level is spoken exactly as it always was. An engine may ignore
            // it; nothing else is lost when one does.
            java.util.HashMap<String, String> params = null;
            if (gain < 1f || stream >= 0) {
                params = new java.util.HashMap<String, String>();
            }
            if (gain < 1f) {
                params.put(TextToSpeech.Engine.KEY_PARAM_VOLUME, Float.toString(gain));
            }
            if (stream >= 0) {
                // Still honoured on API 21 and up, where it becomes the matching audio attributes.
                params.put(TextToSpeech.Engine.KEY_PARAM_STREAM, Integer.toString(stream));
            }
            if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, params) == TextToSpeech.ERROR) {
                // The engine has gone from under the clock: the store updated it, say. Started
                // afresh, and the sentence said once more (RFC-0020, finding 12).
                boolean second = again;
                android.util.Log.i("reteclock", "speech refused" + (second ? " again" : ""));
                release();
                again = true;
                if (!second) {
                    pending = text;
                    pendingAtMs = android.os.SystemClock.elapsedRealtime();
                    pendingGain = gain;
                    start();
                }
                return;
            }
            again = false;
            // What was handed over, for the device lanes: a sound's length says that something
            // was said, and only this says what (verify-speech.sh).
            android.util.Log.d("reteclock", "spoken: " + text);
        } catch (RuntimeException e) {
            broken = true;
        }
    }

    /** Lets the engine go; the timer does this when it stops. */
    void release() {
        if (engine == null) {
            return;
        }
        try {
            engine.stop();
            engine.shutdown();
        } catch (RuntimeException e) {
        }
        engine = null;
        started++;
        ready = false;
        pending = null;
    }
}
