package patternart.core;

import org.junit.jupiter.api.Test;
import patternart.core.geom.Segment;
import patternart.core.geom.Vec2;
import patternart.core.io.Variant;
import patternart.core.model.LineRole;
import patternart.core.model.Motif;
import patternart.core.model.Primitive;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EightFoldStarTest {

    private static List<Segment> patternLines(int k) {
        Variant v = new Variant();
        v.starStep = k;
        Motif m = v.motif();
        return m.primitives().stream()
                .filter(p -> p.role() == LineRole.PATTERN)
                .map(p -> ((Primitive.Line) p).segment())
                .toList();
    }

    @Test
    void starHasSixteenEdgesWithTipsOnTheCircle() {
        List<Segment> lines = patternLines(2);
        assertEquals(16, lines.size());
        for (int i = 0; i < 16; i += 2) {
            assertEquals(1, lines.get(i).a().length(), 1e-9, "Spitze liegt auf dem Inkreis");
        }
    }

    @Test
    void notchRadiusMatchesStarPolygon() {
        // Die Sehnen haben Abstand cos(k*pi/8) zur Mitte, ihre Normalen sind um (k-1)*pi/8 gegeneinander gedreht.
        for (int k : new int[]{2, 3}) {
            double expected = Math.cos(k * Math.PI / 8) / Math.cos((k - 1) * Math.PI / 8);
            for (Segment s : patternLines(k)) {
                double r = Math.min(s.a().length(), s.b().length());
                assertEquals(expected, r, 1e-9, "Stern {8/" + k + "}");
            }
        }
    }

    @Test
    void starIsClosedOutline() {
        List<Segment> lines = patternLines(3);
        for (int i = 0; i < lines.size(); i++) {
            Vec2 end = lines.get(i).b();
            Vec2 nextStart = lines.get((i + 1) % lines.size()).a();
            assertTrue(end.approx(nextStart, 1e-9), "Umriss geschlossen bei " + i);
        }
    }

    @Test
    void stepsAreInDrawingOrder() {
        Motif m = new Variant().motif();
        assertEquals(5, m.steps().size());
        assertEquals(LineRole.GRID, m.steps().get(0).primitives().get(0).role());
        assertEquals(LineRole.PATTERN, m.steps().get(4).primitives().get(0).role());
    }

    @Test
    void rejectsUnsupportedStep() {
        Variant v = new Variant();
        v.starStep = 4;
        assertThrows(IllegalArgumentException.class, v::motif);
    }
}
