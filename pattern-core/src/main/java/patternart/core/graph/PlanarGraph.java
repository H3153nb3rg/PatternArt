package patternart.core.graph;

import patternart.core.geom.Geometry;
import patternart.core.geom.Polygon;
import patternart.core.geom.Segment;
import patternart.core.geom.Vec2;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Planarer Graph aus Strecken: Schnittpunkte werden zu Knoten, die Strecken dazwischen zu Kanten.
 * Daraus lassen sich die Flächen (Felder) bestimmen; Grundlage für Zwischenfelder einer Kachelung
 * und später für die Flächengrafik.
 */
public final class PlanarGraph {

    private final double tolerance;
    private final List<Vec2> nodes = new ArrayList<>();
    private final Map<String, Integer> grid = new HashMap<>();
    private final Map<Integer, Set<Integer>> adjacency = new LinkedHashMap<>();

    public PlanarGraph(double tolerance) {
        this.tolerance = tolerance;
    }

    /** Baut den Graphen; Strecken dürfen sich kreuzen, sie werden an allen Schnittpunkten geteilt. */
    public static PlanarGraph fromSegments(List<Segment> segments, double tolerance) {
        PlanarGraph g = new PlanarGraph(tolerance);
        List<List<Double>> cuts = new ArrayList<>();
        for (int i = 0; i < segments.size(); i++) {
            List<Double> c = new ArrayList<>();
            c.add(0.0);
            c.add(1.0);
            cuts.add(c);
        }
        // Sortieren nach linkem Rand und nur Strecken mit überlappenden Umrissen prüfen (bei Kurven viele kurze Stücke)
        int n = segments.size();
        double[] minX = new double[n], maxX = new double[n], minY = new double[n], maxY = new double[n];
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) {
            Segment s = segments.get(i);
            minX[i] = Math.min(s.a().x(), s.b().x()) - tolerance;
            maxX[i] = Math.max(s.a().x(), s.b().x()) + tolerance;
            minY[i] = Math.min(s.a().y(), s.b().y()) - tolerance;
            maxY[i] = Math.max(s.a().y(), s.b().y()) + tolerance;
            order[i] = i;
        }
        java.util.Arrays.sort(order, (x, y) -> Double.compare(minX[x], minX[y]));
        for (int oi = 0; oi < n; oi++) {
            int i = order[oi];
            Segment s = segments.get(i);
            for (int oj = oi + 1; oj < n && minX[order[oj]] <= maxX[i]; oj++) {
                int j = order[oj];
                if (minY[j] > maxY[i] || maxY[j] < minY[i]) {
                    continue;
                }
                Segment t = segments.get(j);
                double[] st = segmentIntersection(s, t, tolerance);
                if (st != null) {
                    cuts.get(i).add(st[0]);
                    cuts.get(j).add(st[1]);
                }
            }
        }
        for (int i = 0; i < segments.size(); i++) {
            Segment s = segments.get(i);
            List<Double> c = cuts.get(i);
            c.sort(Double::compare);
            Vec2 prev = s.a();
            for (int k = 1; k < c.size(); k++) {
                Vec2 next = s.a().lerp(s.b(), c.get(k));
                g.addEdge(prev, next);
                prev = next;
            }
        }
        return g;
    }

    /** Parameter (s, t) des Schnittpunkts zweier Strecken, auch bei Berührung an Endpunkten; sonst null. */
    static double[] segmentIntersection(Segment s, Segment t, double tol) {
        Vec2 r = s.direction(), q = t.direction();
        double denom = r.cross(q);
        if (Math.abs(denom) < Geometry.EPS) {
            return null;
        }
        Vec2 d = t.a().sub(s.a());
        double u = d.cross(q) / denom;
        double v = d.cross(r) / denom;
        double eu = tol / Math.max(r.length(), Geometry.EPS), ev = tol / Math.max(q.length(), Geometry.EPS);
        if (u < -eu || u > 1 + eu || v < -ev || v > 1 + ev) {
            return null;
        }
        return new double[]{Math.max(0, Math.min(1, u)), Math.max(0, Math.min(1, v))};
    }

    public int node(Vec2 p) {
        long gx = Math.round(p.x() / tolerance), gy = Math.round(p.y() / tolerance);
        // Nachbarzellen prüfen, damit Rundungsgrenzen keine doppelten Knoten erzeugen.
        for (long dx = -1; dx <= 1; dx++) {
            for (long dy = -1; dy <= 1; dy++) {
                Integer id = grid.get((gx + dx) + ":" + (gy + dy));
                if (id != null && nodes.get(id).distance(p) <= 2 * tolerance) {
                    return id;
                }
            }
        }
        int id = nodes.size();
        nodes.add(p);
        grid.put(gx + ":" + gy, id);
        adjacency.put(id, new HashSet<>());
        return id;
    }

    public void addEdge(Vec2 a, Vec2 b) {
        int u = node(a), v = node(b);
        if (u != v) {
            adjacency.get(u).add(v);
            adjacency.get(v).add(u);
        }
    }

    public List<Vec2> nodes() { return nodes; }

    public int edgeCount() {
        return adjacency.values().stream().mapToInt(Set::size).sum() / 2;
    }

    /** Alle beschränkten Flächen gegen den Uhrzeigersinn; die äußere Fläche ist nicht enthalten. */
    public List<Polygon> faces() {
        Map<Integer, List<Integer>> sorted = new HashMap<>();
        for (var e : adjacency.entrySet()) {
            Vec2 p = nodes.get(e.getKey());
            List<Integer> nb = new ArrayList<>(e.getValue());
            nb.sort(Comparator.comparingDouble(n -> {
                Vec2 d = nodes.get(n).sub(p);
                return Math.atan2(d.y(), d.x());
            }));
            sorted.put(e.getKey(), nb);
        }
        Set<Long> visited = new HashSet<>();
        List<Polygon> faces = new ArrayList<>();
        for (var e : sorted.entrySet()) {
            for (int v : e.getValue()) {
                int u = e.getKey();
                if (visited.contains(halfEdge(u, v))) {
                    continue;
                }
                List<Vec2> loop = new ArrayList<>();
                int a = u, b = v;
                int guard = 0;
                while (visited.add(halfEdge(a, b)) && guard++ < 100000) {
                    loop.add(nodes.get(a));
                    List<Integer> nb = sorted.get(b);
                    int idx = nb.indexOf(a);
                    int c = nb.get(Math.floorMod(idx - 1, nb.size()));
                    a = b;
                    b = c;
                }
                if (loop.size() >= 3) {
                    Polygon poly = new Polygon(loop);
                    if (poly.signedArea() > tolerance * tolerance) {
                        faces.add(poly);
                    }
                }
            }
        }
        return faces;
    }

    private static long halfEdge(int a, int b) {
        return ((long) a << 32) | (b & 0xffffffffL);
    }
}
