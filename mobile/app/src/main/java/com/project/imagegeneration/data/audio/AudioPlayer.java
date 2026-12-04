package com.project.imagegeneration.data.audio;

import android.media.MediaPlayer;

import java.io.File;
import java.io.IOException;

/** Plays a voice prompt back before it is sent. */
public class AudioPlayer {

    private MediaPlayer player;

    /** @param onFinished called on the main thread when the end is reached */
    public void play(File file, Runnable onFinished) throws IOException {
        stop();
        player = new MediaPlayer();
        try {
            player.setDataSource(file.getAbsolutePath());
            player.prepare();
        } catch (IOException e) {
            stop();
            throw e;
        }
        player.setOnCompletionListener(finished -> {
            stop();
            onFinished.run();
        });
        player.start();
    }

    public boolean isPlaying() {
        return player != null;
    }

    public void stop() {
        if (player != null) {
            player.release();
            player = null;
        }
    }
}
