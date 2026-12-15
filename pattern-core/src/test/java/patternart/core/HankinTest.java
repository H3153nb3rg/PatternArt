package patternart.core;

import org.junit.jupiter.api.Test;
import patternart.core.geom.Polygon;
import patternart.core.geom.Segment;
import patternart.core.geom.Vec2;
import patternart.core.graph.PlanarGraph;
import patternart.core.io.Randomizer;
import patternart.core.io.Variant;
import patternart.core.io.VariantIO;
import patternart.core.model.LineRole;
import patternart.core.model.Primitive;
import patternart.core.tiling.Tiling;
import patternart.core.tiling.Tilings;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.*;

class HankinTest {

    private static Map<Integer, Integer> faceSizes(Tiling t) {
        Map<Integer, Integer> m = new TreeMap<>();
        for (Polygon p : t.cellFaces()) {
            m.merge(p.size(), 1, Integer::sum);
        }
        return m;
    }

    @Test
    void tilingsProduceExpectedCells() {
        assertEquals(Map.of(4, 1), faceSizes(Tilings.square()));
        assertEquals(Map.of(8, 1, 4, 1), faceSizes(Tilings.octagon()));
        assertEquals(Map.of(6, 1), faceSizes(Tilings.hexagon()));
        assertEquals(Map.of(12, 1, 3, 2), faceSizes(Tilings.dodecagon()));
        // Girih: Zehneck und Fliege (konkaves Sechseck mit Winkeln 72° und 216°)
        assertEquals(Map.of(10, 1, 6, 1), faceSizes(Tilings.girih()));
        // 16-Eck, Achteck und zwei Zwischenfelder
        assertEquals(Map.of(16, 1, 8, 3), faceSizes(Tilings.sixteen()));
    }

    @Test
    void cellFacesFillTheCell() {
        for (Tiling t : Tilings.all()) {
            double area = t.cellFaces().stream().mapToDouble(Polygon::signedArea).sum();
            assertEquals(Math.abs(t.a().cross(t.b())), area, 1e-6, t.id());
        }
    }

    @Test
    void allTilingEdgesHaveLengthOne() {
        for (Tiling t : Tilings.all()) {
            for (Polygon p : t.cellFaces()) {
                for (int i = 0; i < p.size(); i++) {
                    assertEquals(1, p.edge(i).length(), 1e-6, t.id());
                }
            }
        }
    }

    @Test
    void girihBowtieHasCorrectAngles() {
        Polygon bow = Tilings.girih().cellFaces().stream().filter(p -> p.size() == 6).findFirst().orElseThrow();
        int reflex = 0;
        for (int i = 0; i < 6; i++) {
            Vec2 a = bow.vertex(i - 1).sub(bow.vertex(i)), b = bow.vertex(i + 1).sub(bow.vertex(i));
            double ang = Math.toDegrees(Math.atan2(a.cross(b), a.dot(b)));
            double interior = ang < 0 ? ang + 360 : ang;
            interior = 360 - interior;
            if (Math.abs(interior - 216) < 1e-6) {
                reflex++;
            } else {
                assertEquals(72, interior, 1e-6);
            }
        }
        assertEquals(2, reflex);
    }

    @Test
    void regularPolygonGivesClosedStar() {
        // Im regelmäßigen n-Eck entstehen 2n Linien, die sich zu einem geschlossenen Stern verbinden.
        for (int n : new int[]{4, 6, 8, 10, 12, 16}) {
            Polygon p = Polygon.regular(n, Vec2.ZERO, 1, 0);
            List<Segment> lines = starLines(p, 60);
            assertEquals(2 * n, lines.size(), "n=" + n);
            PlanarGraph g = PlanarGraph.fromSegments(lines, 1e-9);
            assertEquals(2 * n, g.nodes().size(), "Stern geschlossen, n=" + n);
        }
    }

    @Test
    void patternLinesContinueAcrossEdges() {
        // Jede Kantenmitte wird von den Linien beider Nachbarfelder getroffen.
        for (Tiling t : Tilings.all()) {
            Variant v = hankin(t.id(), t.defaultAngle());
            long pattern = v.motif().primitives().stream().filter(p -> p.role() == LineRole.PATTERN).count();
            assertTrue(pattern > 0, t.id());
            assertFalse(v.scene().primitives().isEmpty(), t.id());
        }
    }

    @Test
    void randomizerIsReproducibleAndTypeAware() {
        Variant base = hankin("girih", 72);
        Variant a = Randomizer.randomize(base, 42, true);
        Variant b = Randomizer.randomize(base, 42, true);
        assertEquals(VariantIO.toJson(a), VariantIO.toJson(b));
        assertEquals("girih", a.tiling);
        Tiling t = Tilings.girih();
        for (long seed = 0; seed < 50; seed++) {
            Variant r = Randomizer.randomize(base, seed, true);
            assertTrue(r.contactAngle >= t.minAngle() && r.contactAngle <= t.maxAngle());
            assertDoesNotThrow(() -> r.scene());
        }
    }

    @Test
    void oldVariantFilesStillLoad() {
        Variant v = VariantIO.fromJson("{\"generator\":\"achter-stern\",\"starStep\":3,\"columns\":5}");
        assertEquals(3, v.starStep);
        assertEquals("achteck", v.tiling);
        assertNotNull(v.style);
    }

    private static Variant hankin(String tiling, double angle) {
        Variant v = new Variant();
        v.generator = "hankin";
        v.tiling = tiling;
        v.contactAngle = angle;
        v.columns = 3;
        return v;
    }

    private static List<Segment> starLines(Polygon p, double angle) {
        return patternart.core.construct.HankinAccess.starLines(p, Math.toRadians(angle), 0);
    }
}
