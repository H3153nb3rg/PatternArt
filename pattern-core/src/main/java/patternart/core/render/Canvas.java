package patternart.core.render;

/** Zeichenfläche in Pixeln; umgesetzt für Java2D (Export), Processing (Vorschau) und später Android. */
public interface Canvas {

    void clear(int argb);

    /**
     * @param argb    Farbe
     * @param widthPx Strichstärke in Pixeln
     * @param dashPx  Strichmuster in Pixeln oder {@code null} für durchgezogen
     */
    void stroke(int argb, double widthPx, double[] dashPx);

    void line(double x1, double y1, double x2, double y2);

    void circle(double cx, double cy, double r);
}
