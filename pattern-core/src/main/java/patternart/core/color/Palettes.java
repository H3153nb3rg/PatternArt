package patternart.core.color;

import java.util.ArrayList;
import java.util.List;

/** Historische Paletten und harmonische Paletten aus einem Grundton. */
public final class Palettes {

    private Palettes() {
    }

    /** Maurische Zellij: Kobalt, Smaragd, Ocker, Orange, Türkis, Schwarz; weiße Bänder. */
    public static Palette zellij() {
        return new Palette("zellij", "#1C1A1A", "#F2EEE6", "#2A2622",
                List.of("#1F3F8F", "#1E6B52", "#D49A2A", "#C8552B", "#3AA6A0", "#1C1A1A"),
                List.of("#2E55B8", "#3A7FC4", "#E0B04A", "#D8733F", "#5BC2BC", "#2A2D5A"));
    }

    /** Persische Fliesen aus Isfahan: Kobalt, Türkis, Ocker, Weiß. */
    public static Palette isfahan() {
        return new Palette("isfahan", "#0F1E3D", "#F4EFE2", "#0F1E3D",
                List.of("#1B3A7A", "#2C9AA8", "#C99A3C", "#F4EFE2", "#0F1E3D", "#6FB7C6"),
                List.of("#2B5AB0", "#45C0CC", "#E2B65A", "#FFFFFF", "#1B3A7A", "#9AD6E0"));
    }

    /** Erdtöne: Oliv, Ocker, Braun, Sand, mit Lavendel als Zonenfarbe. */
    public static Palette earth() {
        return new Palette("erde", "#D9CBA8", "#EFEAE0", "#3B3B3B",
                List.of("#8E9A55", "#C08B48", "#7A5534", "#D9CBA8", "#A89878", "#E8E4DA"),
                List.of("#6F72B8", "#9C9BC8", "#3E3A8C", "#C9C6E4", "#8C8AC0", "#E4E2F2"));
    }

    public static List<Palette> presets() {
        return List.of(zellij(), isfahan(), earth());
    }

    /** Farbschemata für {@link #harmonic}. */
    public static final List<String> SCHEMES = List.of("analog", "komplementaer", "triadisch", "ton-in-ton");

    /**
     * Harmonische Palette in OKLCH.
     *
     * @param scheme  analog, komplementaer, triadisch oder ton-in-ton
     * @param hue     Grundton in Grad
     * @param chroma  Buntheit, typisch 0,08 bis 0,16
     */
    public static Palette harmonic(String scheme, double hue, double chroma) {
        double[] hues;
        switch (scheme) {
            case "analog" -> hues = new double[]{hue - 30, hue - 15, hue, hue + 15, hue + 30, hue};
            case "komplementaer" -> hues = new double[]{hue, hue + 180, hue, hue + 180, hue, hue + 180};
            case "triadisch" -> hues = new double[]{hue, hue + 120, hue + 240, hue, hue + 120, hue + 240};
            case "ton-in-ton" -> hues = new double[]{hue, hue, hue, hue, hue, hue};
            default -> throw new IllegalArgumentException("Unbekanntes Farbschema: " + scheme);
        }
        double[] light = {0.42, 0.62, 0.78, 0.52, 0.70, 0.88};
        List<String> fields = new ArrayList<>();
        List<String> zone = new ArrayList<>();
        for (int i = 0; i < hues.length; i++) {
            double c = scheme.equals("ton-in-ton") ? chroma * (0.5 + 0.1 * i) : chroma;
            fields.add(Oklch.toHex(light[i], c, hues[i]));
            zone.add(Oklch.toHex(Math.min(0.95, light[i] + 0.05), c, hues[i] + 150));
        }
        return new Palette(scheme + "-" + Math.round(hue), Oklch.toHex(0.30, chroma * 0.6, hue),
                Oklch.toHex(0.96, 0.01, hue), Oklch.toHex(0.25, 0.02, hue), fields, zone);
    }
}
