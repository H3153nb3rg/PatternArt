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
        double theta = Math.toRadians(v.contactAngle);
        if (v.contactAngle <= 0 || v.contactAngle >= 90) {
            throw new IllegalArgumentException("Kontaktwinkel muss zwischen 0 und 90 Grad liegen, war " + v.contactAngle);
        }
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
            for (Segment s : starLines(f, theta, v.contactOffset)) {
                pattern.add(new Primitive.Line(s, LineRole.PATTERN));
                Vec2 ext = s.a().add(s.direction().mul(1.5));
                rays.add(new Primitive.Line(new Segment(s.a(), ext), LineRole.AUXILIARY));
            }
        }
        List<ConstructionStep> steps = List.of(
                new ConstructionStep("Kachelung: " + tiling.label(), grid),
                new ConstructionStep("Inkreise der regelmäßigen Vielecke", circles),
                new ConstructionStep(String.format("Strahlen an den Kantenmitten unter %.1f°", v.contactAngle), rays),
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
        Polygon f = face.ccw();
        List<Ray> forward = new ArrayList<>(), backward = new ArrayList<>();
        for (int i = 0; i < f.size(); i++) {
            Segment e = f.edge(i);
            Vec2 d = e.direction().normalize();
            Vec2 m = e.midpoint();
            double half = offset * e.length() / 2;
            forward.add(new Ray(m.add(d.mul(half)), rotate(d, theta), i, true));
            backward.add(new Ray(m.sub(d.mul(half)), rotate(d.mul(-1), -theta), i, false));
        }
        List<Match> candidates = new ArrayList<>();
        double eps = 1e-7;
        for (Ray a : forward) {
            for (Ray b : backward) {
                if (a.edge() == b.edge()) {
                    continue;
                }
                double denom = a.dir().cross(b.dir());
                if (Math.abs(denom) < Geometry.EPS) {
                    continue;
                }
                Vec2 diff = b.start().sub(a.start());
                double ta = diff.cross(b.dir()) / denom;
                double tb = diff.cross(a.dir()) / denom;
                if (ta <= eps || tb <= eps) {
                    continue;
                }
                Vec2 p = a.start().add(a.dir().mul(ta));
                if (!f.contains(p, 1e-6)) {
                    continue;
                }
                candidates.add(new Match(a, b, p, ta + tb));
            }
        }
        candidates.sort(Comparator.comparingDouble(Match::cost));
        boolean[] usedF = new boolean[f.size()], usedB = new boolean[f.size()];
        List<Segment> out = new ArrayList<>();
        for (Match m : candidates) {
            if (usedF[m.r1().edge()] || usedB[m.r2().edge()]) {
                continue;
            }
            usedF[m.r1().edge()] = true;
            usedB[m.r2().edge()] = true;
            out.add(new Segment(m.r1().start(), m.point()));
            out.add(new Segment(m.r2().start(), m.point()));
        }
        return out;
    }

    private static Vec2 rotate(Vec2 v, double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return new Vec2(v.x() * c - v.y() * s, v.x() * s + v.y() * c);
    }
}
