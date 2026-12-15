package patternart.core.tiling;

import patternart.core.geom.Polygon;
import patternart.core.geom.Vec2;

import java.util.List;

/** Die verfügbaren Kachelungen, alle mit Kantenlänge 1. */
public final class Tilings {

    private Tilings() {
    }

    private static double apothem(int n) {
        return 1 / (2 * Math.tan(Math.PI / n));
    }

    /** Quadrate (4.4.4.4). */
    public static Tiling square() {
        return new Tiling("quadrat", "Quadrate", new Vec2(1, 0), new Vec2(0, 1),
                List.of(Polygon.regular(4, Vec2.ZERO, 1, 0)), 30, 80, 60);
    }

    /** Achtecke und Quadrate (4.8.8): klassische 8er-Sterne. */
    public static Tiling octagon() {
        double s = 1 + Math.sqrt(2);
        return new Tiling("achteck", "Achtecke und Quadrate", new Vec2(s, 0), new Vec2(0, s),
                List.of(Polygon.regular(8, Vec2.ZERO, 1, 0)), 40, 80, 67.5);
    }

    /** Sechsecke (6.6.6): 6er-Sterne. */
    public static Tiling hexagon() {
        double d = 2 * apothem(6);
        return new Tiling("sechseck", "Sechsecke", new Vec2(d, 0), Vec2.polar(d, Math.PI / 3),
                List.of(Polygon.regular(6, Vec2.ZERO, 1, 0)), 35, 80, 60);
    }

    /** Zwölfecke und Dreiecke (3.12.12): 12er-Sterne. */
    public static Tiling dodecagon() {
        double d = 2 * apothem(12);
        return new Tiling("zwoelfeck", "Zwölfecke und Dreiecke", new Vec2(d, 0), Vec2.polar(d, Math.PI / 3),
                List.of(Polygon.regular(12, Vec2.ZERO, 1, 0)), 40, 80, 70);
    }

    /** Persische Girih-Kachelung aus Zehnecken und Fliegen: 10er-Sterne. */
    public static Tiling girih() {
        double d = 2 * apothem(10);
        return new Tiling("girih", "Girih: Zehnecke und Fliegen", new Vec2(d, 0), Vec2.polar(d, 2 * Math.PI / 5),
                List.of(Polygon.regular(10, Vec2.ZERO, 1, 0)), 40, 80, 72);
    }

    /** 16-Ecke mit Achtecken dazwischen: 16er-Rosetten mit 8er-Sternen, wie in maurischen Zellij. */
    public static Tiling sixteen() {
        double l = (apothem(16) + apothem(8)) * Math.sqrt(2);
        return new Tiling("sechzehn", "16-Ecke und Achtecke", new Vec2(l, 0), new Vec2(0, l),
                List.of(Polygon.regular(16, Vec2.ZERO, 1, 0), Polygon.regular(8, new Vec2(l / 2, l / 2), 1, 0)),
                40, 80, 72);
    }

    public static List<Tiling> all() {
        return List.of(square(), octagon(), hexagon(), dodecagon(), girih(), sixteen());
    }

    public static Tiling byId(String id) {
        return all().stream().filter(t -> t.id().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unbekannte Kachelung: " + id));
    }
}
