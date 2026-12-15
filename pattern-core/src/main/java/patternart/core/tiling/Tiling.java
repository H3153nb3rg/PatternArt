package patternart.core.tiling;

import patternart.core.geom.Affine;
import patternart.core.geom.Polygon;
import patternart.core.geom.Segment;
import patternart.core.geom.Vec2;
import patternart.core.graph.PlanarGraph;

import java.util.ArrayList;
import java.util.List;

/**
 * Periodische Kachelung: regelmäßige Vielecke als Keime in einer Gitterzelle.
 * Die Zwischenfelder (Dreiecke, Quadrate, Fliegen, ...) werden über den planaren Graphen automatisch bestimmt.
 *
 * @param id          Kennung in der Varianten-JSON
 * @param label       Anzeigename
 * @param a           erster Gittervektor
 * @param b           zweiter Gittervektor
 * @param seeds       regelmäßige Vielecke einer Zelle
 * @param minAngle    kleinster sinnvoller Kontaktwinkel in Grad
 * @param maxAngle    größter sinnvoller Kontaktwinkel in Grad
 * @param defaultAngle typischer Kontaktwinkel in Grad
 * @param girihFill   Zwischenfelder in Girih-Kacheln zerlegen (10er-Kachelungen)
 */
public record Tiling(String id, String label, Vec2 a, Vec2 b, List<Polygon> seeds,
                     double minAngle, double maxAngle, double defaultAngle, boolean girihFill) {

    public Tiling(String id, String label, Vec2 a, Vec2 b, List<Polygon> seeds,
                  double minAngle, double maxAngle, double defaultAngle) {
        this(id, label, a, b, seeds, minAngle, maxAngle, defaultAngle, false);
    }

    private static final java.util.Map<String, List<Polygon>> CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    /** Alle Felder, deren Schwerpunkt in der Grundzelle liegt, jeweils gegen den Uhrzeigersinn (zwischengespeichert). */
    public List<Polygon> cellFaces() {
        return CACHE.computeIfAbsent(id, k -> List.copyOf(computeCellFaces()));
    }

    private List<Polygon> computeCellFaces() {
        List<Segment> edges = new ArrayList<>();
        for (int j = -1; j <= 2; j++) {
            for (int i = -1; i <= 2; i++) {
                Affine t = Affine.translate(a.x() * i + b.x() * j, a.y() * i + b.y() * j);
                for (Polygon s : seeds) {
                    Polygon p = s.transform(t);
                    for (int k = 0; k < p.size(); k++) {
                        edges.add(p.edge(k));
                    }
                }
            }
        }
        PlanarGraph g = PlanarGraph.fromSegments(dedupe(edges), 1e-6);
        double cellArea = Math.abs(a.cross(b));
        List<Polygon> out = new ArrayList<>();
        for (Polygon f : g.faces()) {
            if (f.signedArea() > cellArea * 1.001) {
                continue;
            }
            double[] uv = latticeCoords(f.centroid());
            if (inCell(uv[0]) && inCell(uv[1])) {
                if (girihFill && !f.isRegular(1e-6)) {
                    List<Polygon> parts = GirihFill.fill(f);
                    out.addAll(parts.isEmpty() ? List.of(f) : parts);
                } else {
                    out.add(f);
                }
            }
        }
        return out;
    }

    double[] latticeCoords(Vec2 p) {
        double det = a.cross(b);
        return new double[]{p.cross(b) / det, a.cross(p) / det};
    }

    private static boolean inCell(double u) {
        double e = 1e-7;
        return u >= -e && u < 1 - e;
    }

    private static List<Segment> dedupe(List<Segment> edges) {
        List<Segment> out = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (Segment s : edges) {
            String k1 = key(s.a()), k2 = key(s.b());
            if (seen.add(k1.compareTo(k2) < 0 ? k1 + k2 : k2 + k1)) {
                out.add(s);
            }
        }
        return out;
    }

    private static String key(Vec2 v) {
        return Math.round(v.x() * 1e5) + ":" + Math.round(v.y() * 1e5);
    }
}
