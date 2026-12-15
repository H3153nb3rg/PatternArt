package patternart.core.tiling;

import patternart.core.geom.Polygon;
import patternart.core.geom.Vec2;

import java.util.ArrayList;
import java.util.List;

/**
 * Zerlegt ein Zwischenfeld einer 10er-Kachelung in die fünf Girih-Kacheln
 * (Zehneck, Fünfeck, langes Sechseck, Fliege, Raute), alle mit Kantenlänge 1.
 *
 * <p>Gesucht wird eine exakte Überdeckung: Kandidaten sind alle Lagen einer Kachel, bei denen eine ihrer Kanten
 * auf einer Kante des Feldes liegt und die Kachel ganz im Feld bleibt. Daraus wählt eine Tiefensuche überlappungsfreie
 * Kacheln, bis die Fläche aufgeht. Gibt es keine Zerlegung, bleibt das Feld, wie es ist.</p>
 */
public final class GirihFill {

    private static final double EPS = 1e-6;

    private GirihFill() {
    }

    /** Die fünf Girih-Kacheln in Grundlage, gegen den Uhrzeigersinn. */
    public static List<Polygon> shapes() {
        return List.of(
                Polygon.regular(10, Vec2.ZERO, 1, 0),
                Polygon.regular(5, Vec2.ZERO, 1, 0),
                Tilings.girihHexagon(Vec2.ZERO, 0),
                bowtie(),
                rhombus());
    }

    /** Fliege: Winkel 72, 72, 216, 72, 72, 216. */
    public static Polygon bowtie() {
        return walk(new double[]{72, 72, 216, 72, 72, 216});
    }

    /** Raute mit 72 und 108 Grad. */
    public static Polygon rhombus() {
        return walk(new double[]{72, 108, 72, 108});
    }

    /** Polygon aus Innenwinkeln, Kantenlänge 1. */
    private static Polygon walk(double[] interior) {
        List<Vec2> pts = new ArrayList<>();
        Vec2 p = Vec2.ZERO;
        double dir = 0;
        for (double a : interior) {
            pts.add(p);
            p = p.add(Vec2.polar(1, dir));
            dir += Math.toRadians(180 - a);
        }
        // Erster Winkel gehört zur zweiten Ecke; ausrichten, damit die Liste mit den Winkeln übereinstimmt
        Polygon poly = new Polygon(pts).ccw();
        Vec2 c = poly.centroid();
        return new Polygon(poly.vertices().stream().map(v -> v.sub(c)).toList());
    }

