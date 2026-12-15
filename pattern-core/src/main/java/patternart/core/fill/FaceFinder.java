package patternart.core.fill;

import patternart.core.geom.Polygon;
import patternart.core.geom.Segment;
import patternart.core.geom.Vec2;
import patternart.core.graph.PlanarGraph;
import patternart.core.model.LineRole;
import patternart.core.model.Motif;
import patternart.core.model.Primitive;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Bestimmt die Felder, die die Musterlinien einschließen, ordnet sie Formklassen zu und färbt die Klassen
 * so, dass benachbarte Klassen möglichst verschiedene Farben bekommen.
 *
 * <p>Gerechnet wird auf einem Ausschnitt von 3 × 3 Rapporten; Felder, die durch Verschiebung um einen
 * Gittervektor gleich sind, werden nur einmal behalten.</p>
 */
public final class FaceFinder {

    /** Anzahl der Feldfarben, auf die verteilt wird. */
    public static final int COLORS = 6;

    private FaceFinder() {
    }

    public static List<MotifFace> find(Motif motif) {
        Vec2 a = motif.latticeA(), b = motif.latticeB();
        List<Segment> base = new ArrayList<>();
        for (Primitive p : motif.primitives()) {
            if (p.role() == LineRole.PATTERN && p instanceof Primitive.Line l && l.segment().length() > 1e-9) {
                base.add(l.segment());
            }
        }
        if (base.isEmpty()) {
            return List.of();
        }
        List<Segment> patch = new ArrayList<>();
        for (int j = -1; j <= 1; j++) {
            for (int i = -1; i <= 1; i++) {
                Vec2 t = a.mul(i).add(b.mul(j));
                for (Segment s : base) {
                    patch.add(new Segment(s.a().add(t), s.b().add(t)));
                }
            }
        }
        PlanarGraph g = PlanarGraph.fromSegments(dedupe(patch), 1e-7);
        double cellArea = Math.abs(a.cross(b));
        List<Polygon> faces = new ArrayList<>();
        List<Polygon> raw = new ArrayList<>();
        for (Polygon f : g.faces()) {
            Polygon s = simplify(f);
            if (s.size() >= 3 && s.signedArea() < cellArea * 0.999) {
                faces.add(s);
                raw.add(f);
            }
        }

        // Formklassen
        Map<String, Integer> classOf = new LinkedHashMap<>();
        int[] faceClass = new int[faces.size()];
        for (int k = 0; k < faces.size(); k++) {
            faceClass[k] = classOf.computeIfAbsent(signature(faces.get(k)), x -> classOf.size());
        }
        int classes = classOf.size();

        // Nachbarschaft der Klassen über gemeinsame Kanten
        Map<String, List<Integer>> edgeFaces = new HashMap<>();
        for (int k = 0; k < faces.size(); k++) {
            Polygon f = raw.get(k);
            for (int e = 0; e < f.size(); e++) {
                edgeFaces.computeIfAbsent(edgeKey(f.edge(e)), x -> new ArrayList<>()).add(k);
            }
        }
        List<Set<Integer>> adj = new ArrayList<>();
        for (int c = 0; c < classes; c++) {
            adj.add(new HashSet<>());
        }
        for (List<Integer> fs : edgeFaces.values()) {
            for (int x : fs) {
                for (int y : fs) {
                    if (faceClass[x] != faceClass[y]) {
                        adj.get(faceClass[x]).add(faceClass[y]);
                    }
                }
            }
        }

        // Ein Vertreter je Feld: Felder, die sich um einen Gittervektor unterscheiden, sind dasselbe Feld.
        Vec2 center = new Vec2(0, 0);
        for (Segment s : base) {
            center = center.add(s.midpoint());
        }
        center = center.mul(1.0 / base.size());
        Map<String, Integer> representative = new LinkedHashMap<>();
        for (int k = 0; k < faces.size(); k++) {
            Vec2 c = faces.get(k).centroid();
            double det = a.cross(b);
            double u = c.cross(b) / det, v = a.cross(c) / det;
            String key = Math.floorMod(Math.round(u * 1e4), 10000L) + ":" + Math.floorMod(Math.round(v * 1e4), 10000L);
            final Vec2 cc = center;
            Integer old = representative.get(key);
            if (old == null || faces.get(old).centroid().distance(cc) > c.distance(cc)) {
                representative.put(key, k);
            }
        }

        // Färbung: große Klassen zuerst, kleinster freier Farbindex ab Rang.
        double[] classArea = new double[classes];
        for (int k : representative.values()) {
            classArea[faceClass[k]] = Math.max(classArea[faceClass[k]], faces.get(k).signedArea());
        }
        List<Integer> order = new ArrayList<>();
        for (int c = 0; c < classes; c++) {
            order.add(c);
        }
        order.sort(Comparator.comparingDouble(c -> -classArea[c]));
        int[] color = new int[classes];
        java.util.Arrays.fill(color, -1);
        for (int rank = 0; rank < order.size(); rank++) {
            int c = order.get(rank);
            Set<Integer> used = new HashSet<>();
            for (int n : adj.get(c)) {
                if (color[n] >= 0) {
                    used.add(color[n]);
                }
            }
            int pick = rank % COLORS;
            for (int k = 0; k < COLORS; k++) {
                int cand = (rank + k) % COLORS;
                if (!used.contains(cand)) {
                    pick = cand;
                    break;
                }
            }
            color[c] = pick;
        }

        List<MotifFace> out = new ArrayList<>();
        for (int k : representative.values()) {
            out.add(new MotifFace(faces.get(k), faceClass[k], color[faceClass[k]]));
        }
        return out;
    }

    /** Entfernt Ecken, an denen der Umriss geradeaus weiterläuft. */
    static Polygon simplify(Polygon p) {
        List<Vec2> v = new ArrayList<>();
        for (int i = 0; i < p.size(); i++) {
            Vec2 prev = p.vertex(i - 1), cur = p.vertex(i), next = p.vertex(i + 1);
            Vec2 d1 = cur.sub(prev).normalize(), d2 = next.sub(cur).normalize();
            if (Math.abs(d1.cross(d2)) > 1e-7 || d1.dot(d2) < 0) {
                v.add(cur);
            }
        }
        return new Polygon(v);
    }

    /** Form unabhängig von Lage, Drehung und Spiegelung: Eckenzahl, Fläche, Umfang. */
    static String signature(Polygon p) {
        double per = 0;
        for (int i = 0; i < p.size(); i++) {
            per += p.edge(i).length();
        }
        return p.size() + "/" + Math.round(p.signedArea() * 1e4) + "/" + Math.round(per * 1e4);
    }

    private static String edgeKey(Segment s) {
        String k1 = Math.round(s.a().x() * 1e5) + "," + Math.round(s.a().y() * 1e5);
        String k2 = Math.round(s.b().x() * 1e5) + "," + Math.round(s.b().y() * 1e5);
        return k1.compareTo(k2) < 0 ? k1 + "|" + k2 : k2 + "|" + k1;
    }

    private static List<Segment> dedupe(List<Segment> segs) {
        Set<String> seen = new HashSet<>();
        List<Segment> out = new ArrayList<>();
        for (Segment s : segs) {
            if (seen.add(edgeKey(s))) {
                out.add(s);
            }
        }
        return out;
    }
}
