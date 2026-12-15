package patternart.desktop;

/** Schneller Weichzeichner: mehrfacher Kastenfilter, nähert einen Gaußfilter an. */
final class Blur {

    private Blur() {
    }

    /** Weichzeichnen eines Graustufenbildes an Ort und Stelle. */
    static void box(byte[] px, int w, int h, int radius, int passes) {
        int[] buf = new int[Math.max(w, h)];
        int[] tmp = new int[Math.max(w, h)];
        for (int p = 0; p < passes; p++) {
            for (int y = 0; y < h; y++) {
                int row = y * w;
                for (int x = 0; x < w; x++) {
                    buf[x] = px[row + x] & 0xff;
                }
                line(buf, tmp, w, radius);
                for (int x = 0; x < w; x++) {
                    px[row + x] = (byte) tmp[x];
                }
            }
            for (int x = 0; x < w; x++) {
                for (int y = 0; y < h; y++) {
                    buf[y] = px[y * w + x] & 0xff;
                }
                line(buf, tmp, h, radius);
                for (int y = 0; y < h; y++) {
                    px[y * w + x] = (byte) tmp[y];
                }
            }
        }
    }

    private static void line(int[] in, int[] out, int n, int r) {
        int div = 2 * r + 1;
        int sum = 0;
        for (int i = -r; i <= r; i++) {
            sum += in[Math.min(n - 1, Math.max(0, i))];
        }
        for (int i = 0; i < n; i++) {
            out[i] = sum / div;
            int add = in[Math.min(n - 1, i + r + 1)];
            int rem = in[Math.max(0, i - r)];
            sum += add - rem;
        }
    }
}