    /** true, wenn das Feld selbst eine Girih-Kachel ist (gleiche Winkelfolge, Kanten 1). */
    public static boolean isGirihTile(Polygon face) {
        String sig = signature(face);
        for (Polygon s : shapes()) {
            if (sameCycle(sig, signature(s))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Zerlegung in Girih-Kacheln oder eine leere Liste, wenn es keine gibt.
     * Ein Feld, das schon eine Girih-Kachel ist, kommt unverändert zurück.
     */
    public static List<Polygon> fill(Polygon region) {
        Polygon r = region.ccw();
        if (isGirihTile(r)) {
            return List.of(r);
        }
        for (int i = 0; i < r.size(); i++) {
            if (Math.abs(r.edge(i).length() - 1) > 1e-4) {
                return List.of();
            }
        }
        List<Polygon> cands = candidates(r);
        List<Polygon> chosen = new ArrayList<>();
        if (search(cands, 0, chosen, 0, r.signedArea())) {
            return chosen;
        }
        return List.of();
    }

    private static boolean search(List<Polygon> cands, int from, List<Polygon> chosen, double area, double target) {
        if (Math.abs(area - target) < 1e-5) {
            return true;
        }
        for (int i = from; i < cands.size(); i++) {
            Polygon c = cands.get(i);
            double a = c.signedArea();
            if (area + a > target + 1e-5) {
                continue;
            }
            boolean ok = true;
            for (Polygon o : chosen) {
                if (overlap(c, o)) {
                    ok = false;
                    break;
                }
            }
            if (!ok) {
                continue;
            }
            chosen.add(c);
            if (search(cands, i + 1, chosen, area + a, target)) {
                return true;
            }
            chosen.remove(chosen.size() - 1);
        }
        return false;
    }

    private static List<Polygon> candidates(Polygon r) {
        List<Polygon> out = new ArrayList<>();
        List<String> keys = new ArrayList<>();
        for (Polygon shape : shapes()) {
            for (int e = 0; e < r.size(); e++) {
                Vec2 p = r.vertex(e), q = r.vertex(e + 1);
                for (int k = 0; k < shape.size(); k++) {
                    Vec2 u = shape.vertex(k), v = shape.vertex(k + 1);
                    double rot = angle(q.sub(p)) - angle(v.sub(u));
                    List<Vec2> pts = new ArrayList<>();
                    for (Vec2 s : shape.vertices()) {
                        pts.add(p.add(rotate(s.sub(u), rot)));
                    }
                    Polygon t = new Polygon(pts);
                    if (!inside(t, r)) {
                        continue;
                    }
                    String key = key(t);
                    if (!keys.contains(key)) {
                        keys.add(key);
                        out.add(t);
                    }
                }
            }
        }
        // große Kacheln zuerst: weniger Teile, schnellere Suche
        out.sort((x, y) -> Double.compare(y.signedArea(), x.signedArea()));
        return out;
    }

    private static boolean inside(Polygon t, Polygon r) {
        for (Vec2 v : t.vertices()) {
            if (!r.contains(v, EPS)) {
                return false;
            }
        }
        for (Vec2 s : samples(t)) {
            if (!r.contains(s, -0.0) || onBoundary(s, r)) {
                return false;
            }
        }
        return !edgesCross(t, r);
    }

    private static boolean overlap(Polygon a, Polygon b) {
        for (Vec2 s : samples(a)) {
            if (b.contains(s, 0) && !onBoundary(s, b)) {
                return true;
            }
        }
        for (Vec2 s : samples(b)) {
            if (a.contains(s, 0) && !onBoundary(s, a)) {
                return true;
            }
        }
        return edgesCross(a, b);
    }

    private static boolean onBoundary(Vec2 p, Polygon poly) {
        for (int i = 0; i < poly.size(); i++) {
            Vec2 a = poly.vertex(i), b = poly.vertex(i + 1);
            Vec2 ab = b.sub(a);
            double t = Math.max(0, Math.min(1, p.sub(a).dot(ab) / ab.dot(ab)));
            if (a.add(ab.mul(t)).distance(p) <= EPS) {
                return true;
            }
        }
        return false;
    }

    /** Innere Prüfpunkte: Schwerpunkte der Fächerdreiecke, die im Polygon liegen, und Kantenmitten leicht nach innen. */
    private static List<Vec2> samples(Polygon p) {
        List<Vec2> out = new ArrayList<>();
        int n = p.size();
        for (int i = 0; i < n; i++) {
            for (int j = i + 2; j < n; j++) {
                if (i == 0 && j == n - 1) {
                    continue;
                }
                Vec2 c = p.vertex(i).add(p.vertex(j)).mul(0.5);
                if (p.contains(c, 0) && !onBoundary(c, p)) {
                    out.add(c);
                }
            }
        }
        for (int i = 0; i < n; i++) {
            Vec2 a = p.vertex(i), b = p.vertex(i + 1);
            Vec2 d = b.sub(a);
            Vec2 inward = new Vec2(-d.y(), d.x()).normalize().mul(0.05);
            out.add(a.add(b).mul(0.5).add(inward));
        }
        return out;
    }

    /** Echte Kreuzung zweier Kanten (nicht nur Berührung). */
    private static boolean edgesCross(Polygon a, Polygon b) {
        for (int i = 0; i < a.size(); i++) {
            Vec2 p1 = a.vertex(i), p2 = a.vertex(i + 1);
            for (int j = 0; j < b.size(); j++) {
                Vec2 q1 = b.vertex(j), q2 = b.vertex(j + 1);
                double d1 = p2.sub(p1).cross(q1.sub(p1)), d2 = p2.sub(p1).cross(q2.sub(p1));
                double d3 = q2.sub(q1).cross(p1.sub(q1)), d4 = q2.sub(q1).cross(p2.sub(q1));
                if (((d1 > EPS && d2 < -EPS) || (d1 < -EPS && d2 > EPS))
                        && ((d3 > EPS && d4 < -EPS) || (d3 < -EPS && d4 > EPS))) {
                    return true;
                }
            }
        }
        return false;
    }

    static String signature(Polygon f) {
        Polygon p = f.ccw();
        int n = p.size();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            Vec2 u = p.vertex(i - 1).sub(p.vertex(i)), v = p.vertex(i + 1).sub(p.vertex(i));
            double ang = Math.toDegrees(Math.atan2(v.cross(u), v.dot(u)));
            if (ang < 0) {
                ang += 360;
            }
            sb.append(Math.round(ang)).append(',');
        }
        return sb.toString();
    }

    private static boolean sameCycle(String a, String b) {
        if (a.length() != b.length()) {
            return false;
        }
        return ("," + a + a).contains("," + b);
    }

    private static String key(Polygon t) {
        return t.vertices().stream().map(v -> Math.round(v.x() * 1e4) + ":" + Math.round(v.y() * 1e4))
                .sorted().reduce("", (x, y) -> x + "|" + y);
    }

    private static double angle(Vec2 v) {
        return Math.atan2(v.y(), v.x());
    }

    private static Vec2 rotate(Vec2 v, double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return new Vec2(v.x() * c - v.y() * s, v.x() * s + v.y() * c);
    }
}
