package patternart.core.plot;

import patternart.core.fill.Interlace;
import patternart.core.geom.Polylines.Polyline;
import patternart.core.geom.Segment;
import patternart.core.geom.SpatialGrid;
import patternart.core.geom.Vec2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Umrisse von Bändern als Linien für den Plotter.
 * <p>
 * Jedes Band wird links und rechts um die halbe Breite versetzt; offene Enden bekommen einen geraden Abschluss.
 * Alle Randstücke werden an ihren Schnittpunkten geteilt. Ein Stück, das im Inneren eines anderen Bandes liegt,
 * fällt weg, außer beim Flechtband, wenn sein eigenes Band an dieser Kreuzung oben liegt. So laufen die Ränder des
 * oberen Bandes durch, die des unteren enden an ihm, und flache Bänder verschmelzen zu einem Gitter.
 */
public final class BandOutline {

    private static final double MITER_LIMIT = 4;

    private BandOutline() {
    }

    /** Randstück mit Herkunft: Band und Bogenlängen an seinen Enden. */
    private record Edge(Vec2 a, Vec2 b, int strand, double posA, double posB, boolean cap) {
    }

    /**
     * @param lines     Mittellinien der Bänder, wie sie auch gezeichnet werden
     * @param widthMm   Bandbreite
     * @param interlace Über-Unter beachten
     * @return Umrisslinien
     */
    public static List<Segment> outline(List<Polyline> lines, double widthMm, boolean interlace) {
        List<Polyline> strands = new ArrayList<>();
        for (Polyline p : lines) {
            if (p.points().size() >= 2) {
                strands.add(p);
            }
        }
        double h = widthMm / 2;
        if (strands.isEmpty() || h <= 0) {
            return List.of();
        }
        double[][] cum = new double[strands.size()][];
        List<Edge> edges = new ArrayList<>();
        for (int s = 0; s < strands.size(); s++) {
            cum[s] = cumulative(strands.get(s));
            offset(strands.get(s), s, cum[s], h, edges);
            offset(strands.get(s), s, cum[s], -h, edges);
            if (!strands.get(s).closed()) {
                caps(strands.get(s), s, cum[s], h, edges);
            }
        }
        Interlace.Result res = interlace ? Interlace.compute(strands, 1e-4) : null;
        Map<Long, List<Interlace.Crossing>> byPair = new HashMap<>();
        if (res != null) {
            for (Interlace.Crossing c : res.crossings()) {
                byPair.computeIfAbsent(pair(c.strandA(), c.strandB()), k -> new ArrayList<>()).add(c);
            }
        }
        Centerlines centers = new Centerlines(strands, cum, h);
        List<Segment> out = new ArrayList<>();
        for (Edge piece : split(edges, h)) {
            Vec2 m = piece.a().lerp(piece.b(), 0.5);
            double own = (piece.posA() + piece.posB()) / 2;
            if (!hidden(m, piece.strand(), own, piece.cap(), centers, byPair, strands, cum, h, interlace)) {
                out.add(new Segment(piece.a(), piece.b()));
            }
        }
        return out;
    }

