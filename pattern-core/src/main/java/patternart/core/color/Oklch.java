package patternart.core.color;

/**
 * Umrechnung OKLCH nach sRGB. OKLCH ist ein Farbraum, in dem gleiche Zahlenabstände ungefähr gleich
 * wahrgenommen werden; harmonische Paletten lassen sich darin mit gleichmäßigen Helligkeitsstufen bauen.
 */
public final class Oklch {

    private Oklch() {
    }

    /**
     * @param l Helligkeit 0 bis 1
     * @param c Buntheit, typisch 0 bis 0,25
     * @param h Farbton in Grad
     * @return "#RRGGBB"; liegt die Farbe außerhalb von sRGB, wird die Buntheit verringert
     */
    public static String toHex(double l, double c, double h) {
        double cc = c;
        for (int i = 0; i < 40; i++) {
            double[] rgb = toLinearSrgb(l, cc, h);
            if (inGamut(rgb)) {
                return hex(rgb);
            }
            cc *= 0.92;
        }
        return hex(toLinearSrgb(l, 0, h));
    }

    static double[] toLinearSrgb(double l, double c, double h) {
        double a = c * Math.cos(Math.toRadians(h));
        double b = c * Math.sin(Math.toRadians(h));
        double l1 = l + 0.3963377774 * a + 0.2158037573 * b;
        double m1 = l - 0.1055613458 * a - 0.0638541728 * b;
        double s1 = l - 0.0894841775 * a - 1.2914855480 * b;
        double l3 = l1 * l1 * l1, m3 = m1 * m1 * m1, s3 = s1 * s1 * s1;
        return new double[]{
                4.0767416621 * l3 - 3.3077115913 * m3 + 0.2309699292 * s3,
                -1.2684380046 * l3 + 2.6097574011 * m3 - 0.3413193965 * s3,
                -0.0041960863 * l3 - 0.7034186147 * m3 + 1.7076147010 * s3};
    }

    private static boolean inGamut(double[] rgb) {
        for (double v : rgb) {
            if (v < -1e-4 || v > 1 + 1e-4) {
                return false;
            }
        }
        return true;
    }

    private static String hex(double[] lin) {
        StringBuilder sb = new StringBuilder("#");
        for (double v : lin) {
            double x = Math.max(0, Math.min(1, v));
            double s = x <= 0.0031308 ? 12.92 * x : 1.055 * Math.pow(x, 1 / 2.4) - 0.055;
            sb.append(String.format("%02X", (int) Math.round(s * 255)));
        }
        return sb.toString();
    }
}
