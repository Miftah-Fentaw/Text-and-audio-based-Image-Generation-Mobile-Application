package com.project.imagegeneration.data.speech;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;

/**
 * Turns speech into text on the phone with Android's speech recognizer, showing the words while
 * they are spoken. Main thread only. Call {@link #destroy()} when done.
 */
public class SpeechToText {

    public interface Listener {
        /** The microphone is open. */
        void onListening();

        /** @param level loudness from 0 to 1 */
        void onLevel(float level);

        /** The words heard so far, which may still change. */
        void onPartial(String text);

        /** What was said, once the speaker paused. */
        void onResult(String text);

        void onError(Problem problem);
    }

    public enum Problem {
        /** Nothing was understood. Trying again is enough. */
        NOTHING_HEARD,
        /** The microphone permission is missing. */
        NO_PERMISSION,
        /** The recognizer needs a connection or does not know the language. Recording is the way out. */
        UNAVAILABLE,
        /** Something else is using the recognizer. */
        BUSY
    }

    private final Context context;
    private SpeechRecognizer recognizer;
    private Listener listener;
    private boolean listening;

    public SpeechToText(Context context) {
        this.context = context.getApplicationContext();
    }

    /** Whether the phone has a speech recognizer at all. */
    public static boolean isAvailable(Context context) {
        return SpeechRecognizer.isRecognitionAvailable(context);
    }

    /** @param languageTag such as "en-US", or empty for the language of the phone */
    public void start(String languageTag, Listener listener) {
        this.listener = listener;
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context);
            recognizer.setRecognitionListener(new Callbacks());
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.getPackageName())
                // People pause while they think of what to describe
                .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
                .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L);
        if (!languageTag.isEmpty()) {
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.putExtra(RecognizerIntent.EXTRA_ENABLE_FORMATTING, RecognizerIntent.FORMATTING_OPTIMIZE_QUALITY);
        }
        listening = true;
        recognizer.startListening(intent);
    }

    public boolean isListening() {
        return listening;
    }

    /** Stops listening and delivers what was heard. */
    public void stop() {
        if (recognizer != null && listening) {
            recognizer.stopListening();
        }
    }

    /** Stops listening without a result. */
    public void cancel() {
        listening = false;
        if (recognizer != null) {
            recognizer.cancel();
        }
    }

    public void destroy() {
        listening = false;
        listener = null;
        if (recognizer != null) {
            recognizer.destroy();
            recognizer = null;
        }
    }

    @Nullable
    private static String firstOf(@Nullable Bundle results) {
        if (results == null) {
            return null;
        }
        ArrayList<String> texts = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        return texts != null && !texts.isEmpty() ? texts.get(0) : null;
    }

    private class Callbacks implements RecognitionListener {

        @Override
        public void onReadyForSpeech(Bundle params) {
            if (listener != null) {
                listener.onListening();
            }
        }

        @Override
        public void onBeginningOfSpeech() {
        }

        @Override
        public void onRmsChanged(float rmsdB) {
            if (listener != null) {
                // Roughly -2 dB in silence and 10 dB when speaking up
                listener.onLevel(Math.max(0f, Math.min(1f, (rmsdB + 2f) / 12f)));
            }
        }

        @Override
        public void onBufferReceived(byte[] buffer) {
        }

        @Override
        public void onEndOfSpeech() {
            if (listener != null) {
                listener.onLevel(0);
            }
        }

        @Override
        public void onError(int error) {
            listening = false;
            if (listener == null) {
                return;
            }
            switch (error) {
                case SpeechRecognizer.ERROR_NO_MATCH:
                case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                    listener.onError(Problem.NOTHING_HEARD);
                    break;
                case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                    listener.onError(Problem.NO_PERMISSION);
                    break;
                case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:
                case SpeechRecognizer.ERROR_TOO_MANY_REQUESTS:
                    listener.onError(Problem.BUSY);
                    break;
                case SpeechRecognizer.ERROR_CLIENT:
                    // Comes after cancel() and stop() without speech; nothing to tell
                    listener.onError(Problem.NOTHING_HEARD);
                    break;
                default:
                    // Network, server, audio and language problems
                    listener.onError(Problem.UNAVAILABLE);
            }
        }

        @Override
        public void onResults(Bundle results) {
            listening = false;
            String text = firstOf(results);
            if (listener == null) {
                return;
            }
            if (text == null || text.trim().isEmpty()) {
                listener.onError(Problem.NOTHING_HEARD);
            } else {
                listener.onResult(text.trim());
            }
        }

        @Override
        public void onPartialResults(Bundle partialResults) {
            String text = firstOf(partialResults);
            if (listener != null && text != null && !text.trim().isEmpty()) {
                listener.onPartial(text.trim());
            }
        }

        @Override
        public void onEvent(int eventType, Bundle params) {
        }

        @Override
        public void onSegmentResults(@NonNull Bundle segmentResults) {
        }

        @Override
        public void onEndOfSegmentedSession() {
        }
    }
}
