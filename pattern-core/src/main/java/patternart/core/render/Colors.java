package patternart.core.render;

/** Farben als ARGB-int, geschrieben als "#RRGGBB" in JSON. */
public final class Colors {

    private Colors() {
    }

    public static int parse(String hex, double opacity) {
        String h = hex.startsWith("#") ? hex.substring(1) : hex;
        if (h.length() != 6) {
            throw new IllegalArgumentException("Farbe muss #RRGGBB sein: " + hex);
        }
        int rgb = Integer.parseInt(h, 16);
        int alpha = (int) Math.round(Math.max(0, Math.min(1, opacity)) * 255);
        return (alpha << 24) | rgb;
    }

    public static int parse(String hex) {
        return parse(hex, 1);
    }

    /** Mischt zwei Farben "#RRGGBB" im Verhältnis t (0 = a, 1 = b), Ergebnis als ARGB. */
    public static int mix(String a, String b, double t) {
        int ca = parse(a), cb = parse(b);
        double u = Math.max(0, Math.min(1, t));
        int r = (int) Math.round(((ca >> 16) & 255) * (1 - u) + ((cb >> 16) & 255) * u);
        int g = (int) Math.round(((ca >> 8) & 255) * (1 - u) + ((cb >> 8) & 255) * u);
        int bl = (int) Math.round((ca & 255) * (1 - u) + (cb & 255) * u);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    public static String toHex(int argb) {
        return String.format("#%06X", argb & 0xFFFFFF);
    }
}
