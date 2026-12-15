package patternart.core.fill;

import patternart.core.geom.Polylines.Polyline;
import patternart.core.geom.Vec2;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Flechtung: findet die Kreuzungen der Linienzüge und legt fest, welcher Zug oben liegt.
 * Entlang jedes Zuges wechseln sich über und unter ab; die Zuordnung wird über alle Züge hinweg
 * per Breitensuche verbreitet.
 */
public final class Interlace {

    private Interlace() {
    }

    /**
     * Eine Kreuzung zweier Züge (auch eines Zuges mit sich selbst).
     *
     * @param point    Ort
     * @param strandA  erster Zug
     * @param posA     Bogenlänge auf dem ersten Zug
     * @param strandB  zweiter Zug
     * @param posB     Bogenlänge auf dem zweiten Zug
     * @param sinAngle Sinus des Kreuzungswinkels (0 bis 1)
     * @param aOver    true, wenn der erste Zug oben liegt
     */
    public record Crossing(Vec2 point, int strandA, double posA, int strandB, double posB, double sinAngle, boolean aOver) {

        public int overStrand() {
            return aOver ? strandA : strandB;
        }

        public double overPos() {
            return aOver ? posA : posB;
        }

        public int underStrand() {
            return aOver ? strandB : strandA;
        }

        public double underPos() {
            return aOver ? posB : posA;
        }
    }

    /** Ein Zug mit aufsummierten Bogenlängen. */
    public static final class Strand {
        final List<Vec2> pts;
        final boolean closed;
        final double[] cum;

        Strand(Polyline p) {
            this.pts = p.points();
            this.closed = p.closed();
            int n = segCount();
            cum = new double[n + 1];
            for (int i = 0; i < n; i++) {
                cum[i + 1] = cum[i] + a(i).distance(b(i));
            }
        }

        int segCount() {
            return closed ? pts.size() : pts.size() - 1;
        }

        Vec2 a(int i) {
            return pts.get(i);
        }

        Vec2 b(int i) {
            return pts.get((i + 1) % pts.size());
        }

        public double length() {
            return cum[cum.length - 1];
        }

        public boolean closed() {
            return closed;
        }

        double wrap(double s) {
            double l = length();
            if (!closed) {
                return Math.max(0, Math.min(l, s));
            }
            s %= l;
            return s < 0 ? s + l : s;
        }

        /** Punkt bei Bogenlänge s. */
        public Vec2 at(double s) {
            s = wrap(s);
            int i = segIndex(s);
            double len = cum[i + 1] - cum[i];
            double t = len <= 0 ? 0 : (s - cum[i]) / len;
            return a(i).add(b(i).sub(a(i)).mul(t));
        }

        private int segIndex(double s) {
            int lo = 0, hi = segCount() - 1;
            while (lo < hi) {
                int mid = (lo + hi + 1) >>> 1;
                if (cum[mid] <= s) {
                    lo = mid;
                } else {
                    hi = mid - 1;
                }
            }
            return lo;
        }

        /** Knickwinkel (Bogenmaß) an Ecke k; 0 an offenen Enden. */
        double turn(int k) {
            int n = pts.size();
            if (!closed && (k <= 0 || k >= n - 1)) {
                return 0;
            }
            Vec2 p = pts.get(((k - 1) % n + n) % n), q = pts.get(k % n), r = pts.get((k + 1) % n);
            Vec2 u = q.sub(p), v = r.sub(q);
            double lu = u.length(), lv = v.length();
            if (lu <= 0 || lv <= 0) {
                return 0;
            }
            double c = (u.x() * v.x() + u.y() * v.y()) / (lu * lv);
            return Math.acos(Math.max(-1, Math.min(1, c)));
        }

        /**
         * Begrenzt [s - before, s + after] auf den Abschnitt ohne scharfe Ecke (Knick über minTurn), damit ein
         * Stück an einer Sternspitze nicht um die Ecke in den Nachbarschenkel läuft.
         */
        public double[] straightRange(double s, double before, double after, double minTurn) {
            double s0 = s - before, s1 = s + after, l = length();
            for (int lap = closed ? -1 : 0; lap <= (closed ? 1 : 0); lap++) {
                for (int k = 1; k < cum.length - (closed ? 0 : 1); k++) {
                    double v = cum[k] + lap * l;
                    if (v > s0 && v < s1 && turn(k) > minTurn) {
                        if (v <= s) {
                            s0 = v;
                        } else {
                            s1 = v;
                        }
                    }
                }
            }
            return new double[]{s0, s1};
        }

        /** Teilstück von s0 bis s1 (s1 > s0) mit allen Ecken dazwischen. */
        public List<Vec2> piece(double s0, double s1) {
            List<Vec2> out = new ArrayList<>();
            if (!closed) {
                s0 = wrap(s0);
                s1 = wrap(s1);
            }
            out.add(at(s0));
            double l = length();
            // Ecken zwischen s0 und s1, bei geschlossenen Zügen auch über den Anfang hinweg
            for (int lap = closed ? -1 : 0; lap <= (closed ? 1 : 0); lap++) {
                for (int k = 1; k < cum.length - (closed ? 0 : 1); k++) {
                    double s = cum[k] + lap * l;
                    if (s > s0 + 1e-9 && s < s1 - 1e-9) {
                        out.add(pts.get(k % pts.size()));
                    }
                }
            }
            out.add(at(s1));
            return out;
        }
    }

