package patternart.core.geom;

import java.util.ArrayList;
import java.util.List;

/** Einfaches Polygon; Ecken gegen den Uhrzeigersinn (mathematisch positiv). */
public record Polygon(List<Vec2> vertices) {

    public Polygon {
        vertices = List.copyOf(vertices);
    }

    /** Regelmäßiges n-Eck mit Kantenlänge {@code edge}; {@code normalAngle} ist die Richtung der ersten Kantennormale. */
    public static Polygon regular(int n, Vec2 center, double edge, double normalAngle) {
        double r = edge / (2 * Math.sin(Math.PI / n));
        List<Vec2> v = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double a = normalAngle - Math.PI / n + i * 2 * Math.PI / n;
            v.add(center.add(Vec2.polar(r, a)));
        }
        return new Polygon(v);
    }

    public int size() { return vertices.size(); }

    public Vec2 vertex(int i) { return vertices.get(Math.floorMod(i, vertices.size())); }

    public Segment edge(int i) { return new Segment(vertex(i), vertex(i + 1)); }

    /** Vorzeichenbehaftete Fläche: positiv bei Umlauf gegen den Uhrzeigersinn. */
    public double signedArea() {
        double s = 0;
        for (int i = 0; i < size(); i++) {
            s += vertex(i).cross(vertex(i + 1));
        }
        return s / 2;
    }

    public Vec2 centroid() {
        double a = 0, cx = 0, cy = 0;
        for (int i = 0; i < size(); i++) {
            Vec2 p = vertex(i), q = vertex(i + 1);
            double c = p.cross(q);
            a += c;
            cx += (p.x() + q.x()) * c;
            cy += (p.y() + q.y()) * c;
        }
        a /= 2;
        return new Vec2(cx / (6 * a), cy / (6 * a));
    }

    public Polygon reversed() {
        List<Vec2> r = new ArrayList<>(vertices);
        java.util.Collections.reverse(r);
        return new Polygon(r);
    }

    public Polygon ccw() { return signedArea() < 0 ? reversed() : this; }

    public Polygon transform(Affine t) {
        Polygon p = new Polygon(vertices.stream().map(t::apply).toList());
        return p.ccw();
    }

    /** Punkt im Polygon oder auf dem Rand (Toleranz {@code eps}). */
    public boolean contains(Vec2 p, double eps) {
        for (int i = 0; i < size(); i++) {
            if (distanceToSegment(p, vertex(i), vertex(i + 1)) <= eps) {
                return true;
            }
        }
        boolean inside = false;
        for (int i = 0, j = size() - 1; i < size(); j = i++) {
            Vec2 a = vertex(i), b = vertex(j);
            if ((a.y() > p.y()) != (b.y() > p.y())
                    && p.x() < (b.x() - a.x()) * (p.y() - a.y()) / (b.y() - a.y()) + a.x()) {
                inside = !inside;
            }
        }
        return inside;
    }

    /** Regelmäßig: alle Kanten gleich lang und alle Ecken gleich weit vom Schwerpunkt. */
    public boolean isRegular(double eps) {
        Vec2 c = centroid();
        double r = c.distance(vertex(0));
        double e = edge(0).length();
        for (int i = 1; i < size(); i++) {
            if (Math.abs(c.distance(vertex(i)) - r) > eps || Math.abs(edge(i).length() - e) > eps) {
                return false;
            }
        }
        return true;
    }

    /** Inkreisradius eines regelmäßigen Polygons. */
    public double apothem() {
        return centroid().distance(edge(0).midpoint());
    }

    static double distanceToSegment(Vec2 p, Vec2 a, Vec2 b) {
        Vec2 d = b.sub(a);
        double len2 = d.dot(d);
        double t = len2 == 0 ? 0 : Math.max(0, Math.min(1, p.sub(a).dot(d) / len2));
        return p.distance(a.add(d.mul(t)));
    }
}
