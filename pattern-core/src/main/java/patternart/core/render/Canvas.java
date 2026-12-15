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

    /** true, wenn die Zeichenfläche weiche Schattenebenen ({@link #beginMask}, {@link #endMask}) kann. */
    default boolean supportsMask() {
        return false;
    }

    /** Alles bis {@link #endMask} wird nicht sichtbar gezeichnet, sondern als Maske gesammelt (Farbe egal). */
    default void beginMask() {
    }

    /**
     * Färbt die gesammelte Maske ein, zeichnet sie weich und versetzt auf die Fläche.
     *
     * @param argb         Farbe mit Deckkraft
     * @param blurPx       Weichheit in Pixeln
     * @param dxPx         Versatz nach rechts
     * @param dyPx         Versatz nach unten
     * @param clipLines    nur innerhalb dieser Linienzüge (Breite {@code clipWidthPx}) zeichnen; {@code null} = überall
     * @param eraseLines   innerhalb dieser Linienzüge nicht zeichnen (gleiche Breite); {@code null} = nichts aussparen
     * @param clipWidthPx  Breite der Linienzüge für den Zuschnitt
     */
    default void endMask(int argb, double blurPx, double dxPx, double dyPx, java.util.List<double[]> clipLines,
                         java.util.List<double[]> eraseLines, double clipWidthPx) {
    }

    /**
     * Zeichnet bis {@link #popClip} nur innerhalb des Linienzugs mit der Breite {@code widthPx}.
     *
     * @return false, wenn die Zeichenfläche keinen Zuschnitt kann (dann wird ohne gezeichnet)
     */
    default boolean pushClip(double[] xy, double widthPx) {
        return false;
    }

    default void popClip() {
    }

    /**
     * Nur die beiden Randstreifen eines Bandes: Linienzug mit Breite {@code outerPx} ohne den inneren Streifen mit
     * Breite {@code innerPx}, in der Farbe {@code argb}, eckige Enden.
     */
    default void rails(double[] xy, double outerPx, double innerPx, int argb) {
        stroke(argb, outerPx, null, true);
        polyline(xy, false);
    }
}
