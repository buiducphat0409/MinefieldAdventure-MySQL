package com.minefield.audio;

/** Cấu hình âm thanh độc lập với thiết bị và Swing. */
public record AudioSettings(boolean enabled, boolean music, int master, int effects, int background) {
    public static final AudioSettings DEFAULT = new AudioSettings(true, true, 65, 75, 35);

    public AudioSettings {
        master = clamp(master);
        effects = clamp(effects);
        background = clamp(background);
    }

    private static int clamp(int value) { return Math.max(0, Math.min(100, value)); }

    public float effectGain() { return enabled ? master * effects / 10_000f : 0; }

    public float musicGain() { return enabled && music ? master * background / 10_000f : 0; }

    public String encode() {
        return (enabled ? "1" : "0") + "," + (music ? "1" : "0") + "," + master + "," + effects + "," + background;
    }

    public static AudioSettings decode(String stored) {
        if (stored == null) return DEFAULT;
        String[] values = stored.split(",", -1);
        if (values.length != 5 || !values[0].matches("[01]") || !values[1].matches("[01]")) return DEFAULT;
        try {
            return new AudioSettings(values[0].equals("1"), values[1].equals("1"),
                    Integer.parseInt(values[2]), Integer.parseInt(values[3]), Integer.parseInt(values[4]));
        } catch (NumberFormatException invalid) {
            return DEFAULT;
        }
    }
}
