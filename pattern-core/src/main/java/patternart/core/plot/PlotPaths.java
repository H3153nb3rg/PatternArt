package patternart.core.plot;

import patternart.core.geom.Polylines;
import patternart.core.geom.Polylines.Polyline;
import patternart.core.geom.Segment;
import patternart.core.geom.SpatialGrid;
import patternart.core.geom.Vec2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Bereitet Linien für den Plotter auf: auf das Blatt zuschneiden, doppelte und überlappende Strecken
 * zusammenfassen, zu Linienzügen verketten und so ordnen, dass der Stift möglichst wenig leer fährt.
 */
public final class PlotPaths {

    private PlotPaths() {
    }

    /** Zuschnitt aufs Blatt (ohne Linien auf dem Blattrand), Entdoppeln, Verketten. Reihenfolge noch beliebig. */
    public static List<Polyline> prepare(List<Segment> segments, double widthMm, double heightMm) {
        return prepare(segments, new patternart.core.geom.Rect(0, 0, widthMm, heightMm));
    }

    /** Wie oben, zugeschnitten auf die Musterfläche (bei nahtlosen Rändern kleiner als das Blatt). */
    public static List<Polyline> prepare(List<Segment> segments, patternart.core.geom.Rect area) {
        List<Segment> clipped = new ArrayList<>();
        for (Segment s : segments) {
            Vec2[] c = Geom.clip(s.a(), s.b(), area.minX(), area.minY(), area.maxX(), area.maxY());
            if (c != null && c[0].distance(c[1]) > 1e-4 && !onBorder(c[0], c[1], area)) {
                clipped.add(new Segment(c[0], c[1]));
            }
        }
        return Polylines.chain(merge(clipped), 1e-3);
    }

    /** Liegt die Strecke auf dem Blattrand? Dort zeichnet der Plotter nicht, etwa die Abschlüsse angeschnittener Bänder. */
    private static boolean onBorder(Vec2 a, Vec2 b, patternart.core.geom.Rect r) {
        double e = 1e-3, x0 = r.minX(), y0 = r.minY(), x1 = r.maxX(), y1 = r.maxY();
        return (Math.abs(a.x() - x0) < e && Math.abs(b.x() - x0) < e) || (Math.abs(a.x() - x1) < e && Math.abs(b.x() - x1) < e)
                || (Math.abs(a.y() - y0) < e && Math.abs(b.y() - y0) < e) || (Math.abs(a.y() - y1) < e && Math.abs(b.y() - y1) < e);
    }

    /**
     * Fasst Strecken auf derselben Geraden zusammen, wenn sie sich überlappen oder berühren. So fährt der Stift
     * eine Kachelkante, die in zwei Kacheln vorkommt, nur einmal.
     */
    static List<Segment> merge(List<Segment> segments) {
        Map<String, List<double[]>> groups = new HashMap<>();
        Map<String, double[]> lines = new HashMap<>();
        for (Segment s : segments) {
            Vec2 d = s.b().sub(s.a());
            double len = d.length();
            if (len < 1e-9) {
                continue;
            }
            Vec2 u = d.mul(1 / len);
            // Richtung eindeutig machen
            if (u.x() < -1e-12 || (Math.abs(u.x()) <= 1e-12 && u.y() < 0)) {
                u = u.mul(-1);
            }
            double off = s.a().cross(u);
            String key = Math.round(Math.atan2(u.y(), u.x()) * 1e5) + ":" + Math.round(off * 1e3);
            double ta = s.a().dot(u), tb = s.b().dot(u);
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(new double[]{Math.min(ta, tb), Math.max(ta, tb)});
            lines.putIfAbsent(key, new double[]{u.x(), u.y(), off});
        }
        List<Segment> out = new ArrayList<>();
        for (Map.Entry<String, List<double[]>> g : groups.entrySet()) {
            double[] l = lines.get(g.getKey());
            Vec2 u = new Vec2(l[0], l[1]);
            // Fußpunkt der Geraden: off = p × u, also p = off·(u.y, −u.x) + t·u
            Vec2 base = new Vec2(u.y(), -u.x()).mul(l[2]);
            List<double[]> iv = g.getValue();
            iv.sort((p, q) -> Double.compare(p[0], q[0]));
            double s0 = iv.get(0)[0], s1 = iv.get(0)[1];
            for (int i = 1; i <= iv.size(); i++) {
                if (i < iv.size() && iv.get(i)[0] <= s1 + 1e-3) {
                    s1 = Math.max(s1, iv.get(i)[1]);
                    continue;
                }
                out.add(new Segment(base.add(u.mul(s0)), base.add(u.mul(s1))));
                if (i < iv.size()) {
                    s0 = iv.get(i)[0];
                    s1 = iv.get(i)[1];
                }
            }
        }
        return out;
    }

