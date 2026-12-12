import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

/** Sinh wav PCM gốc với JDK 17 từ thư mục gốc dự án. */
public class GenerateAudio {
    private static final int RATE = 22_050;
    private static final AudioFormat FORMAT = new AudioFormat(RATE, 16, 1, true, false);
    private static final Path ROOT = Path.of("src/main/resources/audio");

    public static void main(String[] args) throws Exception {
        Files.createDirectories(ROOT);
        effect("ui", .075, .11, new int[]{74});
        effect("open", .065, .12, new int[]{72, 79});
        effect("flag", .070, .15, new int[]{65, 77});
        effect("unflag", .065, .12, new int[]{76, 64});
        effect("step", .055, .11, new int[]{46});
        effect("mine", .075, .22, new int[]{50, 42, 34});
        effect("hurt", .080, .16, new int[]{57, 51});
        effect("shield", .070, .16, new int[]{61, 73, 78});
        effect("heal", .080, .15, new int[]{60, 64, 72});
        effect("pickup", .075, .16, new int[]{69, 76, 84});
        effect("door", .080, .15, new int[]{48, 55, 60});
        effect("item", .075, .14, new int[]{68, 74});
        effect("warning", .075, .14, new int[]{71, 0, 71});
        effect("timeout", .115, .16, new int[]{76, 70, 58});
        effect("win", .115, .16, new int[]{60, 64, 67, 72});
        effect("loss", .105, .14, new int[]{67, 63, 55});
        effect("reward", .090, .16, new int[]{67, 71, 74, 79});

        music("menu", .37, new int[]{60, 64, 67, 72, 67, 64, 62, 67, 69, 65, 64, 60, 62, 67, 64, 55},
                new int[]{48, 43, 45, 43});
        music("adventure", .33, new int[]{57, 64, 60, 69, 65, 60, 62, 65, 67, 62, 59, 62, 64, 59, 55, 64},
                new int[]{45, 41, 43, 40});
    }

    private static void effect(String name, double length, double gain, int[] notes) throws Exception {
        int frames = (int) (RATE * length);
        double[] signal = new double[frames * notes.length];
        for (int i = 0; i < notes.length; i++) note(signal, frames * i, frames, notes[i], gain, .27);
        write(name, signal);
    }

    private static void music(String name, double beat, int[] melody, int[] bass) throws Exception {
        int frames = (int) (RATE * beat);
        double[] signal = new double[frames * melody.length];
        for (int i = 0; i < melody.length; i++) {
            note(signal, frames * i, frames, melody[i], .075, .17);
            if (i % 4 == 0) note(signal, frames * i, frames * 4, bass[i / 4], .055, .07);
        }
        write(name, signal);
    }

    private static void note(double[] signal, int start, int length, int midi, double gain, double overtone) {
        if (midi == 0) return;
        double frequency = 440 * StrictMath.pow(2, (midi - 69) / 12.0);
        for (int i = 0; i < length; i++) {
            double phase = 2 * StrictMath.PI * frequency * i / RATE;
            // Mỗi nốt lên và xuống từ zero để tránh tiếng click ở biên WAV và điểm lặp.
            double envelope = Math.min(1, i / (RATE * .008)) * Math.min(1, (length - 1 - i) / (RATE * .04));
            signal[start + i] += gain * envelope * (StrictMath.sin(phase) + overtone * StrictMath.sin(2 * phase));
        }
    }

    private static void write(String name, double[] signal) throws Exception {
        byte[] pcm = new byte[signal.length * 2];
        for (int i = 0; i < signal.length; i++) {
            int sample = (int) Math.round(32767 * Math.max(-1, Math.min(1, signal[i])));
            pcm[2 * i] = (byte) sample;
            pcm[2 * i + 1] = (byte) (sample >> 8);
        }
        try (var stream = new AudioInputStream(new ByteArrayInputStream(pcm), FORMAT, signal.length)) {
            AudioSystem.write(stream, AudioFileFormat.Type.WAVE, ROOT.resolve(name + ".wav").toFile());
        }
    }
}
