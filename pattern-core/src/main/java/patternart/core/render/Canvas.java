package patternart.core.render;

/** Zeichenfläche in Pixeln; umgesetzt für Java2D (Export), Processing (Vorschau) und später Android. */
public interface Canvas {

    void clear(int argb);

    /**
     * @param argb    Farbe
     * @param widthPx Strichstärke in Pixeln
     * @param dashPx  Strichmuster in Pixeln oder {@code null} für durchgezogen
     * @param sharp   spitze Ecken und gerade Enden (für Bänder) statt runder
     */
    void stroke(int argb, double widthPx, double[] dashPx, boolean sharp);

    default void stroke(int argb, double widthPx, double[] dashPx) {
        stroke(argb, widthPx, dashPx, false);
    }

    void line(double x1, double y1, double x2, double y2);

    void circle(double cx, double cy, double r);

    /** Linienzug mit dem aktuellen Strich; xy = x0, y0, x1, y1, ... */
    void polyline(double[] xy, boolean closed);

    /** Gefülltes Polygon; xy = x0, y0, x1, y1, ... */
    void fillPolygon(double[] xy, int argb);
}
