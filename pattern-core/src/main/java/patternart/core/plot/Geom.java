package patternart.core.plot;

import patternart.core.geom.Vec2;

/** Kleine Geometriehilfen für den Plotterexport. */
final class Geom {

    private Geom() {
    }

    /** Schnitt zweier Strecken: Parameter {t, u} auf beiden, oder null, wenn sie sich nicht schneiden. */
    static double[] intersect(Vec2 a, Vec2 b, Vec2 c, Vec2 d) {
        Vec2 r = b.sub(a), s = d.sub(c);
        double den = r.cross(s);
        if (Math.abs(den) < 1e-14 * Math.max(1, r.length() * s.length())) {
            return null;
        }
        Vec2 ac = c.sub(a);
        double t = ac.cross(s) / den, u = ac.cross(r) / den;
        if (t < -1e-12 || t > 1 + 1e-12 || u < -1e-12 || u > 1 + 1e-12) {
            return null;
        }
        return new double[]{t, u};
    }

    /** Zuschnitt einer Strecke auf ein Rechteck (Liang–Barsky); null, wenn nichts übrig bleibt. */
    static Vec2[] clip(Vec2 a, Vec2 b, double x0, double y0, double x1, double y1) {
        double t0 = 0, t1 = 1, dx = b.x() - a.x(), dy = b.y() - a.y();
        double[] p = {-dx, dx, -dy, dy};
        double[] q = {a.x() - x0, x1 - a.x(), a.y() - y0, y1 - a.y()};
        for (int i = 0; i < 4; i++) {
            if (Math.abs(p[i]) < 1e-15) {
                if (q[i] < 0) {
                    return null;
                }
            } else {
                double t = q[i] / p[i];
                if (p[i] < 0) {
                    t0 = Math.max(t0, t);
                } else {
                    t1 = Math.min(t1, t);
                }
            }
        }
        if (t0 >= t1) {
            return null;
        }
        return new Vec2[]{a.lerp(b, t0), a.lerp(b, t1)};
    }
}
