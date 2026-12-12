package com.minefield.audio;

import com.minefield.audio.AudioManager.Effect;
import com.minefield.audio.AudioManager.Scene;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import javax.sound.sampled.LineUnavailableException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AudioManagerTest {
    @Test void classpathContainsCompletePcmCatalog() throws Exception {
        for (var effect : Effect.values()) {
            var sample = AudioManager.load(effect.name().toLowerCase(java.util.Locale.ROOT));
            assertEquals(22_050, sample.format().getSampleRate());
            assertEquals(16, sample.format().getSampleSizeInBits());
            assertEquals(1, sample.format().getChannels());
            assertTrue(sample.pcm().length > 2_000);
            assertEquals(0, sample.pcm().length % 2);
        }
        assertTrue(AudioManager.load("menu").pcm().length > 200_000);
        assertTrue(AudioManager.load("adventure").pcm().length > 200_000);
    }

    @SuppressWarnings("resource")
	@Test void oneTrackFourEffectsLiveGainMuteAndClose() throws Exception {
        var lines = new ArrayList<FakeVoice>();
        var audio = new AudioManager(sample -> {
            var voice = new FakeVoice();
            lines.add(voice);
            return voice;
        });
        try {
            audio.settings(new AudioSettings(true, true, 80, 50, 25));
            audio.scene(Scene.MENU);
            for (Effect cue : Effect.values()) audio.play(cue);
            audio.awaitIdle();
            assertEquals(5, lines.size());
            assertEquals(1, lines.stream().filter(v -> v.loop).count());
            assertEquals(.2f, lines.get(0).gain);
            assertEquals(.4f, lines.get(1).gain);
            audio.settings(new AudioSettings(true, true, 50, 20, 40));
            audio.awaitIdle();
            assertEquals(.2f, lines.get(0).gain);
            assertEquals(.1f, lines.get(1).gain);

            audio.scene(Scene.ADVENTURE);
            audio.awaitIdle();
            assertTrue(lines.get(0).closed);
            assertEquals(1, lines.stream().filter(v -> v.active).count());
            assertTrue(lines.get(5).loop);
            audio.settings(new AudioSettings(false, true, 100, 100, 100));
            audio.play(Effect.WIN);
            audio.awaitIdle();
            assertEquals(0, lines.stream().filter(v -> v.active).count());
            assertEquals(6, lines.size());
            audio.scene(Scene.BOARD);
            audio.awaitIdle();
            assertTrue(lines.get(5).closed);
        } finally {
            audio.close();
        }
        assertTrue(audio.awaitClosed());
        assertTrue(lines.stream().allMatch(v -> v.closed));
    }

    @Test void unavailableDeviceFallsBackWithoutRepeatedLineOpen() throws Exception {
        var attempts = new AtomicInteger();
        var audio = new AudioManager(sample -> {
            attempts.incrementAndGet();
            throw new LineUnavailableException("fixture");
        });
        try {
            audio.scene(Scene.MENU);
            audio.play(Effect.WIN);
            audio.scene(Scene.ADVENTURE);
            audio.settings(AudioSettings.DEFAULT);
            audio.awaitIdle();
            assertEquals(1, attempts.get());
        } finally {
            audio.close();
        }
        assertTrue(audio.awaitClosed());
    }

    private static final class FakeVoice implements AudioManager.Voice {
        boolean active, loop, closed;
        float gain;
        @Override public boolean playing() { return active; }
        @Override public void play(float gain, boolean loop) { this.gain = gain; this.loop = loop; active = true; }
        @Override public void volume(float gain) { this.gain = gain; }
        @Override public void stop() { active = false; }
        @Override public void close() { closed = true; stop(); }
    }
}
