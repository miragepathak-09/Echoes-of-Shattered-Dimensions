package controller;

import model.GameSettings;
import model.LevelDefinition;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AudioController {
    public enum Sfx {
        SHOOT,
        HEAVY,
        DASH,
        HIT,
        GUARD_HIT,
        PARRY,
        WARN,
        BOSS_PHASE,
        BOSS_DEFEAT,
        BOSS_DYING_0,
        BOSS_DYING_1,
        BOSS_DYING_2,
        BOSS_DYING_3,
        ANNOUNCE_AND,
        ANNOUNCE_BAM,
        HERO_NEXT,
        HERO_FIGHT,
        HERO_SLOW,
        HERO_AGAIN,
        HERO_NOT_YET,
        HERO_KEEP_UP,
        BOSS_INTRO,
        INTRO_WHOOSH,
        INTRO_SLASH,
        INTRO_SLAM,
        VS_CLASH,
        UI_CLICK,
        RELIC
    }

    private static final float SAMPLE_RATE = 22050f;
    private static final int BLOCK_FRAMES = 220;
    private static final ExecutorService SYNTH = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "echoes-synth");
        thread.setDaemon(true);
        return thread;
    });
    private static final CompletableFuture<Map<Sfx, byte[]>> SFX_LIBRARY =
            CompletableFuture.supplyAsync(AudioController::buildLibrary, SYNTH);
    private static final CompletableFuture<byte[]> MENU_TRACK = CompletableFuture.supplyAsync(() ->
            synthAmbientLoop(new double[]{65.41, 98.0, 130.81, 196.0},
                    new double[]{261.63, 329.63, 392.0, 523.25, 440.0, 392.0}, 0.8, 0.16, 0.0, 4.8), SYNTH);
    private static final CompletableFuture<byte[]> SUSPENSE_TRACK =
            CompletableFuture.supplyAsync(AudioController::synthSuspense, SYNTH);
    private static final Map<String, CompletableFuture<byte[]>> MUSIC_CACHE = new ConcurrentHashMap<>();

    private final Queue<Runnable> commands = new ConcurrentLinkedQueue<>();
    private final List<Voice> effects = new ArrayList<>();
    private Voice dialogue;
    private CompletableFuture<byte[]> music;
    private int musicOffset;
    private boolean loopMusic;
    private volatile boolean audioSupported = true;
    private volatile float musicGain = new GameSettings().getEffectiveMusicGain();
    private volatile float effectsGain = new GameSettings().getEffectiveSfxGain();

    private static final class Voice {
        private final Sfx effect;
        private final byte[] samples;
        private int offset;

        private Voice(Sfx effect, byte[] samples) {
            this.effect = effect;
            this.samples = samples;
        }

        private void mix(int[] block, float gain) {
            for (int i = 0; i < block.length && offset < samples.length; i++, offset += 2) {
                block[i] += (int) (sampleAt(samples, offset) * gain);
            }
        }

        private boolean finished() {
            return offset == samples.length;
        }
    }

    public AudioController() {
        Thread mixer = new Thread(this::playAudio, "echoes-audio");
        mixer.setDaemon(true);
        mixer.start();
    }

    private static Map<Sfx, byte[]> buildLibrary() {
        Map<Sfx, byte[]> map = new EnumMap<>(Sfx.class);
        map.put(Sfx.SHOOT, synthSweep(520, 210, 0.09, 0.35, true));
        map.put(Sfx.HEAVY, synthSweep(150, 52, 0.18, 0.5, false));
        map.put(Sfx.DASH, synthNoiseWhoosh(0.14, 0.35));
        map.put(Sfx.HIT, synthSweep(180, 75, 0.08, 0.45, false));
        map.put(Sfx.GUARD_HIT, synthSweep(260, 140, 0.07, 0.38, false));
        map.put(Sfx.PARRY, synthChord(new double[]{880, 1320, 1760}, 0.20, 0.42));
        map.put(Sfx.WARN, synthSweep(300, 960, 0.26, 0.30, true));
        map.put(Sfx.BOSS_PHASE, synthChord(new double[]{110, 146.8, 164.8, 220}, 0.55, 0.45));
        map.put(Sfx.BOSS_DEFEAT, synthChord(new double[]{220, 277.2, 329.6, 440}, 0.75, 0.45));
        map.put(Sfx.BOSS_DYING_0, synthVoiceLine("n oo u . q i s / k a n x t / b ii", 94, 0.94));
        map.put(Sfx.BOSS_DYING_1, synthVoiceLine("q x / v oo i d . t e i k s / m ii", 88, 0.94));
        map.put(Sfx.BOSS_DYING_2, synthVoiceLine("aa i . k a n x t . f oo l", 82, 0.94));
        map.put(Sfx.BOSS_DYING_3, synthVoiceLine("t aa i m . x n m e i k s / m ii", 104, 0.94));
        map.put(Sfx.ANNOUNCE_AND, synthVoiceLine("aaa n d", 124, 0.92));
        map.put(Sfx.ANNOUNCE_BAM, synthVoiceLine("b aaa mmmm", 112, 0.97));
        map.put(Sfx.HERO_NEXT, synthVoiceLine("n ee k s t", 128, 0.78));
        map.put(Sfx.HERO_FIGHT, synthVoiceLine("f aa i t", 132, 0.78));
        map.put(Sfx.HERO_SLOW, synthVoiceLine("t uu / s l oo u", 128, 0.78));
        map.put(Sfx.HERO_AGAIN, synthVoiceLine("x g ee n", 131, 0.78));
        map.put(Sfx.HERO_NOT_YET, synthVoiceLine("n a t / y e t", 123, 0.78));
        map.put(Sfx.HERO_KEEP_UP, synthVoiceLine("k ii p / x p", 130, 0.78));
        map.put(Sfx.BOSS_INTRO, synthBossIntro(1.25, 0.78));
        map.put(Sfx.INTRO_WHOOSH, synthWhoosh(0.42, 0.52));
        map.put(Sfx.INTRO_SLASH, synthSlash(0.26, 0.62));
        map.put(Sfx.INTRO_SLAM, synthImpact(0.70, 0.9));
        map.put(Sfx.VS_CLASH, synthClash(0.85, 0.8));
        map.put(Sfx.UI_CLICK, synthSweep(640, 480, 0.04, 0.22, true));
        map.put(Sfx.RELIC, synthChord(new double[]{293.7, 440, 587.3}, 0.30, 0.40));
        return map;
    }

    public void applySettings(GameSettings settings) {
        if (settings == null) return;
        musicGain = settings.getEffectiveMusicGain();
        effectsGain = settings.getEffectiveSfxGain();
    }

    public void playSfx(Sfx sfx) {
        if (sfx != null && effectsGain > 0.01f) enqueue(() -> startVoice(sfx));
    }

    private void startVoice(Sfx sfx) {
        Map<Sfx, byte[]> library = SFX_LIBRARY.getNow(null);
        if (library == null) return;
        byte[] samples = library.get(sfx);
        Voice voice = new Voice(sfx, samples);
        switch (sfx) {
            case BOSS_DYING_0, BOSS_DYING_1, BOSS_DYING_2, BOSS_DYING_3, ANNOUNCE_AND, ANNOUNCE_BAM,
                 HERO_NEXT, HERO_FIGHT, HERO_SLOW, HERO_AGAIN, HERO_NOT_YET, HERO_KEEP_UP -> dialogue = voice;
            default -> {
                int oldest = -1;
                int count = 0;
                for (int i = 0; i < effects.size(); i++) {
                    if (effects.get(i).effect == sfx) {
                        if (oldest < 0) oldest = i;
                        count++;
                    }
                }
                if (count == 3) effects.remove(oldest);
                effects.add(voice);
            }
        }
    }

    public void playWaveMusic(LevelDefinition.DimensionTheme theme) {
        if (!audioSupported || theme == null) return;
        CompletableFuture<byte[]> track = battleTrack(theme, 0);
        enqueue(() -> setMusic(track, true));
        battleTrack(theme, 1);
        battleTrack(theme, 2);
    }

    public void playBossIntroMusic(LevelDefinition.DimensionTheme theme) {
        if (!audioSupported || theme == null) return;
        CompletableFuture<byte[]> track = battleTrack(theme, 1);
        enqueue(() -> setMusic(track, true));
    }

    public void playBossMusic(LevelDefinition.DimensionTheme theme) {
        if (!audioSupported || theme == null) return;
        CompletableFuture<byte[]> track = battleTrack(theme, 2);
        enqueue(() -> setMusic(track, true));
    }

    public void playBossSuspense() {
        enqueue(() -> setMusic(SUSPENSE_TRACK, false));
    }

    private static CompletableFuture<byte[]> battleTrack(LevelDefinition.DimensionTheme theme, int variant) {
        return MUSIC_CACHE.computeIfAbsent(theme.name() + variant, key -> CompletableFuture.supplyAsync(() -> {
            double bpm = switch (variant) {
                case 0 -> 150;
                case 1 -> 172;
                default -> 168;
            };
            return synthBattleLoop(battleRoot(theme), bpm, variant);
        }));
    }

    private static double battleRoot(LevelDefinition.DimensionTheme theme) {
        return switch (theme) {
            case DUNGEON -> 73.42;
            case COSMIC -> 82.41;
            case ASH_THRONE -> 65.41;
            case TESSERACT -> 92.50;
        };
    }

    public void playMenuAmbient() {
        enqueue(() -> setMusic(MENU_TRACK, true));
    }

    public void stopMusic() {
        enqueue(() -> music = null);
    }

    public void stopAmbient() {
        enqueue(() -> {
            music = null;
            dialogue = null;
            effects.clear();
        });
    }

    private void enqueue(Runnable command) {
        if (audioSupported) commands.add(command);
    }

    private void setMusic(CompletableFuture<byte[]> track, boolean loop) {
        if (music == track) return;
        music = track;
        musicOffset = 0;
        loopMusic = loop;
    }

    private void playAudio() {
        AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
        try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
            line.open(format, BLOCK_FRAMES * 2 * 6);
            line.start();
            int[] block = new int[BLOCK_FRAMES];
            byte[] output = new byte[BLOCK_FRAMES * 2];
            while (line.isOpen()) {
                Runnable command;
                while ((command = commands.poll()) != null) command.run();
                mixBlock(block, output);
                line.write(output, 0, output.length);
            }
        } catch (LineUnavailableException | IllegalArgumentException ex) {
            audioSupported = false;
            commands.clear();
        }
    }

    private void mixBlock(int[] block, byte[] output) {
        Arrays.fill(block, 0);
        mixMusic(block);
        float gain = effectsGain;
        for (Voice voice : effects) voice.mix(block, gain);
        effects.removeIf(Voice::finished);
        if (dialogue != null) {
            dialogue.mix(block, gain);
            if (dialogue.finished()) dialogue = null;
        }
        for (int i = 0; i < block.length; i++) {
            int sample = limit(block[i]);
            output[2 * i] = (byte) sample;
            output[2 * i + 1] = (byte) (sample >> 8);
        }
    }

    private void mixMusic(int[] block) {
        byte[] samples = music == null ? null : music.getNow(null);
        if (samples == null) return;
        float gain = musicGain * 0.85f;
        for (int i = 0; i < block.length; i++) {
            block[i] += (int) (sampleAt(samples, musicOffset) * gain);
            musicOffset += 2;
            if (musicOffset == samples.length) {
                musicOffset = 0;
                if (!loopMusic) {
                    music = null;
                    return;
                }
            }
        }
    }

    private static int sampleAt(byte[] samples, int offset) {
        return (samples[offset] & 0xFF) | (samples[offset + 1] << 8);
    }

    private static int limit(int value) {
        int size = Math.abs(value);
        if (size <= 24000) return value;
        int soft = 24000 + (int) (8700 * (1.0 - Math.exp((24000 - size) / 8700.0)));
        return value < 0 ? -soft : soft;
    }

    private static byte[] synthSuspense() {
        double seconds = 4.3;
        double fall = 2.25;
        double[] mix = new double[(int) (SAMPLE_RATE * seconds)];
        double[] strings = {293.66, 311.13, 415.30, 440.0};
        double[] phases = new double[strings.length];
        double[] beats = {0.12, 0.40, 0.92, 1.20, 1.66, 1.90, 2.92, 3.24};
        Random noise = new Random(417);
        double air = 0;
        for (int i = 0; i < mix.length; i++) {
            double t = i / (double) SAMPLE_RATE;
            double rise = Math.min(1.0, t / fall);
            double end = Math.min(1.0, (seconds - t) / 0.7);
            double after = t < fall ? 1.0 : Math.exp(-(t - fall) * 2.4);
            double drone = Math.sin(2 * Math.PI * 55.0 * t) + 0.6 * Math.sin(2 * Math.PI * 58.27 * t)
                    + 0.35 * Math.sin(2 * Math.PI * 110.0 * t);
            double chord = 0;
            for (int k = 0; k < strings.length; k++) {
                double hz = strings[k] * (1.0 + 0.12 * rise * rise);
                phases[k] += 2 * Math.PI * hz / SAMPLE_RATE;
                chord += Math.sin(phases[k]) + 0.4 * Math.sin(2 * phases[k]) + 0.2 * Math.sin(3 * phases[k]);
            }
            double tremble = 0.62 + 0.38 * Math.sin(2 * Math.PI * 8.5 * t);
            air += (noise.nextDouble() * 2 - 1 - air) * (0.04 + 0.22 * rise);
            mix[i] = (0.34 * drone * Math.min(1.0, t / 0.08)
                    + 0.20 * chord * tremble * (0.12 + 0.88 * rise * rise) * after
                    + 0.50 * air * rise * rise * after) * end;
        }
        for (double beat : beats) addHeartbeat(mix, beat, 0.95);
        addHeartbeat(mix, fall, 1.7);
        return normalizePcm(mix, 0.92);
    }

    private static void addHeartbeat(double[] mix, double at, double gain) {
        int start = (int) (at * SAMPLE_RATE);
        double phase = 0;
        for (int i = 0; i < 0.34 * SAMPLE_RATE && start + i < mix.length; i++) {
            double t = i / (double) SAMPLE_RATE;
            phase += 2 * Math.PI * (48 + 62 * Math.exp(-28 * t)) / SAMPLE_RATE;
            mix[start + i] += gain * Math.sin(phase) * Math.min(1, t / 0.004) * Math.exp(-11 * t)
                    * Math.min(1, (0.34 - t) / 0.05);
        }
    }

    private static byte[] synthSweep(double startHz, double endHz, double seconds, double amp, boolean sine) {
        int samples = (int) (SAMPLE_RATE * seconds);
        byte[] out = new byte[samples * 2];
        double phase = 0;
        for (int i = 0; i < samples; i++) {
            double t = i / (double) samples;
            double freq = startHz + (endHz - startHz) * t;
            phase += (2.0 * Math.PI * freq) / SAMPLE_RATE;
            double env = (1.0 - t);
            double wave = sine ? Math.sin(phase) : Math.signum(Math.sin(phase)) * 0.6;
            short val = (short) (wave * env * amp * Short.MAX_VALUE);
            out[i * 2] = (byte) (val & 0xFF);
            out[i * 2 + 1] = (byte) ((val >> 8) & 0xFF);
        }
        return out;
    }

    private static byte[] synthNoiseWhoosh(double seconds, double amp) {
        int samples = (int) (SAMPLE_RATE * seconds);
        byte[] out = new byte[samples * 2];
        double lp = 0;
        for (int i = 0; i < samples; i++) {
            double t = i / (double) samples;
            double white = (Math.random() * 2.0 - 1.0);
            lp = lp * 0.82 + white * 0.18;
            double env = Math.sin(Math.PI * t);
            short val = (short) (lp * env * amp * Short.MAX_VALUE);
            out[i * 2] = (byte) (val & 0xFF);
            out[i * 2 + 1] = (byte) ((val >> 8) & 0xFF);
        }
        return out;
    }

    private static byte[] synthChord(double[] freqs, double seconds, double amp) {
        int samples = (int) (SAMPLE_RATE * seconds);
        byte[] out = new byte[samples * 2];
        for (int i = 0; i < samples; i++) {
            double t = i / (double) samples;
            double sec = i / SAMPLE_RATE;
            double sum = 0;
            for (double f : freqs) {
                sum += Math.sin(2.0 * Math.PI * f * sec);
            }
            sum /= freqs.length;
            double env = Math.min(1.0, t * 12.0) * (1.0 - t);
            short val = (short) (sum * env * amp * Short.MAX_VALUE);
            out[i * 2] = (byte) (val & 0xFF);
            out[i * 2 + 1] = (byte) ((val >> 8) & 0xFF);
        }
        return out;
    }

    private static byte[] synthVoiceLine(String phrase, double pitch, double gain) {
        String[] sounds = phrase.split(" ");
        int[] lengths = new int[sounds.length];
        int size = 0;
        for (int i = 0; i < sounds.length; i++) {
            char sound = sounds[i].charAt(0);
            double length = switch (sound) {
                case '/' -> 0.028;
                case '.' -> 0.19;
                case 'a', 'e', 'i', 'o', 'u', 'x' -> 0.105;
                case 's', 'f', 'v', 'q' -> 0.077;
                default -> 0.060;
            };
            lengths[i] = (int) ((length + 0.085 * (sounds[i].length() - 1)) * SAMPLE_RATE);
            size += lengths[i];
        }
        double[] mix = new double[size];
        Random noise = new Random(phrase.hashCode());
        int start = 0;
        double phase = 0;
        for (int seg = 0; seg < sounds.length; seg++) {
            char sound = sounds[seg].charAt(0);
            int count = lengths[seg];
            if (sound == '.' || sound == '/') {
                start += count;
                continue;
            }
            double[] formants = switch (sound) {
                case 'a' -> new double[]{730, 1380, 2520};
                case 'e', 'y' -> new double[]{490, 2020, 2600};
                case 'i' -> new double[]{310, 2220, 2920};
                case 'o' -> new double[]{520, 920, 2480};
                case 'u' -> new double[]{330, 780, 2280};
                case 'm' -> new double[]{240, 1050, 2200};
                case 'n' -> new double[]{290, 1550, 2570};
                case 'l' -> new double[]{390, 1180, 2590};
                default -> new double[]{470, 1470, 2470};
            };
            boolean stop = "bdgkpt".indexOf(sound) >= 0;
            boolean hiss = "sfvq".indexOf(sound) >= 0;
            double voiced = switch (sound) {
                case 's', 'f', 'k', 'p', 't' -> 0;
                case 'q', 'v' -> 0.23;
                case 'b', 'd', 'g' -> 0.39;
                case 'm', 'n', 'l' -> 0.57;
                default -> 1;
            };
            double hz = pitch * (1.07 - 0.25 * start / size);
            double[] harmonics = new double[(int) (3250 / hz) + 1];
            for (int k = 1; k < harmonics.length; k++) {
                harmonics[k] = (formant(k * hz, formants[0], 100) + 0.75 * formant(k * hz, formants[1], 140)
                        + 0.42 * formant(k * hz, formants[2], 185)) / Math.sqrt(k);
            }
            double previous = 0;
            for (int i = 0; i < count; i++) {
                double t = i / (double) SAMPLE_RATE;
                phase += 2 * Math.PI * hz * (1 + 0.015 * Math.sin((start + i) * 34.0 / SAMPLE_RATE)) / SAMPLE_RATE;
                double sample = 0;
                if (voiced > 0 && (!stop || t > 0.026)) {
                    for (int k = 1; k < harmonics.length; k++) {
                        if (harmonics[k] > 0.002) sample += harmonics[k] * Math.sin(k * phase);
                    }
                    sample *= voiced * (0.89 + 0.11 * Math.cos(phase * 0.49));
                }
                double white = noise.nextDouble() * 2 - 1;
                if (hiss) sample += (white - previous * 0.7) * (sound == 's' ? 0.56 : 0.30);
                if (stop && t > 0.014 && t < 0.031) {
                    sample += (white - previous * (sound == 't' || sound == 'd' ? 0.8 : 0.25))
                            * 0.68 * Math.sin(Math.PI * (t - 0.014) / 0.017);
                }
                previous = white;
                double env = Math.min(1, t / 0.008) * Math.min(1, (count - i) / (0.016 * SAMPLE_RATE));
                mix[start + i] = sample * env;
            }
            start += count;
        }
        return normalizePcm(mix, gain);
    }

    private static double formant(double hz, double center, double width) {
        double d = (hz - center) / width;
        return Math.exp(-0.5 * d * d);
    }

    private static byte[] synthBattleLoop(double root, double bpm, int variant) {
        int rest = 99;
        int[][] phrases = switch (variant) {
            case 0 -> new int[][]{
                {7, rest, 3, 5, 7, 10, rest, 7, 5, rest, 3, 2, 3, 5, 7, rest},
                {10, rest, 7, 5, 3, 2, 3, rest, 5, 7, 10, rest, 12, 10, 7, 5}};
            case 1 -> new int[][]{
                {0, rest, 1, 0, 6, rest, 5, 1, 0, rest, 6, 5, 1, 0, rest, 1},
                {0, rest, 1, 0, 6, 5, rest, 6, 8, rest, 6, 5, 1, 6, 1, 0}};
            default -> new int[][]{
                {12, 10, rest, 7, 8, 7, rest, 3, 5, 3, 2, rest, 0, 3, 5, 7},
                {8, rest, 12, 10, 7, rest, 10, 8, 5, 7, rest, 3, 2, 3, 2, -1}};
        };
        int bars = variant == 1 ? 2 : 4;
        double step = 15.0 / bpm;
        double[] mix = new double[(int) Math.round(bars * 16 * step * SAMPLE_RATE)];
        Random noise = new Random(231 + variant);
        int[] roots = variant == 1 ? new int[]{0, 1} : new int[]{0, -4, -2, -5};
        for (int bar = 0; bar < bars; bar++) {
            int[] melody = phrases[bar == bars - 1 ? 1 : 0];
            double bass = root * Math.pow(2, roots[bar] / 12.0);
            for (int s = 0; s < 16; s++) {
                int start = (int) Math.round((16 * bar + s) * step * SAMPLE_RATE);
                if (melody[s] != rest) {
                    double hz = root * (variant == 1 ? 2 : 4) * Math.pow(2, melody[s] / 12.0);
                    battleTone(mix, start, step * (variant == 0 ? 1.05 : 0.86), hz, 0.33, variant != 0);
                }
                if ((s & 1) == 0 || (variant != 0 && s % 4 == 3)) {
                    battleTone(mix, start, step * 0.91, bass, 0.42, true);
                }
                boolean kick = s == 0 || s == 8 || switch (variant) {
                    case 0 -> s == 6 || s == 14;
                    case 1 -> (s & 1) == 0 || (bar == 1 && s >= 13);
                    default -> s == 3 || s == 6 || s == 11 || s == 14;
                };
                if (kick) battleDrum(mix, start, 0, noise);
                if (s == 4 || s == 12 || (variant == 1 && bar == 1 && s == 15)) battleDrum(mix, start, 1, noise);
                if ((s & 1) == 1 || variant == 2) battleDrum(mix, start, 2, noise);
            }
        }
        return normalizePcm(mix, 0.83);
    }

    private static void battleTone(double[] mix, int start, double length, double hz, double gain, boolean grit) {
        for (int i = 0; i < length * SAMPLE_RATE; i++) {
            double t = i / (double) SAMPLE_RATE;
            double phase = 2 * Math.PI * hz * t;
            double wave = Math.sin(phase) + 0.32 * Math.sin(3 * phase) + 0.14 * Math.sin(5 * phase);
            if (grit) wave = 0.72 * wave + 0.32 * Math.sin(2 * phase) + 0.18 * Math.sin(4.03 * phase);
            double env = Math.min(1, t / 0.004) * Math.min(1, (length - t) / 0.014) * Math.exp(-4 * t);
            mix[(start + i) % mix.length] += gain * wave * env;
        }
    }

    private static void battleDrum(double[] mix, int start, int drum, Random noise) {
        double length = drum == 0 ? 0.19 : drum == 1 ? 0.14 : 0.048;
        double phase = 0;
        double previous = 0;
        for (int i = 0; i < length * SAMPLE_RATE; i++) {
            double t = i / (double) SAMPLE_RATE;
            double sample;
            if (drum == 0) {
                phase += 2 * Math.PI * (44 + 96 * Math.exp(-35 * t)) / SAMPLE_RATE;
                sample = 0.72 * Math.sin(phase) * Math.exp(-15 * t);
            } else {
                double white = noise.nextDouble() * 2 - 1;
                double bright = white - previous * 0.8;
                previous = white;
                sample = drum == 1 ? (0.25 * bright + 0.18 * Math.sin(2 * Math.PI * 182 * t)) * Math.exp(-27 * t)
                        : 0.09 * bright * Math.exp(-68 * t);
            }
            double env = Math.min(1, t / 0.002) * Math.min(1, (length - t) / 0.015);
            mix[(start + i) % mix.length] += sample * env;
        }
    }

    private static byte[] normalizePcm(double[] mix, double gain) {
        double peak = 0.0001;
        for (double sample : mix) peak = Math.max(peak, Math.abs(sample));
        byte[] pcm = new byte[mix.length * 2];
        for (int i = 0; i < mix.length; i++) {
            int sample = (int) (gain * Short.MAX_VALUE * Math.tanh(1.25 * mix[i] / peak) / Math.tanh(1.25));
            pcm[2 * i] = (byte) sample;
            pcm[2 * i + 1] = (byte) (sample >> 8);
        }
        return pcm;
    }

    private static byte[] synthBossIntro(double seconds, double amp) {
        int samples = (int) (SAMPLE_RATE * seconds);
        double[] ringHz = {392.0, 587.0, 941.0, 1386.0, 2093.0};
        double[] stabHz = {55.0, 82.4, 110.0};
        double[] raw = new double[samples];
        double sweepPhase = 0;
        double peak = 0.0001;
        for (int i = 0; i < samples; i++) {
            double sec = i / SAMPLE_RATE;
            double t = i / (double) samples;
            double dropHz = 34.0 + 86.0 * Math.exp(-sec * 5.0);
            sweepPhase += 2.0 * Math.PI * dropHz / SAMPLE_RATE;
            double drop = Math.sin(sweepPhase) * Math.exp(-sec * 2.2);
            double stab = 0;
            for (double f : stabHz) {
                stab += Math.signum(Math.sin(2.0 * Math.PI * f * sec)) * Math.exp(-sec * 3.4);
            }
            double ring = 0;
            for (int k = 0; k < ringHz.length; k++) {
                ring += Math.sin(2.0 * Math.PI * ringHz[k] * sec) * Math.exp(-sec * (4.0 + k * 1.6)) / (1.0 + k * 0.45);
            }
            double white = Math.random() * 2.0 - 1.0;
            double crash = white * Math.exp(-sec * 9.0) * 0.7 + white * Math.exp(-sec * 2.4) * 0.15;
            double attack = Math.min(1.0, sec / 0.012);
            double tail = Math.pow(Math.max(0.0, 1.0 - t), 0.6);
            double v = (drop * 0.85 + stab * 0.16 + ring * 0.32 + crash * 0.35) * attack * tail;
            raw[i] = v;
            if (Math.abs(v) > peak) peak = Math.abs(v);
        }
        byte[] out = new byte[samples * 2];
        for (int i = 0; i < samples; i++) {
            double v = (raw[i] / peak) * amp;
            v = Math.tanh(v * 1.3) / Math.tanh(1.3);
            short val = (short) (Math.max(-1.0, Math.min(1.0, v)) * Short.MAX_VALUE);
            out[i * 2] = (byte) (val & 0xFF);
            out[i * 2 + 1] = (byte) ((val >> 8) & 0xFF);
        }
        return out;
    }

    private static byte[] synthWhoosh(double seconds, double amp) {
        int samples = (int) (SAMPLE_RATE * seconds);
        byte[] out = new byte[samples * 2];
        double lp1 = 0;
        double lp2 = 0;
        for (int i = 0; i < samples; i++) {
            double t = i / (double) samples;
            double white = Math.random() * 2.0 - 1.0;
            double cutoff = 0.05 + 0.48 * Math.sin(Math.PI * t);
            lp1 += (white - lp1) * cutoff;
            lp2 += (lp1 - lp2) * cutoff;
            double env = Math.pow(Math.sin(Math.PI * t), 1.35);
            double v = Math.tanh((lp1 - lp2 * 0.35) * env * 5.0) * amp;
            short val = (short) (Math.max(-1.0, Math.min(1.0, v)) * Short.MAX_VALUE);
            out[i * 2] = (byte) (val & 0xFF);
            out[i * 2 + 1] = (byte) ((val >> 8) & 0xFF);
        }
        return out;
    }

    private static byte[] synthSlash(double seconds, double amp) {
        int samples = (int) (SAMPLE_RATE * seconds);
        byte[] out = new byte[samples * 2];
        double hp = 0;
        double lp = 0;
        for (int i = 0; i < samples; i++) {
            double t = i / (double) samples;
            double sec = i / SAMPLE_RATE;
            double white = Math.random() * 2.0 - 1.0;
            lp += (white - lp) * 0.55;
            hp = lp - hp * 0.35;
            double env = Math.pow(Math.sin(Math.PI * Math.min(1.0, t * 1.08)), 1.15);
            double ring = Math.sin(2.0 * Math.PI * (2100.0 - 1300.0 * t) * sec) * Math.exp(-t * 5.5) * 0.4;
            double v = Math.tanh((hp * env * 1.3 + ring) * 2.4) * amp;
            short val = (short) (Math.max(-1.0, Math.min(1.0, v)) * Short.MAX_VALUE);
            out[i * 2] = (byte) (val & 0xFF);
            out[i * 2 + 1] = (byte) ((val >> 8) & 0xFF);
        }
        return out;
    }

    private static byte[] synthImpact(double seconds, double amp) {
        int samples = (int) (SAMPLE_RATE * seconds);
        double[] raw = new double[samples];
        double phase = 0;
        double lp = 0;
        double peak = 0.0001;
        for (int i = 0; i < samples; i++) {
            double sec = i / SAMPLE_RATE;
            double f = 38.0 + 120.0 * Math.exp(-sec * 12.0);
            phase += (2.0 * Math.PI * f) / SAMPLE_RATE;
            double boom = Math.sin(phase) * Math.exp(-sec * 6.5);
            double white = Math.random() * 2.0 - 1.0;
            lp += (white - lp) * 0.35;
            double crack = lp * Math.exp(-sec * 26.0) * 1.2 + white * Math.exp(-sec * 60.0) * 0.5;
            double clang = (Math.sin(2.0 * Math.PI * 920.0 * sec)
                    + 0.7 * Math.sin(2.0 * Math.PI * 1385.0 * sec)
                    + 0.5 * Math.sin(2.0 * Math.PI * 2210.0 * sec)) * Math.exp(-sec * 7.0) * 0.18;
            double v = (boom + crack * 0.8 + clang) * Math.min(1.0, sec / 0.004);
            raw[i] = v;
            if (Math.abs(v) > peak) peak = Math.abs(v);
        }
        byte[] out = new byte[samples * 2];
        for (int i = 0; i < samples; i++) {
            double v = Math.tanh((raw[i] / peak) * amp * 1.25) / Math.tanh(1.25);
            short val = (short) (Math.max(-1.0, Math.min(1.0, v)) * Short.MAX_VALUE);
            out[i * 2] = (byte) (val & 0xFF);
            out[i * 2 + 1] = (byte) ((val >> 8) & 0xFF);
        }
        return out;
    }

    private static byte[] synthClash(double seconds, double amp) {
        int samples = (int) (SAMPLE_RATE * seconds);
        double[] raw = new double[samples];
        double[] partials = {523.0, 784.0, 1046.5, 1568.0, 2093.0, 3136.0, 4186.0};
        double sweepPhase = 0;
        double peak = 0.0001;
        for (int i = 0; i < samples; i++) {
            double sec = i / SAMPLE_RATE;
            double t = i / (double) samples;
            double ring = 0;
            for (int k = 0; k < partials.length; k++) {
                ring += Math.sin(2.0 * Math.PI * partials[k] * sec + k * 0.7)
                        * Math.exp(-sec * (3.2 + k * 1.4)) / (1.0 + k * 0.5);
            }
            double riseHz = 220.0 + 660.0 * smoothUnit(t);
            sweepPhase += (2.0 * Math.PI * riseHz) / SAMPLE_RATE;
            double mid = (t - 0.35) / 0.32;
            double rise = Math.sin(sweepPhase) * Math.exp(-mid * mid) * 0.55;
            double white = Math.random() * 2.0 - 1.0;
            double hiss = white * Math.exp(-sec * 14.0) * 0.45;
            double v = (ring * 0.8 + rise + hiss) * Math.min(1.0, sec / 0.006);
            raw[i] = v;
            if (Math.abs(v) > peak) peak = Math.abs(v);
        }
        byte[] out = new byte[samples * 2];
        for (int i = 0; i < samples; i++) {
            double v = Math.tanh((raw[i] / peak) * amp * 1.2) / Math.tanh(1.2);
            short val = (short) (Math.max(-1.0, Math.min(1.0, v)) * Short.MAX_VALUE);
            out[i * 2] = (byte) (val & 0xFF);
            out[i * 2 + 1] = (byte) ((val >> 8) & 0xFF);
        }
        return out;
    }

    private static double smoothUnit(double x) {
        double c = Math.max(0.0, Math.min(1.0, x));
        return c * c * (3.0 - 2.0 * c);
    }

    private static byte[] synthAmbientLoop(double[] chord, double[] arp, double padGain, double arpGain,
                                           double percGain, double seconds) {
        int samples = (int) (SAMPLE_RATE * seconds);
        double[] mix = new double[samples];
        for (int c = 0; c < chord.length; c++) {
            double cycles = Math.max(1, Math.round(chord[c] * seconds));
            double f = cycles / seconds;
            double lfoCycles = 1 + (c % 3);
            double lfoPhase = c * 1.3;
            double gain = padGain * (c == 0 ? 0.52 : (c == 1 ? 0.34 : 0.22));
            for (int i = 0; i < samples; i++) {
                double sec = i / SAMPLE_RATE;
                double lfo = 0.7 + 0.3 * Math.sin(2.0 * Math.PI * lfoCycles * sec / seconds + lfoPhase);
                double w = Math.sin(2.0 * Math.PI * f * sec) + 0.16 * Math.sin(2.0 * Math.PI * 2.0 * f * sec);
                mix[i] += w * gain * lfo;
            }
        }
        if (arp != null && arp.length > 0 && arpGain > 0) {
            int steps = (int) Math.round(seconds / 0.4);
            double noteSpan = seconds / steps;
            int[] pattern = {0, 2, 1, 3, 2, 4, 3, 1, 0, 2, 4, 5, 3, 2, 1, 0};
            for (int s = 0; s < steps; s++) {
                double f = arp[pattern[s % pattern.length] % arp.length];
                int start = (int) Math.round(s * noteSpan * SAMPLE_RATE);
                int len = (int) (Math.min(1.1, noteSpan * 2.4) * SAMPLE_RATE);
                for (int j = 0; j < len; j++) {
                    double tt = j / (double) SAMPLE_RATE;
                    double env = Math.min(1.0, tt / 0.006) * Math.exp(-tt * 5.2);
                    double w = Math.sin(2.0 * Math.PI * f * tt)
                            + 0.3 * Math.sin(2.0 * Math.PI * f * 2.0 * tt) * Math.exp(-tt * 9.0);
                    mix[(start + j) % samples] += w * env * arpGain;
                }
            }
        }
        if (percGain > 0) {
            int beats = 8;
            double beatLen = seconds / beats;
            int thumpLen = (int) (0.45 * SAMPLE_RATE);
            double[] thump = new double[thumpLen];
            for (int j = 0; j < thumpLen; j++) {
                double tt = j / (double) SAMPLE_RATE;
                double f = 42.0 + 36.0 * Math.exp(-tt * 18.0);
                thump[j] = Math.sin(2.0 * Math.PI * f * tt) * Math.exp(-tt * 7.0);
            }
            for (int b = 0; b < beats; b++) {
                int start = (int) Math.round(b * beatLen * SAMPLE_RATE);
                double accent = (b % 4 == 0) ? 1.0 : 0.55;
                for (int j = 0; j < thumpLen; j++) {
                    mix[(start + j) % samples] += thump[j] * accent * percGain;
                }
            }
        }
        double peak = 0.0001;
        for (int i = 0; i < samples; i++) {
            if (Math.abs(mix[i]) > peak) peak = Math.abs(mix[i]);
        }
        double norm = 0.85 / peak;
        byte[] out = new byte[samples * 2];
        for (int i = 0; i < samples; i++) {
            double v = Math.tanh(mix[i] * norm * 1.2) / Math.tanh(1.2);
            short val = (short) (Math.max(-1.0, Math.min(1.0, v * 0.8)) * Short.MAX_VALUE);
            out[i * 2] = (byte) (val & 0xFF);
            out[i * 2 + 1] = (byte) ((val >> 8) & 0xFF);
        }
        return out;
    }
}
