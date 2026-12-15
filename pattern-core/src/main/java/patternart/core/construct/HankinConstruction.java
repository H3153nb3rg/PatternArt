package patternart.core.construct;

import patternart.core.geom.Circle;
import patternart.core.geom.Geometry;
import patternart.core.geom.Polygon;
import patternart.core.geom.Segment;
import patternart.core.geom.Vec2;
import patternart.core.io.Variant;
import patternart.core.model.ConstructionStep;
import patternart.core.model.LineRole;
import patternart.core.model.Motif;
import patternart.core.model.Primitive;
import patternart.core.tiling.Tiling;
import patternart.core.tiling.Tilings;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Methode der Polygone im Kontakt (E. H. Hankin, in der Form von C. S. Kaplan).
 *
 * <p>An jeder Kantenmitte eines Feldes der Kachelung starten zwei Strahlen, die mit der Kante den
 * Kontaktwinkel bilden. Je zwei Strahlen, die sich im Feld treffen, werden bis zu ihrem Schnittpunkt
 * gezogen. Über die Kante hinweg setzen sich die Linien im Nachbarfeld fort, so entsteht das Sternmuster.</p>
 *
 * <p>Der Kontaktabstand teilt den Startpunkt in zwei Punkte links und rechts der Kantenmitte.</p>
 */
public final class HankinConstruction implements PatternGenerator {

    public static final String ID = "hankin";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Motif build(Variant v) {
        Tiling tiling = Tilings.byId(v.tiling);
        if (v.contactAngle <= 0 || v.contactAngle >= 90) {
            throw new IllegalArgumentException("Kontaktwinkel muss zwischen 0 und 90 Grad liegen, war " + v.contactAngle);
        }
        double thetaF = Math.toRadians(clampAngle(v.contactAngle + v.twist));
        double thetaB = Math.toRadians(clampAngle(v.contactAngle - v.twist));
        List<Polygon> faces = tiling.cellFaces();

        List<Primitive> grid = new ArrayList<>();
        List<Primitive> circles = new ArrayList<>();
        List<Primitive> rays = new ArrayList<>();
        List<Primitive> pattern = new ArrayList<>();
        for (Polygon f : faces) {
            for (int i = 0; i < f.size(); i++) {
                grid.add(new Primitive.Line(f.edge(i), LineRole.GRID));
            }
            if (f.isRegular(1e-6)) {
                circles.add(new Primitive.Ring(new Circle(f.centroid(), f.apothem()), LineRole.CONSTRUCTION_CIRCLE));
            }
            List<Segment> lines = null;
            boolean paired = false;
            if (v.rosette > 0 && f.isRegular(1e-6) && f.size() >= ROSETTE_MIN_SIDES) {
                lines = rosetteLines(f, thetaF, thetaB, v.contactOffset, v.rosette);
            }
            if (lines == null) {
                lines = starLines(f, thetaF, thetaB, v.contactOffset);
                paired = true;
            }
            if (!v.circleOnly) {
                for (Segment s : lines) {
                    Vec2 ext = s.a().add(s.direction().mul(1.5));
                    rays.add(new Primitive.Line(new Segment(s.a(), ext), LineRole.AUXILIARY));
                }
                for (Segment s : Curves.shape(f, lines, paired, v.swirl, v.loop)) {
                    pattern.add(new Primitive.Line(s, LineRole.PATTERN));
                }
            }
            if (v.circle > 0) {
                double r = 0;
                for (Vec2 corner : f.vertices()) {
                    r = Math.max(r, corner.distance(f.centroid()));
                }
                circles.add(new Primitive.Ring(new Circle(f.centroid(), r * v.circle), LineRole.CONSTRUCTION_CIRCLE));
                for (Segment s : Curves.circle(f.centroid(), r * v.circle)) {
                    pattern.add(new Primitive.Line(s, LineRole.PATTERN));
                }
            }
        }
        List<ConstructionStep> steps = List.of(
                new ConstructionStep("Kachelung: " + tiling.label(), grid),
                new ConstructionStep("Inkreise der regelmäßigen Vielecke", circles),
                new ConstructionStep(v.twist == 0
                        ? String.format("Strahlen an den Kantenmitten unter %.1f°", v.contactAngle)
                        : String.format("Strahlen an den Kantenmitten unter %.1f° und %.1f° (Drehung)",
                        v.contactAngle + v.twist, v.contactAngle - v.twist), rays),
                new ConstructionStep("Strahlen bis zum Schnittpunkt: Musterlinien", pattern));
        return new Motif(steps, tiling.a(), tiling.b());
    }