    /**
     * Die Teile der Strecken, die außerhalb aller Bänder liegen, etwa Mauerfugen, die unter den Bändern verschwinden.
     */
    public static List<Segment> outside(List<Segment> segs, List<Polyline> lines, double widthMm) {
        List<Polyline> strands = new ArrayList<>();
        for (Polyline p : lines) {
            if (p.points().size() >= 2) {
                strands.add(p);
            }
        }
        double h = widthMm / 2;
        if (strands.isEmpty() || h <= 0) {
            return segs;
        }
        double[][] cum = new double[strands.size()][];
        List<Edge> edges = new ArrayList<>();
        for (int s = 0; s < strands.size(); s++) {
            cum[s] = cumulative(strands.get(s));
            offset(strands.get(s), s, cum[s], h, edges);
            offset(strands.get(s), s, cum[s], -h, edges);
            if (!strands.get(s).closed()) {
                caps(strands.get(s), s, cum[s], h, edges);
            }
        }
        SpatialGrid grid = new SpatialGrid(Math.max(4 * h, 1));
        for (int i = 0; i < edges.size(); i++) {
            grid.add(i, edges.get(i).a(), edges.get(i).b());
        }
        Centerlines centers = new Centerlines(strands, cum, h);
        List<Segment> out = new ArrayList<>();
        for (Segment sg : segs) {
            List<Double> ts = new ArrayList<>(List.of(0.0, 1.0));
            for (int j : grid.near(sg.a(), sg.b())) {
                double[] t = Geom.intersect(sg.a(), sg.b(), edges.get(j).a(), edges.get(j).b());
                if (t != null) {
                    ts.add(t[0]);
                }
            }
            ts.sort(Double::compare);
            for (int k = 0; k + 1 < ts.size(); k++) {
                double t0 = ts.get(k), t1 = ts.get(k + 1);
                if (t1 - t0 < 1e-9) {
                    continue;
                }
                Vec2 a = sg.a().lerp(sg.b(), t0), b = sg.a().lerp(sg.b(), t1);
                if (centers.covering(a.lerp(b, 0.5), h).isEmpty()) {
                    out.add(new Segment(a, b));
                }
            }
        }
        return out;
    }

    private static boolean hidden(Vec2 m, int strand, double own, boolean cap, Centerlines centers,
                                  Map<Long, List<Interlace.Crossing>> byPair, List<Polyline> strands,
                                  double[][] cum, double h, boolean interlace) {
        double inside = h * (1 - 1e-6) - 1e-5;
        for (double[] hit : centers.covering(m, inside)) {
            int other = (int) hit[0];
            double pos = hit[1];
            double lenOwn = cum[strand][cum[strand].length - 1];
            boolean local = other == strand && along(own, pos, lenOwn, strands.get(strand).closed()) < 4 * h;
            if (local && cap) {
                // der Abschluss liegt quer über dem eigenen Band
                continue;
            }
            if (!interlace || local) {
                // flach: verschmilzt mit jedem anderen Band; lokal: eigene enge Kurve, deren Innenrand sich schneidet
                return true;
            }
            if (!onTop(strand, own, other, pos, byPair, strands, cum, h)) {
                return true;
            }
        }
        return false;
    }

    /** Liegt Band {@code strand} an der Kreuzung mit Band {@code other} bei diesen Bogenlängen oben? */
    private static boolean onTop(int strand, double own, int other, double pos,
                                 Map<Long, List<Interlace.Crossing>> byPair, List<Polyline> strands,
                                 double[][] cum, double h) {
        List<Interlace.Crossing> cs = byPair.get(pair(strand, other));
        if (cs == null) {
            return false;
        }
        double lenS = cum[strand][cum[strand].length - 1], lenO = cum[other][cum[other].length - 1];
        boolean closedS = strands.get(strand).closed(), closedO = strands.get(other).closed();
        double best = Double.MAX_VALUE;
        boolean top = false;
        for (Interlace.Crossing c : cs) {
            if (c.strandA() == strand && c.strandB() == other) {
                double d = along(own, c.posA(), lenS, closedS) + along(pos, c.posB(), lenO, closedO);
                if (d < best) {
                    best = d;
                    top = c.aOver();
                }
            }
            if (c.strandB() == strand && c.strandA() == other) {
                double d = along(own, c.posB(), lenS, closedS) + along(pos, c.posA(), lenO, closedO);
                if (d < best) {
                    best = d;
                    top = !c.aOver();
                }
            }
        }
        // die Überdeckung zweier Bänder reicht selbst bei flachen Kreuzungen nur einige Bandbreiten weit
        return best < 40 * h && top;
    }

    private static double along(double a, double b, double len, boolean closed) {
        double d = Math.abs(a - b);
        return closed ? Math.min(d, len - d) : d;
    }

