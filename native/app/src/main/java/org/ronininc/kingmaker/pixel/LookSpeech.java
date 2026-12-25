package org.ronininc.kingmaker.pixel;

import java.util.function.Supplier;

/**
 * One listening of the microphone: when the words were said and the picture that belongs to them.
 * Every listening gets a new object, so nothing of one command can reach the next. No Android imports.
 */
final class LookSpeech {
    private final Supplier<LookFrames> camera;
    private final long listening;
    private long began = -1;
    private boolean watched;
    private byte[] picture;

    /** {@code camera} gives the open camera's frames, or null while the camera is closed. */
    LookSpeech(Supplier<LookFrames> camera, long now) {
        this.camera = camera;
        listening = now;
        watched = camera.get() != null;
    }

    void began(long now) { if (began < 0) began = now; }

    /** The choice falls here, so what the camera sees after the words cannot replace it. */
    void ended(long now) {
        var frames = camera.get();
        if (frames == null) return;
        watched = true;
        var frame = frames.choose(began < 0 ? listening : began, now);
        if (frame != null) picture = frame.jpeg();
    }

    /**
     * Null when no camera was on: an ordinary spoken turn. Otherwise the words with their picture, or
     * with a null picture if the camera had none, which the owner must be told.
     */
    LookTurn turn(String words, long now) {
        if (picture == null) ended(now);
        return watched ? new LookTurn(words, picture) : null;
    }
}
