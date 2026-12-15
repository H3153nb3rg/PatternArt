package patternart.core.geom;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Schnittpunkte und Zuschnitt, wie man sie für Zirkel-und-Lineal-Konstruktionen braucht. */
public final class Geometry {

    public static final double EPS = 1e-9;

    private Geometry() {
    }

    /** Schnittpunkt der Geraden durch p1,p2 mit der Geraden durch q1,q2; leer bei parallelen Geraden. */
    public static Optional<Vec2> intersectLines(Vec2 p1, Vec2 p2, Vec2 q1, Vec2 q2) {
        Vec2 r = p2.sub(p1);
        Vec2 s = q2.sub(q1);
        double denom = r.cross(s);
        if (Math.abs(denom) < EPS) {
            return Optional.empty();
        }
        double t = q1.sub(p1).cross(s) / denom;
        return Optional.of(p1.add(r.mul(t)));
    }

    /** Schnittpunkte der Geraden durch p1,p2 mit einem Kreis (0, 1 oder 2 Punkte, entlang p1→p2 sortiert). */
    public static List<Vec2> intersectLineCircle(Vec2 p1, Vec2 p2, Circle circle) {
        Vec2 d = p2.sub(p1);
        Vec2 f = p1.sub(circle.center());
        double a = d.dot(d);
        double b = 2 * f.dot(d);
        double c = f.dot(f) - circle.radius() * circle.radius();
        double disc = b * b - 4 * a * c;
        List<Vec2> out = new ArrayList<>(2);
        if (disc < -EPS) {
            return out;
        }
        if (Math.abs(disc) <= EPS) {
            out.add(p1.add(d.mul(-b / (2 * a))));
            return out;
        }
        double sq = Math.sqrt(disc);
        out.add(p1.add(d.mul((-b - sq) / (2 * a))));
        out.add(p1.add(d.mul((-b + sq) / (2 * a))));
        return out;
    }

    /** Schnittpunkte zweier Kreise (0, 1 oder 2 Punkte). */
    public static List<Vec2> intersectCircles(Circle c1, Circle c2) {
        List<Vec2> out = new ArrayList<>(2);
        double d = c1.center().distance(c2.center());
        if (d < EPS || d > c1.radius() + c2.radius() + EPS || d < Math.abs(c1.radius() - c2.radius()) - EPS) {
            return out;
        }
        double a = (c1.radius() * c1.radius() - c2.radius() * c2.radius() + d * d) / (2 * d);
        double h2 = c1.radius() * c1.radius() - a * a;
        double h = h2 <= 0 ? 0 : Math.sqrt(h2);
        Vec2 dir = c2.center().sub(c1.center()).mul(1 / d);
        Vec2 mid = c1.center().add(dir.mul(a));
        Vec2 perp = new Vec2(-dir.y(), dir.x());
        out.add(mid.add(perp.mul(h)));
        if (h > EPS) {
            out.add(mid.sub(perp.mul(h)));
        }
        return out;
    }

    /** Schneidet die unendliche Gerade durch p1,p2 auf ein Rechteck zu. */
    public static Optional<Segment> clipLine(Vec2 p1, Vec2 p2, Rect rect) {
        return clip(p1, p2, rect, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY);
    }

    /** Schneidet eine Strecke auf ein Rechteck zu (Liang-Barsky). */
    public static Optional<Segment> clipSegment(Segment s, Rect rect) {
        return clip(s.a(), s.b(), rect, 0, 1);
    }

    private static Optional<Segment> clip(Vec2 p, Vec2 q, Rect rect, double t0, double t1) {
        double dx = q.x() - p.x();
        double dy = q.y() - p.y();
        double[] pv = {-dx, dx, -dy, dy};
        double[] qv = {p.x() - rect.minX(), rect.maxX() - p.x(), p.y() - rect.minY(), rect.maxY() - p.y()};
        for (int i = 0; i < 4; i++) {
            if (Math.abs(pv[i]) < EPS) {
                if (qv[i] < -EPS) {
                    return Optional.empty();
                }
            } else {
                double t = qv[i] / pv[i];
                if (pv[i] < 0) {
                    t0 = Math.max(t0, t);
                } else {
                    t1 = Math.min(t1, t);
                }
            }
        }
        if (t0 > t1 - EPS || Double.isInfinite(t0) || Double.isInfinite(t1)) {
            return Optional.empty();
        }
        Vec2 d = q.sub(p);
        return Optional.of(new Segment(p.add(d.mul(t0)), p.add(d.mul(t1))));
    }
}
