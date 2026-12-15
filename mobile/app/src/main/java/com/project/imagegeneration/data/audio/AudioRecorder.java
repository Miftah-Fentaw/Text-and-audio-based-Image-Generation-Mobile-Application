package com.project.imagegeneration.data.audio;

import android.content.Context;
import android.media.MediaRecorder;
import android.os.Build;

import androidx.annotation.Nullable;

import java.io.File;
import java.io.IOException;

public class AudioRecorder {

    public static final int MAX_DURATION_MS = 60_000;

    private MediaRecorder mediaRecorder;
    private File outputFile;

    /** @param onLimitReached called on the main thread when the recording hits the maximum length */
    public void startRecording(Context context, Runnable onLimitReached) throws IOException {
        outputFile = new File(context.getCacheDir(), "audio_prompt_" + System.currentTimeMillis() + ".m4a");
        mediaRecorder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ? new MediaRecorder(context) : new MediaRecorder();
        try {
            mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            mediaRecorder.setAudioEncodingBitRate(96_000);
            mediaRecorder.setAudioSamplingRate(44_100);
            mediaRecorder.setMaxDuration(MAX_DURATION_MS);
            mediaRecorder.setOutputFile(outputFile.getAbsolutePath());
            mediaRecorder.setOnInfoListener((recorder, what, extra) -> {
                if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) {
                    onLimitReached.run();
                }
            });
            mediaRecorder.prepare();
            mediaRecorder.start();
        } catch (IOException | RuntimeException e) {
            // MediaRecorder throws RuntimeException when the microphone is busy
            release();
            discard();
            throw new IOException("Recording could not start", e);
        }
    }

    public boolean isRecording() {
        return mediaRecorder != null;
    }

    /** How loud it was since the last call, from 0 to 1. */
    public float getLevel() {
        if (mediaRecorder == null) {
            return 0;
        }
        try {
            // Speech rarely reaches the maximum of 32767, so a third of it counts as loud
            return Math.min(1f, mediaRecorder.getMaxAmplitude() / 11000f);
        } catch (RuntimeException e) {
            return 0;
        }
    }

    /** Returns the finished recording, or null when nothing usable was recorded. */
    @Nullable
    public File stopRecording() {
        if (mediaRecorder == null) {
            return null;
        }
        try {
            mediaRecorder.stop();
            return outputFile;
        } catch (RuntimeException e) {
            // Stopped before any audio arrived
            discard();
            return null;
        } finally {
            release();
        }
    }

    private void release() {
        mediaRecorder.release();
        mediaRecorder = null;
    }

    private void discard() {
        outputFile.delete();
        outputFile = null;
    }
}
