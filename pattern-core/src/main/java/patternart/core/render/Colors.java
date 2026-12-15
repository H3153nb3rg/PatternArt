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

    public static String toHex(int argb) {
        return String.format("#%06X", argb & 0xFFFFFF);
    }
}
