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

    /**
     * Langes Girih-Sechseck (Winkel 72, 144, 144, 72, 144, 144) mit Kantenlänge 1.
     * Die Längsachse zeigt in Richtung {@code axis}, die beiden mittleren Kanten liegen parallel dazu.
     */
    public static Polygon girihHexagon(Vec2 center, double axis) {
        double w = Math.sin(Math.toRadians(36));
        double h = 0.5 + Math.cos(Math.toRadians(36));
        Vec2[] pts = {new Vec2(-0.5, -w), new Vec2(0.5, -w), new Vec2(h, 0),
                new Vec2(0.5, w), new Vec2(-0.5, w), new Vec2(-h, 0)};
        List<Vec2> out = new java.util.ArrayList<>();
        double c = Math.cos(axis), s = Math.sin(axis);
        for (Vec2 p : pts) {
            out.add(center.add(new Vec2(p.x() * c - p.y() * s, p.x() * s + p.y() * c)));
        }
        return new Polygon(out);
    }

    /**
     * Zehnecke, die über lange Sechsecke verbunden sind (Girih-Kacheln). Grundlage vieler persischer und
     * osmanischer 10er-Muster, etwa der Vorlage "Tan David / Rustem Pasa".
     */
    public static Tiling decagonHexagon() {
        double w = 2 * Math.sin(Math.toRadians(36));
        double l = 2 * apothem(10) + w;
        Vec2 a = new Vec2(l, 0), b = Vec2.polar(l, 2 * Math.PI / 5);
        return new Tiling("zehneck-sechseck", "Girih: Zehnecke und Sechsecke", a, b,
                List.of(Polygon.regular(10, Vec2.ZERO, 1, 0),
                        girihHexagon(a.mul(0.5), Math.PI / 2),
                        girihHexagon(b.mul(0.5), 2 * Math.PI / 5 + Math.PI / 2)),
                40, 80, 54, true);
    }

    /**
     * 24-Ecke, die sich an jeder vierten Kante berühren (Sechseckgitter), mit dreieckigen Zwischenfeldern:
     * 24er-Rosetten wie in marokkanischen Zellij, etwa am Mausoleum Moulay Ismail.
     */
    public static Tiling twentyFour() {
        double d = 2 * apothem(24);
        return new Tiling("vierundzwanzig", "24-Ecke und Dreiecksfelder", new Vec2(d, 0), Vec2.polar(d, Math.PI / 3),
                List.of(Polygon.regular(24, Vec2.ZERO, 1, 0)), 40, 80, 72);
    }

    /** 24-Ecke im Quadratgitter mit Zwölfecken in den Lücken: 24er-Rosetten mit 12er-Sternen. */
    public static Tiling twentyFourTwelve() {
        double l = (apothem(24) + apothem(12)) * Math.sqrt(2);
        return new Tiling("vierundzwanzig-zwoelf", "24-Ecke und Zwölfecke", new Vec2(l, 0), new Vec2(0, l),
                List.of(Polygon.regular(24, Vec2.ZERO, 1, 0), Polygon.regular(12, new Vec2(l / 2, l / 2), 1, Math.PI / 4)),
                40, 80, 72);
    }

    public static List<Tiling> all() {
        return List.of(square(), octagon(), hexagon(), dodecagon(), girih(), decagonHexagon(), sixteen(), twentyFour(), twentyFourTwelve());
    }

    public static Tiling byId(String id) {
        return all().stream().filter(t -> t.id().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unbekannte Kachelung: " + id));
    }
}