    /** Ergebnis: Züge und Kreuzungen. */
    public record Result(List<Strand> strands, List<Crossing> crossings) {
    }

    private record Seg(int strand, int index, Vec2 a, Vec2 b) {
    }

    public static Result compute(List<Polyline> lines, double tol) {
        List<Strand> strands = new ArrayList<>();
        for (Polyline p : lines) {
            if (p.points().size() >= 2) {
                strands.add(new Strand(p));
            }
        }
        List<Seg> segs = new ArrayList<>();
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        double total = 0;
        for (int s = 0; s < strands.size(); s++) {
            Strand st = strands.get(s);
            for (int i = 0; i < st.segCount(); i++) {
                Seg g = new Seg(s, i, st.a(i), st.b(i));
                segs.add(g);
                total += g.a.distance(g.b);
                minX = Math.min(minX, Math.min(g.a.x(), g.b.x()));
                minY = Math.min(minY, Math.min(g.a.y(), g.b.y()));
                maxX = Math.max(maxX, Math.max(g.a.x(), g.b.x()));
                maxY = Math.max(maxY, Math.max(g.a.y(), g.b.y()));
            }
        }
        if (segs.isEmpty()) {
            return new Result(strands, List.of());
        }
        double cell = Math.max(tol * 10, total / segs.size() * 2);
        Map<Long, List<Integer>> grid = new HashMap<>();
        for (int k = 0; k < segs.size(); k++) {
            Seg g = segs.get(k);
            int x0 = (int) Math.floor((Math.min(g.a.x(), g.b.x()) - minX) / cell), x1 = (int) Math.floor((Math.max(g.a.x(), g.b.x()) - minX) / cell);
            int y0 = (int) Math.floor((Math.min(g.a.y(), g.b.y()) - minY) / cell), y1 = (int) Math.floor((Math.max(g.a.y(), g.b.y()) - minY) / cell);
            for (int y = y0; y <= y1; y++) {
                for (int x = x0; x <= x1; x++) {
                    grid.computeIfAbsent(((long) x << 32) | (y & 0xffffffffL), q -> new ArrayList<>()).add(k);
                }
            }
        }
        Map<String, Crossing> found = new HashMap<>();
        java.util.Set<Long> tested = new java.util.HashSet<>();
        for (List<Integer> bucket : grid.values()) {
            for (int p = 0; p < bucket.size(); p++) {
                for (int q = p + 1; q < bucket.size(); q++) {
                    int i = Math.min(bucket.get(p), bucket.get(q)), j = Math.max(bucket.get(p), bucket.get(q));
                    if (!tested.add(((long) i << 32) | j)) {
                        continue;
                    }
                    Crossing c = intersect(segs.get(i), segs.get(j), strands, tol);
                    if (c != null) {
                        String key = Math.round(c.point().x() / (tol * 10)) + ":" + Math.round(c.point().y() / (tol * 10))
                                + ":" + Math.min(c.strandA(), c.strandB()) + ":" + Math.max(c.strandA(), c.strandB());
                        found.putIfAbsent(key, c);
                    }
                }
            }
        }
        List<Crossing> crossings = new ArrayList<>(found.values());
        crossings.sort(Comparator.comparingInt(Crossing::strandA).thenComparingDouble(Crossing::posA));
        return new Result(strands, assign(strands, crossings));
    }

    private static Crossing intersect(Seg s1, Seg s2, List<Strand> strands, double tol) {
        if (s1.strand == s2.strand) {
            Strand st = strands.get(s1.strand);
            int d = Math.abs(s1.index - s2.index);
            if (d <= 1 || (st.closed && d == st.segCount() - 1)) {
                return null;
            }
        }
        Vec2 r = s1.b.sub(s1.a), s = s2.b.sub(s2.a);
        double denom = r.cross(s);
        double lr = r.length(), ls = s.length();
        if (lr < tol || ls < tol || Math.abs(denom) < 1e-9 * lr * ls) {
            return null;
        }
        Vec2 qp = s2.a.sub(s1.a);
        double u = qp.cross(s) / denom, v = qp.cross(r) / denom;
        double eu = tol / lr, ev = tol / ls;
        if (u < -eu || u > 1 + eu || v < -ev || v > 1 + ev) {
            return null;
        }
        Strand A = strands.get(s1.strand), B = strands.get(s2.strand);
        double posA = A.cum[s1.index] + Math.max(0, Math.min(1, u)) * lr;
        double posB = B.cum[s2.index] + Math.max(0, Math.min(1, v)) * ls;
        // Enden offener Züge sind Stöße, keine Kreuzungen
        if (isEnd(A, posA, tol) || isEnd(B, posB, tol)) {
            return null;
        }
        Vec2 pt = s1.a.add(r.mul(u));
        if (!reallyCrosses(A, posA, B, posB, tol)) {
            return null;
        }
        double sin = Math.abs(denom) / (lr * ls);
        return new Crossing(pt, s1.strand, posA, s2.strand, posB, sin, true);
    }

