package com.minefield.audio;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

/** Trộn tối đa bốn hiệu ứng ngắn và một track. Mọi thao tác Java Sound nằm trên worker duy nhất. */
public final class AudioManager implements AutoCloseable {
    public enum Effect {
        UI, OPEN, FLAG, UNFLAG, STEP, MINE, HURT, SHIELD, HEAL, PICKUP, DOOR, ITEM, WARNING,
        TIMEOUT, WIN, LOSS, REWARD
    }
    public enum Scene {
        MENU("menu"), ADVENTURE("adventure"), BOARD(null), REPLAY(null), SILENT(null);
        final String track;
        Scene(String track) { this.track = track; }
    }

    record Sample(AudioFormat format, byte[] pcm) {}
    interface Voice extends AutoCloseable {
        boolean playing();
        void play(float gain, boolean loop) throws LineUnavailableException;
        void volume(float gain) throws LineUnavailableException;
        void stop();
        @Override void close();
    }
    @FunctionalInterface interface Device { Voice open(Sample sample) throws LineUnavailableException; }

    static final int MAX_EFFECTS = 4;
    private static final Logger LOG = Logger.getLogger(AudioManager.class.getName());
    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> new Thread(task, "Minefield-Audio"));
    private final Semaphore queued = new Semaphore(24);
    private final Device device;
    private final Map<String, Sample> samples = new HashMap<>();
    private final Set<String> missing = new HashSet<>();
    private final Map<Effect, Voice> voices = new EnumMap<>(Effect.class);
    private volatile AudioSettings settings = AudioSettings.DEFAULT;
    private Scene scene = Scene.SILENT;
    private Voice music;
    private boolean unavailable;
    private volatile boolean closed;

    public AudioManager() { this(JavaVoice::new); }
    AudioManager(Device device) { this.device = device; }

    /** Áp dụng mute ngay cho yêu cầu mới, rồi cập nhật các line đang hoạt động trên worker. */
    public void settings(AudioSettings value) {
        settings = java.util.Objects.requireNonNull(value);
        submit(() -> {
            float gain = settings.effectGain();
            for (var voice : voices.values()) {
                if (gain == 0) voice.stop();
                else if (voice.playing()) voice.volume(gain);
            }
            updateMusic();
        });
    }

    /** Chuyển nhạc và dọn cue của màn trước. */
    public void scene(Scene next) {
        submit(() -> {
            if (scene == next) return;
            voices.values().forEach(Voice::stop);
            if (music != null) {
                music.close();
                music = null;
            }
            scene = next;
            updateMusic();
        });
    }

    /** Cue dồn dập được giới hạn ở cả hàng đợi lẫn số line đang phát. */
    public void play(Effect effect) {
        if (settings.effectGain() == 0 || !queued.tryAcquire()) return;
        if (!submit(() -> {
            try {
                float gain = settings.effectGain();
                if (closed || unavailable || gain == 0 || voices.values().stream().filter(Voice::playing).count() >= MAX_EFFECTS)
                    return;
                var voice = voices.get(effect);
                if (voice == null) {
                    voice = voice(effect.name().toLowerCase(java.util.Locale.ROOT));
                    if (voice == null) return;
                    voices.put(effect, voice);
                }
                if (!voice.playing()) voice.play(gain, false);
            } finally {
                queued.release();
            }
        })) queued.release();
    }

    private void updateMusic() throws LineUnavailableException {
        float gain = settings.musicGain();
        if (gain == 0 || scene.track == null || unavailable || closed) {
            if (music != null) music.stop();
            return;
        }
        if (music == null) music = voice(scene.track);
        if (music != null) {
            if (music.playing()) music.volume(gain);
            else music.play(gain, true);
        }
    }

    private Voice voice(String key) throws LineUnavailableException {
        if (missing.contains(key)) return null;
        var sample = samples.get(key);
        if (sample == null) {
            try {
                sample = load(key);
                samples.put(key, sample);
            } catch (IOException | UnsupportedAudioFileException invalid) {
                missing.add(key);
                LOG.log(Level.WARNING, "Audio resource " + key, invalid);
                return null;
            }
        }
        return device.open(sample);
    }

    static Sample load(String key) throws IOException, UnsupportedAudioFileException {
        var raw = AudioManager.class.getResourceAsStream("/audio/" + key + ".wav");
        if (raw == null) throw new IOException("Missing packaged PCM");
        try (var buffered = new BufferedInputStream(raw); var input = AudioSystem.getAudioInputStream(buffered)) {
            var format = input.getFormat();
            if (!AudioFormat.Encoding.PCM_SIGNED.equals(format.getEncoding()) || format.getSampleSizeInBits() != 16
                    || format.getChannels() != 1 || format.isBigEndian())
                throw new UnsupportedAudioFileException("Expected signed mono PCM16 little-endian");
            return new Sample(format, input.readAllBytes());
        }
    }

    @FunctionalInterface private interface Work { void run() throws LineUnavailableException; }

    private synchronized boolean submit(Work command) {
        if (closed) return false;
        worker.execute(() -> {
            try {
                command.run();
            } catch (LineUnavailableException | RuntimeException | LinkageError failure) {
                if (!unavailable) {
                    LOG.log(Level.INFO, "Java Sound device unavailable: {0}", failure.toString());
                    LOG.log(Level.FINE, "Java Sound device details", failure);
                }
                unavailable = true;
                release();
            }
        });
        return true;
    }

    private void release() {
        if (music != null) closeLine(music);
        music = null;
        voices.values().forEach(AudioManager::closeLine);
        voices.clear();
    }

    private static void closeLine(Voice voice) {
        try { voice.close(); }
        catch (RuntimeException failure) { LOG.log(Level.FINE, "Audio line cleanup", failure); }
    }

    /** Trả về ngay, worker đóng các Clip rồi kết thúc. */
    @Override public synchronized void close() {
        if (closed) return;
        closed = true;
        worker.execute(() -> { release(); samples.clear(); missing.clear(); });
        worker.shutdown();
    }

    void awaitIdle() throws Exception { worker.submit(() -> {}).get(5, TimeUnit.SECONDS); }
    boolean awaitClosed() throws InterruptedException { return worker.awaitTermination(5, TimeUnit.SECONDS); }

    private static final class JavaVoice implements Voice {
        private final Sample sample;
        private Clip line;
        private boolean hardwareGain, loop;
        private float renderedGain = 1;
        private long until;

        JavaVoice(Sample sample) throws LineUnavailableException {
            this.sample = sample;
            open(sample.pcm());
            hardwareGain = line.isControlSupported(FloatControl.Type.MASTER_GAIN);
        }

        private void open(byte[] pcm) throws LineUnavailableException {
            Clip next = AudioSystem.getClip();
            try {
                next.open(sample.format(), pcm, 0, pcm.length);
                line = next;
            } catch (LineUnavailableException | RuntimeException failure) {
                next.close();
                throw failure;
            }
        }

        @Override public boolean playing() {
            return line != null && (loop || until != 0 && System.nanoTime() - until < 0);
        }

        @Override public void play(float gain, boolean repeating) throws LineUnavailableException {
            stop();
            volume(gain);
            line.setFramePosition(0);
            loop = repeating;
            if (loop) line.loop(Clip.LOOP_CONTINUOUSLY);
            else {
                until = System.nanoTime() + TimeUnit.MICROSECONDS.toNanos(line.getMicrosecondLength());
                line.start();
            }
        }

        @Override public void volume(float gain) throws LineUnavailableException {
            if (hardwareGain) {
                var control = (FloatControl) line.getControl(FloatControl.Type.MASTER_GAIN);
                float db = (float) (20 * Math.log10(Math.max(gain, .00001f)));
                control.setValue(Math.max(control.getMinimum(), Math.min(control.getMaximum(), db)));
            } else if (gain != renderedGain) {
                // Mixer không có gain phần cứng. Giữ PCM nguồn và chỉ tái nạp khi mức âm lượng đổi.
                int position = line.getFramePosition();
                boolean active = playing();
                line.close();
                line = null;
                open(scaled(sample.pcm(), gain));
                renderedGain = gain;
                if (active) {
                    line.setFramePosition(Math.min(position, Math.max(0, line.getFrameLength() - 1)));
                    if (loop) line.loop(Clip.LOOP_CONTINUOUSLY);
                    else line.start();
                }
            }
        }

        static byte[] scaled(byte[] source, float gain) {
            byte[] pcm = new byte[source.length];
            for (int i = 0; i < source.length; i += 2) {
                int sample = (short) ((source[i] & 255) | (source[i + 1] << 8));
                int value = Math.round(sample * gain);
                pcm[i] = (byte) value;
                pcm[i + 1] = (byte) (value >> 8);
            }
            return pcm;
        }

        @Override public void stop() {
            until = 0;
            loop = false;
            if (line != null) line.stop();
        }

        @Override public void close() {
            if (line != null) {
                line.close();
                line = null;
            }
        }
    }
}