    /** Ein Strahl: Startpunkt, Richtung, Kante und Seite (true = zur End-Ecke der Kante geneigt). */
    private record Ray(Vec2 start, Vec2 dir, int edge, boolean towardEnd) {
    }

    private record Match(Ray r1, Ray r2, Vec2 point, double cost) {
    }

    /**
     * Musterlinien in einem Feld. Jeder zur End-Ecke geneigte Strahl wird mit einem zur Start-Ecke geneigten
     * Strahl einer anderen Kante gepaart; bevorzugt werden die Paare mit der kürzesten Gesamtlänge,
     * deren Schnittpunkt im Feld liegt.
     */
    static List<Segment> starLines(Polygon face, double theta, double offset) {
        return starLines(face, theta, theta, offset);
    }

    /**
     * Wie oben, mit getrennten Winkeln für die zur End-Ecke und die zur Start-Ecke geneigten Strahlen (Drehung).
     *
     * <p>Positiver Abstand: die Linien laufen an der Kante auseinander, die Paare werden mit den verschobenen
     * Startpunkten bestimmt. Negativer Abstand: die Linien kreuzen sich kurz hinter der Kante und bilden dort kleine
     * Rauten; welche Strahlen zusammengehören, wird dann ohne Abstand bestimmt, der Abstand verschiebt nur die
     * Startpunkte. So bleibt das Muster auch in schmalen Feldern wie der Fliege gleich aufgebaut.</p>
     */
    static List<Segment> starLines(Polygon face, double thetaF, double thetaB, double offset) {
        Polygon f = face.ccw();
        // Positiver Abstand: Paare wie in Phase 2 direkt mit verschobenen Startpunkten bestimmen.
        double pairOffset = offset > 0 ? offset : 0;
        List<Ray> forward = rays(f, thetaF, thetaB, pairOffset, true), backward = rays(f, thetaF, thetaB, pairOffset, false);
        List<Ray> forwardOff = rays(f, thetaF, thetaB, offset, true), backwardOff = rays(f, thetaF, thetaB, offset, false);
        List<Match> candidates = new ArrayList<>();
        for (Ray a : forward) {
            for (Ray b : backward) {
                if (a.edge() == b.edge()) {
                    continue;
                }
                Match m = intersect(a, b);
                if (m != null && f.contains(m.point(), 1e-6)) {
                    candidates.add(m);
                }
            }
        }
        candidates.sort(Comparator.comparingDouble(Match::cost));
        boolean[] usedF = new boolean[f.size()], usedB = new boolean[f.size()];
        List<Segment> out = new ArrayList<>();
        for (Match m : candidates) {
            int i = m.r1().edge(), j = m.r2().edge();
            if (usedF[i] || usedB[j]) {
                continue;
            }
            usedF[i] = true;
            usedB[j] = true;
            Match shifted = offset >= 0 ? m : intersect(forwardOff.get(i), backwardOff.get(j));
            if (shifted == null) {
                // Gegenläufige Strahlen auf einer Geraden (etwa an den 72°-Spitzen der Girih-Kacheln bei 54°):
                // mit Kontaktabstand liegen sie parallel, sie treffen sich dann in der Mitte ihrer Startpunkte.
                Ray a = forwardOff.get(i), b = backwardOff.get(j);
                shifted = new Match(a, b, a.start().add(b.start()).mul(0.5), 0);
            }
            out.add(new Segment(shifted.r1().start(), shifted.point()));
            out.add(new Segment(shifted.r2().start(), shifted.point()));
        }
        return out;
    }

    private static List<Ray> rays(Polygon f, double thetaF, double thetaB, double offset, boolean towardEnd) {
        List<Ray> out = new ArrayList<>();
        for (int i = 0; i < f.size(); i++) {
            Segment e = f.edge(i);
            Vec2 d = e.direction().normalize();
            Vec2 m = e.midpoint();
            double half = offset * e.length() / 2;
            out.add(towardEnd
                    ? new Ray(m.add(d.mul(half)), rotate(d, thetaF), i, true)
                    : new Ray(m.sub(d.mul(half)), rotate(d.mul(-1), -thetaB), i, false));
        }
        return out;
    }