    private static boolean isEnd(Strand s, double pos, double tol) {
        return !s.closed && (pos < tol * 2 || pos > s.length() - tol * 2);
    }

    /** Liegen die beiden Richtungen von B auf verschiedenen Seiten von A (keine bloße Berührung)? */
    private static boolean reallyCrosses(Strand a, double pa, Strand b, double pb, double tol) {
        double d = Math.max(tol * 20, 1e-3);
        Vec2 c = a.at(pa);
        double ang1 = angle(a.at(pa + d).sub(c)), ang2 = angle(a.at(pa - d).sub(c));
        double b1 = angle(b.at(pb + d).sub(c)), b2 = angle(b.at(pb - d).sub(c));
        return between(b1, ang1, ang2) != between(b2, ang1, ang2);
    }

    private static double angle(Vec2 v) {
        return Math.atan2(v.y(), v.x());
    }

    /** Liegt x im Winkelbereich von lo gegen den Uhrzeigersinn bis hi? */
    private static boolean between(double x, double lo, double hi) {
        double span = norm(hi - lo), off = norm(x - lo);
        return off > 0 && off < span;
    }

    private static double norm(double a) {
        a %= 2 * Math.PI;
        return a < 0 ? a + 2 * Math.PI : a;
    }

    private record Occ(int crossing, double pos, boolean isA) {
    }

    /** Abwechselnd über und unter entlang jedes Zuges, per Breitensuche über alle Kreuzungen. */
    private static List<Crossing> assign(List<Strand> strands, List<Crossing> cs) {
        List<List<Occ>> occ = new ArrayList<>();
        for (int i = 0; i < strands.size(); i++) {
            occ.add(new ArrayList<>());
        }
        for (int k = 0; k < cs.size(); k++) {
            Crossing c = cs.get(k);
            occ.get(c.strandA()).add(new Occ(k, c.posA(), true));
            occ.get(c.strandB()).add(new Occ(k, c.posB(), false));
        }
        // Nachbarn: (andere Kreuzung, Parität) mit x_k XOR x_m = parity
        List<List<int[]>> adj = new ArrayList<>();
        for (int k = 0; k < cs.size(); k++) {
            adj.add(new ArrayList<>());
        }
        for (int s = 0; s < strands.size(); s++) {
            List<Occ> list = occ.get(s);
            list.sort(Comparator.comparingDouble(Occ::pos));
            int n = list.size();
            int links = strands.get(s).closed() ? n : n - 1;
            if (n < 2) {
                continue;
            }
            for (int i = 0; i < links; i++) {
                Occ o1 = list.get(i), o2 = list.get((i + 1) % n);
                // over(s, o) = x if isA else !x; gefordert over1 != over2
                int parity = 1 ^ (o1.isA() ? 0 : 1) ^ (o2.isA() ? 0 : 1);
                adj.get(o1.crossing()).add(new int[]{o2.crossing(), parity});
                adj.get(o2.crossing()).add(new int[]{o1.crossing(), parity});
            }
        }
        int[] val = new int[cs.size()];
        java.util.Arrays.fill(val, -1);
        Deque<Integer> queue = new ArrayDeque<>();
        for (int start = 0; start < cs.size(); start++) {
            if (val[start] >= 0) {
                continue;
            }
            val[start] = 1;
            queue.add(start);
            while (!queue.isEmpty()) {
                int k = queue.poll();
                for (int[] e : adj.get(k)) {
                    if (val[e[0]] < 0) {
                        val[e[0]] = val[k] ^ e[1];
                        queue.add(e[0]);
                    }
                }
            }
        }
        List<Crossing> out = new ArrayList<>();
        for (int k = 0; k < cs.size(); k++) {
            Crossing c = cs.get(k);
            out.add(new Crossing(c.point(), c.strandA(), c.posA(), c.strandB(), c.posB(), c.sinAngle(), val[k] == 1));
        }
        return out;
    }

    /** Anteil der Kreuzungen, an denen die Abwechslung auf beiden Zügen stimmt (1 = perfekt). */
    public static double alternationQuality(Result r) {
        List<List<double[]>> occ = new ArrayList<>();
        for (int i = 0; i < r.strands().size(); i++) {
            occ.add(new ArrayList<>());
        }
        for (Crossing c : r.crossings()) {
            occ.get(c.strandA()).add(new double[]{c.posA(), c.aOver() ? 1 : 0});
            occ.get(c.strandB()).add(new double[]{c.posB(), c.aOver() ? 0 : 1});
        }
        int good = 0, all = 0;
        for (int s = 0; s < occ.size(); s++) {
            List<double[]> l = occ.get(s);
            l.sort(Comparator.comparingDouble(x -> x[0]));
            for (int i = 0; i + 1 < l.size(); i++) {
                all++;
                if (l.get(i)[1] != l.get(i + 1)[1]) {
                    good++;
                }
            }
        }
        return all == 0 ? 1 : (double) good / all;
    }
}