    private static long pair(int a, int b) {
        return ((long) Math.min(a, b) << 32) | Math.max(a, b);
    }

    private static double[] cumulative(Polyline p) {
        List<Vec2> pts = p.points();
        int n = p.closed() ? pts.size() : pts.size() - 1;
        double[] c = new double[n + 1];
        for (int i = 0; i < n; i++) {
            c[i + 1] = c[i] + pts.get(i).distance(pts.get((i + 1) % pts.size()));
        }
        return c;
    }

    /** Versatz um {@code d} nach links (negativ: rechts), mit Gehrung und Begrenzung an spitzen Außenecken. */
    private static void offset(Polyline p, int s, double[] cum, double d, List<Edge> out) {
        List<Vec2> pts = p.points();
        int n = pts.size();
        boolean closed = p.closed();
        int segs = closed ? n : n - 1;
        List<Vec2> off = new ArrayList<>();
        List<Double> pos = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Vec2 pt = pts.get(i);
            boolean hasPrev = closed || i > 0, hasNext = closed || i < n - 1;
            Vec2 dPrev = hasPrev ? dir(pts.get((i - 1 + n) % n), pt) : null;
            Vec2 dNext = hasNext ? dir(pt, pts.get((i + 1) % n)) : null;
            double at = i < cum.length ? cum[i] : cum[cum.length - 1];
            if (dPrev == null || dNext == null || dPrev.equals(Vec2.ZERO) || dNext.equals(Vec2.ZERO)) {
                Vec2 dd = dPrev != null && !dPrev.equals(Vec2.ZERO) ? dPrev : dNext;
                off.add(pt.add(normal(dd).mul(d)));
                pos.add(at);
                continue;
            }
            Vec2 n0 = normal(dPrev), n1 = normal(dNext);
            double denom = 1 + n0.dot(n1);
            boolean inner = dPrev.cross(dNext) * Math.signum(d) > 0;
            Vec2 miter = denom > 1e-3 ? n0.add(n1).mul(d / denom) : null;
            if (miter == null || (!inner && miter.length() > MITER_LIMIT * Math.abs(d))) {
                off.add(pt.add(n0.mul(d)));
                pos.add(at);
                off.add(pt.add(n1.mul(d)));
                pos.add(at);
            } else {
                off.add(pt.add(miter));
                pos.add(at);
            }
        }
        int m = off.size();
        int count = closed ? m : m - 1;
        for (int i = 0; i < count; i++) {
            int j = (i + 1) % m;
            double pa = pos.get(i), pb = pos.get(j);
            if (closed && j == 0) {
                pb = cum[segs];
            }
            if (off.get(i).distance(off.get(j)) > 1e-9) {
                out.add(new Edge(off.get(i), off.get(j), s, pa, pb, false));
            }
        }
    }

    private static void caps(Polyline p, int s, double[] cum, double h, List<Edge> out) {
        List<Vec2> pts = p.points();
        Vec2 d0 = dir(pts.get(0), pts.get(1));
        Vec2 a = pts.get(0);
        out.add(new Edge(a.add(normal(d0).mul(h)), a.add(normal(d0).mul(-h)), s, 0, 0, true));
        int n = pts.size();
        Vec2 d1 = dir(pts.get(n - 2), pts.get(n - 1));
        Vec2 b = pts.get(n - 1);
        double end = cum[cum.length - 1];
        out.add(new Edge(b.add(normal(d1).mul(h)), b.add(normal(d1).mul(-h)), s, end, end, true));
    }

    private static Vec2 dir(Vec2 a, Vec2 b) {
        Vec2 v = b.sub(a);
        double l = v.length();
        return l < 1e-12 ? Vec2.ZERO : v.mul(1 / l);
    }

    private static Vec2 normal(Vec2 d) {
        return new Vec2(-d.y(), d.x());
    }

    /** Teilt alle Randstücke an ihren gegenseitigen Schnittpunkten. */
    private static List<Edge> split(List<Edge> edges, double h) {
        SpatialGrid grid = new SpatialGrid(Math.max(4 * h, 1));
        for (int i = 0; i < edges.size(); i++) {
            grid.add(i, edges.get(i).a(), edges.get(i).b());
        }
        List<List<Double>> cuts = new ArrayList<>();
        for (int i = 0; i < edges.size(); i++) {
            cuts.add(new ArrayList<>());
        }
        for (int i = 0; i < edges.size(); i++) {
            Edge e = edges.get(i);
            for (int j : grid.near(e.a(), e.b())) {
                if (j <= i) {
                    continue;
                }
                Edge f = edges.get(j);
                double[] t = Geom.intersect(e.a(), e.b(), f.a(), f.b());
                if (t != null) {
                    if (t[0] > 1e-9 && t[0] < 1 - 1e-9) {
                        cuts.get(i).add(t[0]);
                    }
                    if (t[1] > 1e-9 && t[1] < 1 - 1e-9) {
                        cuts.get(j).add(t[1]);
                    }
                }
            }
        }
        List<Edge> out = new ArrayList<>();
        for (int i = 0; i < edges.size(); i++) {
            Edge e = edges.get(i);
            List<Double> ts = cuts.get(i);
            ts.add(0.0);
            ts.add(1.0);
            ts.sort(Double::compare);
            for (int k = 0; k + 1 < ts.size(); k++) {
                double t0 = ts.get(k), t1 = ts.get(k + 1);
                if (t1 - t0 < 1e-12) {
                    continue;
                }
                out.add(new Edge(e.a().lerp(e.b(), t0), e.a().lerp(e.b(), t1), e.strand(),
                        e.posA() + (e.posB() - e.posA()) * t0, e.posA() + (e.posB() - e.posA()) * t1, e.cap()));
            }
        }
        return out;
    }

    /** Mittellinien aller Bänder mit Raster für die Frage, welches Band einen Punkt überdeckt. */
    private static final class Centerlines {
        final List<int[]> segs = new ArrayList<>();
        final List<Polyline> strands;
        final double[][] cum;
        final SpatialGrid grid;

        Centerlines(List<Polyline> strands, double[][] cum, double h) {
            this.strands = strands;
            this.cum = cum;
            this.grid = new SpatialGrid(Math.max(4 * h, 1));
            for (int s = 0; s < strands.size(); s++) {
                Polyline p = strands.get(s);
                int n = p.closed() ? p.points().size() : p.points().size() - 1;
                for (int i = 0; i < n; i++) {
                    Vec2 a = p.points().get(i), b = p.points().get((i + 1) % p.points().size());
                    grid.addBox(segs.size(), Math.min(a.x(), b.x()) - h, Math.min(a.y(), b.y()) - h,
                            Math.max(a.x(), b.x()) + h, Math.max(a.y(), b.y()) + h);
                    segs.add(new int[]{s, i});
                }
            }
        }

        /** Bänder, deren Mittellinie näher als {@code r} an {@code m} liegt: je Treffer {Band, Bogenlänge}. */
        List<double[]> covering(Vec2 m, double r) {
            List<double[]> hits = new ArrayList<>();
            for (int k : grid.at(m)) {
                int s = segs.get(k)[0], i = segs.get(k)[1];
                List<Vec2> pts = strands.get(s).points();
                Vec2 a = pts.get(i), b = pts.get((i + 1) % pts.size());
                Vec2 ab = b.sub(a);
                double l2 = ab.dot(ab);
                double t = l2 < 1e-18 ? 0 : Math.max(0, Math.min(1, m.sub(a).dot(ab) / l2));
                if (a.lerp(b, t).distance(m) < r) {
                    hits.add(new double[]{s, cum[s][i] + t * Math.sqrt(l2)});
                }
            }
            return hits;
        }
    }
}