    private static Match intersect(Ray a, Ray b) {
        double denom = a.dir().cross(b.dir());
        if (Math.abs(denom) < 1e-9) {
            // gegenläufig auf derselben Geraden: die Strecke zwischen den Startpunkten
            Vec2 ab = b.start().sub(a.start());
            if (a.dir().dot(b.dir()) < 0 && Math.abs(ab.cross(a.dir())) < 1e-7 && ab.dot(a.dir()) > 1e-7) {
                return new Match(a, b, a.start().add(ab.mul(0.5)), ab.length());
            }
            return null;
        }
        Vec2 diff = b.start().sub(a.start());
        double ta = diff.cross(b.dir()) / denom;
        double tb = diff.cross(a.dir()) / denom;
        if (ta <= 1e-7 || tb <= 1e-7) {
            return null;
        }
        return new Match(a, b, a.start().add(a.dir().mul(ta)), ta + tb);
    }

    /** Rosetten gibt es ab Achtecken. */
    public static final int ROSETTE_MIN_SIDES = 8;

    private static double clampAngle(double deg) {
        return Math.max(5, Math.min(85, deg));
    }

    /**
     * Rosette nach A. J. Lee in einem regelmäßigen Vieleck: Die Strahlen benachbarter Kanten treffen sich in den
     * Schultern P, von dort laufen gemeinsame Blattkanten zur Mitte bis W, und von W gehen die Linien des
     * Innensterns zu dessen Spitzen T. Jedes Blatt ist ein Sechseck M, P, W, T, W', P'; die Kante W–T läuft
     * parallel zur gegenüberliegenden Kante P'–M.
     *
     * @param size Länge der Blattseite P–W im Verhältnis zur Strecke M–P
     * @return die Linien oder {@code null}, wenn der Kontaktwinkel für eine Rosette zu groß ist
     */
    static List<Segment> rosetteLines(Polygon face, double thetaF, double thetaB, double offset, double size) {
        Polygon f = face.ccw();
        int n = f.size();
        Vec2 o = f.centroid();
        Vec2[] mf = new Vec2[n], mb = new Vec2[n], mid = new Vec2[n], p = new Vec2[n], w = new Vec2[n], t = new Vec2[n];
        Vec2[] df = new Vec2[n], db = new Vec2[n];
        for (int i = 0; i < n; i++) {
            Segment e = f.edge(i);
            Vec2 d = e.direction().normalize();
            mid[i] = e.midpoint();
            double half = offset * e.length() / 2;
            mf[i] = mid[i].add(d.mul(half));
            mb[i] = mid[i].sub(d.mul(half));
            df[i] = rotate(d, thetaF);
            db[i] = rotate(d.mul(-1), -thetaB);
        }
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double denom = df[i].cross(db[j]);
            if (Math.abs(denom) < Geometry.EPS) {
                return null;
            }
            Vec2 diff = mb[j].sub(mf[i]);
            double ta = diff.cross(db[j]) / denom;
            double tb = diff.cross(df[i]) / denom;
            if (ta <= 1e-7 || tb <= 1e-7) {
                return null;
            }
            p[i] = mf[i].add(df[i].mul(ta));
            if (!f.contains(p[i], 1e-9)) {
                return null;
            }
            Vec2 inward = o.sub(p[i]);
            double len = Math.min(size * ta, inward.length() * 0.85);
            w[i] = p[i].add(inward.normalize().mul(len));
        }
        for (int i = 0; i < n; i++) {
            int prev = (i - 1 + n) % n;
            // T_i: Achse der Kante i geschnitten mit der Parallelen zu P_{i-1}–M_i durch W_i
            Vec2 dir = mid[i].sub(p[prev]);
            var hit = Geometry.intersectLines(w[i], w[i].add(dir), o, mid[i]);
            if (hit.isEmpty()) {
                return null;
            }
            Vec2 ti = hit.get();
            double r = ti.sub(o).dot(mid[i].sub(o).normalize());
            if (r < -1e-9 || r > mid[i].distance(o)) {
                return null;
            }
            t[i] = ti;
        }
        List<Segment> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            out.add(new Segment(mf[i], p[i]));
            out.add(new Segment(mb[j], p[i]));
            out.add(new Segment(p[i], w[i]));
            out.add(new Segment(w[i], t[i]));
            out.add(new Segment(w[i], t[j]));
        }
        return out;
    }

    private static Vec2 rotate(Vec2 v, double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return new Vec2(v.x() * c - v.y() * s, v.x() * s + v.y() * c);
    }
}
