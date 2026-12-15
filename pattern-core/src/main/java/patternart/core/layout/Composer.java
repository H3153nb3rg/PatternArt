package patternart.core.layout;

import patternart.core.geom.Polygon;
import patternart.core.geom.Segment;
import patternart.core.geom.Vec2;
import patternart.core.model.Face;
import patternart.core.model.LineRole;
import patternart.core.model.Primitive;
import patternart.core.model.Scene;

import java.util.ArrayList;
import java.util.List;

/**
 * Zentralkomposition (Phase 7): schneidet die angeordnete Szene auf ein Medaillon in der Mitte und auf
 * Viertelmedaillons in den Rahmenecken zu und fügt deren Umrisse und den Rahmen als Musterlinien hinzu.
 * So werden sie wie alle Musterlinien als Band, mit Flechtung und im Video gezeichnet.
 */
public final class Composer {

    /** Stützpunkte für Kreisumrisse. */
    static final int CIRCLE_SAMPLES = 192;

    private Composer() {
    }

    /**
     * @param scene    angeordnete Szene; die Mittelrosette liegt in der Seitenmitte
     * @param cs       Einstellungen
     * @param layout   Seitenmaße
     * @param rosette  Umriss der Mittelrosette in Seitenkoordinaten oder {@code null} (dann immer Kreis)
     */
    public static Scene apply(Scene scene, CompositionSettings cs, PageLayout layout, Polygon rosette) {
        double b = layout.bleedMm();
        double x0 = b + cs.frameMm, y0 = b + cs.frameMm;
        double x1 = b + layout.trimWidthMm() - cs.frameMm, y1 = b + layout.trimHeightMm() - cs.frameMm;
        double inset = cs.frameMm > 0 ? cs.innerFrameMm : 0;
        double ix0 = x0 + inset, iy0 = y0 + inset, ix1 = x1 - inset, iy1 = y1 - inset;
        Vec2 c = new Vec2(scene.widthMm() / 2, scene.heightMm() / 2);
        double r = cs.radius * Math.min(ix1 - ix0, iy1 - iy0) / 2;

        List<Polygon> regions = new ArrayList<>();
        Polygon medallion = "vieleck".equals(cs.shape) && rosette != null ? scaled(rosette, c, r) : circle(c, r, CIRCLE_SAMPLES);
        regions.add(medallion.ccw());
        Polygon inner = rect(ix0, iy0, ix1, iy1);
        if (cs.corner > 0) {
            double dist = new Vec2(ix0, iy0).distance(c);
            double rc = Math.min(cs.corner * r, dist - r - Math.max(3, 0.08 * r));
            if (rc > 1) {
                for (Vec2 corner : List.of(new Vec2(ix0, iy0), new Vec2(ix1, iy0), new Vec2(ix1, iy1), new Vec2(ix0, iy1))) {
                    Polygon q = clipPolygon(circle(corner, rc, CIRCLE_SAMPLES), inner);
                    if (q != null) {
                        regions.add(q.ccw());
                    }
                }
            }
        }

        // Fond mit Muster: Linien werden nur auf den Rahmen zugeschnitten, die Umrisse liegen als Bänder darüber
        List<Polygon> outlines = regions;
        if (cs.background) {
            regions = List.of(inner.ccw());
        }
        List<Primitive> prims = new ArrayList<>();
        for (Primitive p : scene.primitives()) {
            if (p instanceof Primitive.Line l) {
                for (Polygon reg : regions) {
                    Segment s = clipSegment(l.segment(), reg);
                    if (s != null) {
                        prims.add(new Primitive.Line(s, l.role()));
                    }
                }
            } else if (p instanceof Primitive.Ring ring) {
                for (Polygon reg : regions) {
                    if (reg.contains(ring.circle().center(), 0)) {
                        prims.add(ring);
                        break;
                    }
                }
            }
        }
        // Umrisse als Musterlinien: Medaillon, Eckmedaillons, Rahmen
        for (Polygon reg : outlines) {
            addOutline(prims, reg, inner);
        }
        if (cs.frameMm > 0) {
            addOutline(prims, rect(x0, y0, x1, y1), null);
            if (inset > 0) {
                addOutline(prims, inner, null);
            }
        }

        // Farbige Felder nur in Medaillon und Ecken; mit Fond laufen im Grund nur die Bänder weiter
        List<Face> faces = new ArrayList<>();
        for (Face f : scene.faces()) {
            for (Polygon reg : outlines) {
                Polygon q = clipPolygon(f.polygon(), reg);
                if (q != null && Math.abs(q.signedArea()) > 1e-6) {
                    faces.add(new Face(q, f.colorIndex()));
                }
            }
        }
        List<Vec2> zones = new ArrayList<>();
        for (Vec2 z : scene.zoneCenters()) {
            for (Polygon reg : regions) {
                if (reg.contains(z, 0)) {
                    zones.add(z);
                    break;
                }
            }
        }
        return new Scene(prims, scene.widthMm(), scene.heightMm(), faces, zones, scene.zoneRadiusMm());
    }

