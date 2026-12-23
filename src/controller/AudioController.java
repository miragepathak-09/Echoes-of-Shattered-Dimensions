package controller;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import model.GameSettings;

public class AudioController {
    public enum Sfx {
        UI_CLICK(880.0, 45, 0.20),
        SLASH(520.0, 70, 0.30),
        WAVE(660.0, 110, 0.25),
        HIT(240.0, 90, 0.35),
        DASH(760.0, 80, 0.22),
        RELIC(320.0, 260, 0.35),
        VICTORY(1040.0, 320, 0.30),
        DEFEAT(160.0, 380, 0.35);

        private final double frequency;
        private final int durationMs;
        private final double amplitude;

        Sfx(double frequency, int durationMs, double amplitude) {
            this.frequency = frequency;
            this.durationMs = durationMs;
            this.amplitude = amplitude;
        }
    }

    private final ExecutorService audioExecutor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "echoes-audio");
        thread.setDaemon(true);
        return thread;
    });

    private volatile GameSettings settings = new GameSettings();

    public void applySettings(GameSettings updated) {
        if (updated != null) {
            this.settings = updated.copy();
        }
    }

    public void playSfx(Sfx sfx) {
        if (sfx == null) return;
        GameSettings current = settings;
        if (current.isMuted()) return;
        double volume = (current.getMasterVolume() / 100.0) * (current.getSfxVolume() / 100.0);
        if (volume <= 0.001) return;
        audioExecutor.execute(() -> playTone(sfx, volume));
    }

    public void stopAmbient() {
        // No looping ambient track assets are bundled; nothing to stop.
    }

    public void shutdown() {
        audioExecutor.shutdownNow();
    }

    private static void playTone(Sfx sfx, double volume) {
        AudioFormat format = new AudioFormat(44100f, 16, 1, true, false);
        int sampleCount = (int) (format.getSampleRate() * sfx.durationMs / 1000.0);
        byte[] buffer = new byte[sampleCount * 2];
        double amplitude = sfx.amplitude * volume;
        for (int i = 0; i < sampleCount; i++) {
            double progress = i / (double) sampleCount;
            double envelope = Math.min(1.0, progress * 12.0) * Math.min(1.0, (1.0 - progress) * 8.0);
            double angle = 2.0 * Math.PI * sfx.frequency * i / format.getSampleRate();
            short sample = (short) (Math.sin(angle) * amplitude * envelope * Short.MAX_VALUE);
            buffer[i * 2] = (byte) (sample & 0xFF);
            buffer[i * 2 + 1] = (byte) ((sample >> 8) & 0xFF);
        }
        try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
            line.open(format);
            line.start();
            line.write(buffer, 0, buffer.length);
            line.drain();
        } catch (Exception ignored) {
            // Audio device unavailable or headless environment: play silently.
        }
    }
}
