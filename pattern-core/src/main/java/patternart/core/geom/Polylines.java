package patternart.core.geom;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Verbindet Strecken zu Linienzügen, damit Bänder an Ecken spitz statt mit Lücke gezeichnet werden.
 * An einem Knoten mit zwei Enden werden diese verbunden; an Kreuzungen werden Enden verbunden,
 * die geradeaus weiterlaufen.
 */
public final class Polylines {

    private Polylines() {
    }

    /** Ein Linienzug; bei {@code closed} ist der letzte Punkt mit dem ersten verbunden. */
    public record Polyline(List<Vec2> points, boolean closed) {
    }

    private record End(int seg, boolean atB) {
    }

    public static List<Polyline> chain(List<Segment> segments, double tol) {
        Map<String, List<End>> byPoint = new HashMap<>();
        for (int i = 0; i < segments.size(); i++) {
            byPoint.computeIfAbsent(key(segments.get(i).a(), tol), k -> new ArrayList<>()).add(new End(i, false));
            byPoint.computeIfAbsent(key(segments.get(i).b(), tol), k -> new ArrayList<>()).add(new End(i, true));
        }
        // partner[seg*2 + (atB?1:0)] = Ende, mit dem fortgesetzt wird, oder -1
        int[] partner = new int[segments.size() * 2];
        java.util.Arrays.fill(partner, -1);
        for (List<End> ends : byPoint.values()) {
            if (ends.size() == 2) {
                link(partner, ends.get(0), ends.get(1));
                continue;
            }
            boolean[] used = new boolean[ends.size()];
            for (int x = 0; x < ends.size(); x++) {
                if (used[x]) {
                    continue;
                }
                Vec2 dx = outward(segments, ends.get(x));
                int best = -1;
                double bestDot = -0.9999;
                for (int y = x + 1; y < ends.size(); y++) {
                    if (used[y]) {
                        continue;
                    }
                    double d = dx.dot(outward(segments, ends.get(y)));
                    if (d < bestDot) {
                        bestDot = d;
                        best = y;
                    }
                }
                if (best >= 0) {
                    used[x] = used[best] = true;
                    link(partner, ends.get(x), ends.get(best));
                }
            }
        }
        boolean[] done = new boolean[segments.size()];
        List<Polyline> out = new ArrayList<>();
        // zuerst offene Züge ab einem freien Ende
        for (int i = 0; i < segments.size(); i++) {
            for (int side = 0; side < 2; side++) {
                if (!done[i] && partner[i * 2 + side] < 0) {
                    out.add(walk(segments, partner, done, i, side == 1));
                }
            }
        }
        // dann geschlossene Züge
        for (int i = 0; i < segments.size(); i++) {
            if (!done[i]) {
                Polyline p = walk(segments, partner, done, i, false);
                List<Vec2> pts = new ArrayList<>(p.points());
                pts.remove(pts.size() - 1);
                out.add(new Polyline(pts, true));
            }
        }
        return out;
    }

    /** Läuft vom Ende {@code startAtB} der Strecke {@code seg} los. */
    private static Polyline walk(List<Segment> segs, int[] partner, boolean[] done, int seg, boolean startAtB) {
        List<Vec2> pts = new ArrayList<>();
        int cur = seg;
        boolean fromB = startAtB;
        Segment s0 = segs.get(cur);
        pts.add(fromB ? s0.b() : s0.a());
        while (cur >= 0 && !done[cur]) {
            done[cur] = true;
            Segment s = segs.get(cur);
            pts.add(fromB ? s.a() : s.b());
            int exitEnd = cur * 2 + (fromB ? 0 : 1);
            int next = partner[exitEnd];
            if (next < 0) {
                break;
            }
            cur = next / 2;
            fromB = (next % 2) == 1;
        }
        return new Polyline(pts, false);
    }

    private static void link(int[] partner, End e1, End e2) {
        int i1 = e1.seg() * 2 + (e1.atB() ? 1 : 0), i2 = e2.seg() * 2 + (e2.atB() ? 1 : 0);
        if (e1.seg() == e2.seg()) {
            return;
        }
        partner[i1] = i2;
        partner[i2] = i1;
    }

    /** Richtung vom Knoten weg entlang der Strecke. */
    private static Vec2 outward(List<Segment> segs, End e) {
        Segment s = segs.get(e.seg());
        return (e.atB() ? s.a().sub(s.b()) : s.b().sub(s.a())).normalize();
    }

    private static String key(Vec2 v, double tol) {
        return Math.round(v.x() / tol) + ":" + Math.round(v.y() / tol);
    }
}
