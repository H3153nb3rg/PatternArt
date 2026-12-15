package patternart.core.construct;

import patternart.core.geom.Circle;
import patternart.core.geom.Geometry;
import patternart.core.geom.Segment;
import patternart.core.geom.Vec2;
import patternart.core.io.Variant;
import patternart.core.model.ConstructionStep;
import patternart.core.model.LineRole;
import patternart.core.model.Motif;
import patternart.core.model.Primitive;

import java.util.ArrayList;
import java.util.List;

/**
 * Achtstrahliger Stern mit Zirkel und Lineal in einer quadratischen Kachel.
 *
 * <ol>
 *     <li>Quadratische Kachel von -1 bis 1</li>
 *     <li>Inkreis mit Radius 1</li>
 *     <li>Mittellinien und Diagonalen teilen den Kreis in 8 gleiche Teile (Punkte P0 bis P7)</li>
 *     <li>Sehnen von jedem Punkt zum k-ten Nachbarn ergeben das Sternpolygon {8/k}</li>
 *     <li>Der äußere Umriss des Sternpolygons ist die Musterlinie</li>
 * </ol>
 *
 * Mit k = 2 entsteht aus zwei Quadraten der klassische Stern, der wiederholt das Stern-und-Kreuz-Muster ergibt.
 * Mit k = 3 entsteht ein schlankerer Stern mit tieferen Einschnitten.
 */
public final class EightFoldStarConstruction implements PatternGenerator {

    public static final String ID = "achter-stern";
    private static final int N = 8;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Motif build(Variant variant) {
        int k = variant.starStep;
        if (k != 2 && k != 3) {
            throw new IllegalArgumentException("Sternschritt muss 2 oder 3 sein, war " + k);
        }
        List<ConstructionStep> steps = new ArrayList<>();

        Vec2 c00 = new Vec2(-1, -1), c10 = new Vec2(1, -1), c11 = new Vec2(1, 1), c01 = new Vec2(-1, 1);
        steps.add(new ConstructionStep("Quadratische Kachel", List.of(
                line(c00, c10, LineRole.GRID), line(c10, c11, LineRole.GRID),
                line(c11, c01, LineRole.GRID), line(c01, c00, LineRole.GRID))));

        steps.add(new ConstructionStep("Inkreis", List.of(
                new Primitive.Ring(new Circle(Vec2.ZERO, 1), LineRole.CONSTRUCTION_CIRCLE))));

        steps.add(new ConstructionStep("Mittellinien und Diagonalen teilen den Kreis in 8 Teile", List.of(
                line(new Vec2(-1, 0), new Vec2(1, 0), LineRole.AUXILIARY),
                line(new Vec2(0, -1), new Vec2(0, 1), LineRole.AUXILIARY),
                line(c00, c11, LineRole.AUXILIARY),
                line(c10, c01, LineRole.AUXILIARY))));

        Vec2[] p = divisionPoints();

        List<Primitive> chords = new ArrayList<>();
        for (int i = 0; i < N; i++) {
            int j = (i + k) % N;
            if (k * 2 == N && j < i) {
                continue;
            }
            chords.add(line(p[i], p[j], LineRole.AUXILIARY));
        }
        steps.add(new ConstructionStep("Sehnen zum " + k + ". Nachbarpunkt: Sternpolygon {8/" + k + "}", chords));

        List<Primitive> star = new ArrayList<>();
        for (Segment s : starOutline(p, k)) {
            star.add(new Primitive.Line(s, LineRole.PATTERN));
        }
        steps.add(new ConstructionStep("Umriss des Sterns als Musterlinie", star));

        return new Motif(steps, new Vec2(2, 0), new Vec2(0, 2));
    }

    /** Die 8 Teilungspunkte auf dem Inkreis, beginnend bei (1, 0). */
    static Vec2[] divisionPoints() {
        Vec2[] p = new Vec2[N];
        for (int i = 0; i < N; i++) {
            p[i] = Vec2.polar(1, i * 2 * Math.PI / N);
        }
        return p;
    }

    /** 16 Strecken: von jeder Spitze zum Einschnitt und weiter zur nächsten Spitze. */
    static List<Segment> starOutline(Vec2[] p, int k) {
        List<Segment> out = new ArrayList<>(2 * N);
        for (int i = 0; i < N; i++) {
            Vec2 tip = p[i];
            Vec2 next = p[(i + 1) % N];
            Vec2 notch = Geometry.intersectLines(tip, p[(i + k) % N], next, p[(i + 1 - k + N) % N])
                    .orElseThrow(() -> new IllegalStateException("Sehnen sind parallel"));
            out.add(new Segment(tip, notch));
            out.add(new Segment(notch, next));
        }
        return out;
    }

    private static Primitive line(Vec2 a, Vec2 b, LineRole role) {
        return new Primitive.Line(new Segment(a, b), role);
    }
}
