package com.project.imagegeneration.data.audio;

import android.content.Context;
import android.media.MediaRecorder;
import android.os.Build;

import java.io.File;
import java.io.IOException;

public class AudioRecorder {

    private MediaRecorder mediaRecorder;
    private File outputFile;

    public void startRecording(Context context) throws IOException {
        outputFile = new File(context.getCacheDir(), "audio_prompt_" + System.currentTimeMillis() + ".m4a");

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            mediaRecorder = new MediaRecorder(context);
        } else {
            mediaRecorder = new MediaRecorder();
        }

        mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
        mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
        mediaRecorder.setOutputFile(outputFile.getAbsolutePath());

        mediaRecorder.prepare();
        mediaRecorder.start();
    }

    public File stopRecording() {
        if (mediaRecorder != null) {
            try {
                mediaRecorder.stop();
            } catch (RuntimeException e) {
                // Handle premature stop
            }
            mediaRecorder.release();
            mediaRecorder = null;
        }
        return outputFile;
    }
}