    /** Umriss eines Bereichs; Kanten, die auf dem inneren Rahmen liegen, entfallen (der Rahmen zeichnet sie). */
    private static void addOutline(List<Primitive> out, Polygon p, Polygon frame) {
        for (int i = 0; i < p.size(); i++) {
            Segment e = p.edge(i);
            if (frame != null && onBoundary(e, frame)) {
                continue;
            }
            out.add(new Primitive.Line(e, LineRole.PATTERN));
        }
    }

    private static boolean onBoundary(Segment e, Polygon frame) {
        for (int i = 0; i < frame.size(); i++) {
            Segment f = frame.edge(i);
            Vec2 d = f.direction().normalize();
            if (Math.abs(d.cross(e.a().sub(f.a()))) < 1e-7 && Math.abs(d.cross(e.b().sub(f.a()))) < 1e-7) {
                return true;
            }
        }
        return false;
    }

    static Polygon circle(Vec2 c, double r, int n) {
        List<Vec2> v = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double a = 2 * Math.PI * (i + 0.5) / n;
            v.add(new Vec2(c.x() + r * Math.cos(a), c.y() + r * Math.sin(a)));
        }
        return new Polygon(v);
    }

    static Polygon rect(double x0, double y0, double x1, double y1) {
        return new Polygon(List.of(new Vec2(x0, y0), new Vec2(x1, y0), new Vec2(x1, y1), new Vec2(x0, y1)));
    }

    /** Vieleck um c so vergrößert, dass seine Ecken auf dem Kreis mit Radius r liegen. */
    static Polygon scaled(Polygon p, Vec2 c, double r) {
        Vec2 pc = p.centroid();
        double rr = 0;
        for (Vec2 v : p.vertices()) {
            rr = Math.max(rr, v.distance(pc));
        }
        List<Vec2> out = new ArrayList<>();
        for (Vec2 v : p.vertices()) {
            out.add(c.add(v.sub(pc).mul(r / rr)));
        }
        return new Polygon(out);
    }

    /** Strecke auf ein konvexes Vieleck zuschneiden (Cyrus-Beck); {@code null}, wenn nichts übrig bleibt. */
    static Segment clipSegment(Segment s, Polygon convex) {
        Polygon p = convex.ccw();
        Vec2 a = s.a(), d = s.b().sub(s.a());
        double t0 = 0, t1 = 1;
        for (int i = 0; i < p.size(); i++) {
            Segment e = p.edge(i);
            Vec2 ed = e.direction();
            // innen: links der Kante, also ed × (x − e.a) ≥ 0
            double num = ed.cross(a.sub(e.a()));
            double den = ed.cross(d);
            if (Math.abs(den) < 1e-14) {
                if (num < 0) {
                    return null;
                }
                continue;
            }
            double t = -num / den;
            if (den > 0) {
                t0 = Math.max(t0, t);
            } else {
                t1 = Math.min(t1, t);
            }
            if (t0 > t1) {
                return null;
            }
        }
        if (t1 - t0 < 1e-9) {
            return null;
        }
        return new Segment(a.add(d.mul(t0)), a.add(d.mul(t1)));
    }

    /** Vieleck auf ein konvexes Vieleck zuschneiden (Sutherland-Hodgman); {@code null}, wenn nichts übrig bleibt. */
    static Polygon clipPolygon(Polygon subject, Polygon convex) {
        Polygon c = convex.ccw();
        List<Vec2> pts = new ArrayList<>(subject.vertices());
        for (int i = 0; i < c.size() && !pts.isEmpty(); i++) {
            Segment e = c.edge(i);
            Vec2 ed = e.direction();
            List<Vec2> next = new ArrayList<>();
            for (int k = 0; k < pts.size(); k++) {
                Vec2 cur = pts.get(k), prev = pts.get((k + pts.size() - 1) % pts.size());
                double sc = ed.cross(cur.sub(e.a())), sp = ed.cross(prev.sub(e.a()));
                if (sc >= 0) {
                    if (sp < 0) {
                        next.add(prev.add(cur.sub(prev).mul(sp / (sp - sc))));
                    }
                    next.add(cur);
                } else if (sp >= 0) {
                    next.add(prev.add(cur.sub(prev).mul(sp / (sp - sc))));
                }
            }
            pts = next;
        }
        return pts.size() >= 3 ? new Polygon(pts) : null;
    }
}
