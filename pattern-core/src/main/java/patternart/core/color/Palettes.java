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

    /** Mogulische Steinintarsie wie in Sikandra: roter Sandstein, weißer Marmor, schwarzer und gelber Stein. */
    public static Palette sandstone() {
        return new Palette("sandstein", "#8E3B25", "#F3EEE6", "#4E2016",
                List.of("#9C4127", "#B5583A", "#7E3220", "#1E1B1A", "#C9A27A", "#A84B2E"),
                List.of("#D8B25A", "#E2C77E", "#C99A3C", "#3A3532", "#EADBB0", "#D4A94E"));
    }

    /** Timuridische Fliesen aus Samarkand und Buchara: Türkis, Kobalt, Weiß auf Ziegel. */
    public static Palette timurid() {
        return new Palette("timuriden", "#B07A4F", "#F1ECE0", "#3A2A1F",
                List.of("#1E8FA0", "#1B3F8A", "#B07A4F", "#F1ECE0", "#2FB3B0", "#D2A85A"),
                List.of("#46B8C4", "#3A63B8", "#C9956A", "#FFFFFF", "#6FD0CC", "#E6C47E"));
    }

    /** Osmanische Iznik-Fliesen wie in der Rustem-Pasa-Moschee: Kobalt, Türkis, Tomatenrot, Grün auf Weiß. */
    public static Palette iznik() {
        return new Palette("iznik", "#1E3D8F", "#F7F4EC", "#1C2E6B",
                List.of("#1E3D8F", "#2AA3B5", "#C0392B", "#2E7D4F", "#F7F4EC", "#5B8BD0"),
                List.of("#3A5DB8", "#4FC3D2", "#DC5A45", "#4AA06C", "#FFFFFF", "#86AEE6"));
    }

    /**
     * Holzgitter (Pandschara, Jali): Die Bänder sind die Holzstege, alle Felder sind Durchbrüche.
     * Gedacht für die Darstellung mit Bändern.
     */
    public static Palette lattice() {
        return new Palette("gitter", "#17120E", "#B98A55", "#5E4026",
                List.of("#17120E", "#17120E", "#17120E", "#17120E", "#17120E", "#17120E"),
                List.of("#F2D9A0", "#F2D9A0", "#F2D9A0", "#F2D9A0", "#F2D9A0", "#F2D9A0"));
    }

    /** Blau-weiße Fliesen wie in Thatta (Sindh): Kobalt und Türkis auf Weiß. */
    public static Palette blueWhite() {
        return new Palette("blau-weiss", "#F6F4EE", "#F6F4EE", "#1A2F6E",
                List.of("#1F4AA8", "#F6F4EE", "#3FA0C8", "#14306E", "#BFD6EE", "#2E6CC2"),
                List.of("#2E63CC", "#FFFFFF", "#68C0E0", "#24489A", "#DCEAF8", "#4C8AE0"));
    }

    /** Pietra dura wie am Grab des Itimad-ud-Daula: weißer Marmor mit Farbsteinen. */
    public static Palette marbleInlay() {
        return new Palette("marmor", "#F2EFE8", "#2A2522", "#2A2522",
                List.of("#F2EFE8", "#B5462F", "#C9A24A", "#3E6B4F", "#E6DFD2", "#5A4A6E"),
                List.of("#FFFFFF", "#D2603F", "#E2BE62", "#55886A", "#F2ECE0", "#7A6A92"));
    }

    /** Mamlukische Koran-Illumination: Gold und Lapislazuli, dazu Rot und Grün. */
    public static Palette goldLapis() {
        return new Palette("gold-lapis", "#1B2A6B", "#D4AF5A", "#6E5320",
                List.of("#1B2A6B", "#F3E9CF", "#2F4FA8", "#B23A2A", "#2E6A4F", "#E0C277"),
                List.of("#2B3E94", "#FFF6DE", "#4A6CC8", "#D0503C", "#3F8A66", "#F0D896"));
    }

    /** Gebrannter Ziegel Ton in Ton, Bänder als hellere geschnittene Ziegel (Kharraqan, Mustansiriya). */
    public static Palette brick() {
        return new Palette("ziegel", "#B8714A", "#E2AE7C", "#6B3A22",
                List.of("#B8714A", "#A8623F", "#C17C51", "#B06A45"),
                List.of("#C98A5E", "#B9744C", "#D08F62", "#C17C51"));
    }

    /** Banna'i: meist unglasierter Ziegel, dazwischen Türkis und Kobalt glasiert (Herat, Samarkand). */
    public static Palette bannai() {
        return new Palette("bannai", "#B8714A", "#2FA7B0", "#1B3F8A",
                List.of("#1B3F8A", "#B8714A", "#B8714A", "#C9874F", "#B8714A", "#1E8FA0"),
                List.of("#2A55B0", "#C9874F", "#C9874F", "#E0A86A", "#C9874F", "#3BB7C0"));
    }

    public static List<Palette> presets() {
        return List.of(zellij(), isfahan(), earth(), sandstone(), timurid(), iznik(), lattice(),
                blueWhite(), marbleInlay(), goldLapis(), brick(), bannai());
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