    /**
     * Ordnet Linienzüge nach dem nächsten Nachbarn, beginnend bei {@code start}; Züge werden dabei umgedreht und
     * geschlossene Züge am nächstgelegenen Punkt begonnen.
     */
    public static List<Polyline> order(List<Polyline> paths, Vec2 start) {
        if (paths.isEmpty()) {
            return List.of();
        }
        List<int[]> entries = new ArrayList<>();
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (int p = 0; p < paths.size(); p++) {
            List<Vec2> pts = paths.get(p).points();
            if (paths.get(p).closed()) {
                for (int i = 0; i < pts.size(); i++) {
                    entries.add(new int[]{p, i});
                }
            } else {
                entries.add(new int[]{p, 0});
                entries.add(new int[]{p, pts.size() - 1});
            }
            for (Vec2 v : pts) {
                minX = Math.min(minX, v.x());
                minY = Math.min(minY, v.y());
                maxX = Math.max(maxX, v.x());
                maxY = Math.max(maxY, v.y());
            }
        }
        double cell = Math.max(0.5, Math.sqrt((maxX - minX + 1) * (maxY - minY + 1) / entries.size()) * 2);
        SpatialGrid grid = new SpatialGrid(cell);
        for (int e = 0; e < entries.size(); e++) {
            Vec2 v = point(paths, entries.get(e));
            grid.addBox(e, v.x(), v.y(), v.x(), v.y());
        }
        int maxRing = (int) Math.ceil(Math.max(maxX - minX, maxY - minY) / cell) + 2;
        boolean[] used = new boolean[paths.size()];
        List<Polyline> out = new ArrayList<>();
        Vec2 cur = start;
        for (int done = 0; done < paths.size(); done++) {
            int best = -1;
            double bestD = Double.MAX_VALUE;
            for (int ring = 0; ring <= maxRing; ring++) {
                double lo = Math.max(0, (ring - 1) * cell);
                if (best >= 0 && lo > bestD) {
                    break;
                }
                for (int e : ringCells(grid, cur, ring, cell)) {
                    int[] en = entries.get(e);
                    if (used[en[0]]) {
                        continue;
                    }
                    double d = point(paths, en).distance(cur);
                    if (d < bestD) {
                        bestD = d;
                        best = e;
                    }
                }
            }
            if (best < 0) {
                // Sicherheitsnetz: linear suchen
                for (int e = 0; e < entries.size(); e++) {
                    if (!used[entries.get(e)[0]]) {
                        double d = point(paths, entries.get(e)).distance(cur);
                        if (d < bestD) {
                            bestD = d;
                            best = e;
                        }
                    }
                }
            }
            int[] en = entries.get(best);
            used[en[0]] = true;
            Polyline p = paths.get(en[0]);
            List<Vec2> pts = new ArrayList<>(p.points());
            if (p.closed()) {
                List<Vec2> rot = new ArrayList<>(pts.subList(en[1], pts.size()));
                rot.addAll(pts.subList(0, en[1]));
                pts = rot;
                cur = pts.get(0);
            } else {
                if (en[1] != 0) {
                    java.util.Collections.reverse(pts);
                }
                cur = pts.get(pts.size() - 1);
            }
            out.add(new Polyline(pts, p.closed()));
        }
        return out;
    }

    private static List<Integer> ringCells(SpatialGrid grid, Vec2 c, int ring, double cell) {
        List<Integer> out = new ArrayList<>();
        for (int dy = -ring; dy <= ring; dy++) {
            for (int dx = -ring; dx <= ring; dx++) {
                if (Math.max(Math.abs(dx), Math.abs(dy)) != ring) {
                    continue;
                }
                out.addAll(grid.at(new Vec2(c.x() + dx * cell, c.y() + dy * cell)));
            }
        }
        return out;
    }

    private static Vec2 point(List<Polyline> paths, int[] e) {
        return paths.get(e[0]).points().get(e[1]);
    }

    /** Länge mit gesenktem Stift. */
    public static double drawLength(List<Polyline> paths) {
        double l = 0;
        for (Polyline p : paths) {
            List<Vec2> pts = p.points();
            for (int i = 1; i < pts.size(); i++) {
                l += pts.get(i - 1).distance(pts.get(i));
            }
            if (p.closed() && pts.size() > 2) {
                l += pts.get(pts.size() - 1).distance(pts.get(0));
            }
        }
        return l;
    }

    /** Leerfahrt zwischen den Zügen, ab {@code start}. */
    public static double travelLength(List<Polyline> paths, Vec2 start) {
        double l = 0;
        Vec2 cur = start;
        for (Polyline p : paths) {
            l += cur.distance(p.points().get(0));
            cur = p.closed() ? p.points().get(0) : p.points().get(p.points().size() - 1);
        }
        return l;
    }

    /** Endpunkt des letzten Zuges. */
    public static Vec2 end(List<Polyline> paths, Vec2 fallback) {
        if (paths.isEmpty()) {
            return fallback;
        }
        Polyline p = paths.get(paths.size() - 1);
        return p.closed() ? p.points().get(0) : p.points().get(p.points().size() - 1);
    }
}
