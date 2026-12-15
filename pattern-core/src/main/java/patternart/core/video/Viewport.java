package patternart.core.video;

import patternart.core.geom.Vec2;

/**
 * Bildausschnitt des Videos in Seitenkoordinaten (mm) und die Umrechnung in Pixel.
 *
 * @param x       linker Rand in mm
 * @param y       oberer Rand in mm
 * @param widthMm Breite in mm
 * @param pxPerMm Pixel je Millimeter
 */
public record Viewport(double x, double y, double widthMm, double heightMm, double pxPerMm) {

    /** Größter Ausschnitt im Seitenverhältnis des Videos, mittig, geteilt durch {@code zoom}. */
    public static Viewport of(double pageW, double pageH, int widthPx, int heightPx, double zoom) {
        double aspect = (double) widthPx / heightPx;
        double w = Math.min(pageW, pageH * aspect) / Math.max(1, zoom);
        double h = w / aspect;
        return new Viewport((pageW - w) / 2, (pageH - h) / 2, w, h, widthPx / w);
    }

    public Vec2 center() {
        return new Vec2(x + widthMm / 2, y + heightMm / 2);
    }

    /** Verschiebung in Pixeln für den Renderer. */
    public double offsetX() {
        return -x * pxPerMm;
    }

    public double offsetY() {
        return -y * pxPerMm;
    }

    /** Liegt der Punkt höchstens {@code marginMm} außerhalb? */
    public boolean near(Vec2 p, double marginMm) {
        return p.x() >= x - marginMm && p.x() <= x + widthMm + marginMm
                && p.y() >= y - marginMm && p.y() <= y + heightMm + marginMm;
    }
}
