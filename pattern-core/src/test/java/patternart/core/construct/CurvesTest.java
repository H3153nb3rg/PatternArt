package patternart.core.construct;

import org.junit.jupiter.api.Test;
import patternart.core.fill.FaceFinder;
import patternart.core.geom.Polygon;
import patternart.core.geom.Segment;
import patternart.core.geom.Vec2;
import patternart.core.io.StylePresets;
import patternart.core.io.Variant;
import patternart.core.io.VariantIO;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CurvesTest {

    @Test
    void curveKeepsEndsAndTipDirection() {
        Segment s = new Segment(new Vec2(0, 0), new Vec2(3, 0));
        List<Vec2> c = Curves.curve(s, Math.toRadians(30));
        assertTrue(c.get(0).approx(s.a(), 1e-12));
        assertTrue(c.get(c.size() - 1).approx(s.b(), 1e-12));
        Vec2 start = c.get(1).sub(c.get(0)).normalize();
        assertTrue(start.y() > 0.3, "Start nach links gedreht");
        Vec2 end = c.get(c.size() - 1).sub(c.get(c.size() - 2)).normalize();
        assertEquals(1, end.x(), 1e-2, "Spitze in alter Richtung");
    }

    @Test
    void swirlIsSmoothAcrossContactPoint() {
        // Linie V1 – P – V2 über eine Kante; beide Stücke starten in P
        Vec2 p = new Vec2(1, 1);
        Segment s1 = new Segment(p, new Vec2(3, 2)), s2 = new Segment(p, new Vec2(-1, 0));
        double phi = Math.toRadians(25);
        List<Vec2> c1 = Curves.curve(s1, phi), c2 = Curves.curve(s2, phi);
        Vec2 in = p.sub(c1.get(1)).normalize(), out = c2.get(1).sub(p).normalize();
        assertEquals(1, in.dot(out), 1e-3, "kein Knick im Kontaktpunkt");
    }

    @Test
    void loopStaysInsideFaceAndCrossesAtTip() {
        Polygon square = Polygon.regular(4, Vec2.ZERO, 2, 0);
        List<Segment> lines = HankinConstruction.starLines(square, Math.toRadians(60), 0);
        Segment s1 = lines.get(0), s2 = lines.get(1);
        List<Vec2> loop = Curves.loopAt(square, s1, s2, 0.6);
        assertNotNull(loop);
        for (Vec2 q : loop) {
            assertTrue(square.contains(q, 1e-9));
        }
        Vec2 v = s1.b();
        Vec2 u1 = v.sub(s1.a()).normalize();
        Vec2 toStart = loop.get(0).sub(v);
        assertEquals(0, u1.cross(toStart), 1e-9, "Schleife beginnt auf der Verlängerung von Linie 1");
        assertTrue(u1.dot(toStart) > 0);
    }

    @Test
    void circlesAreClosed() {
        List<Segment> c = Curves.circle(new Vec2(1, 2), 3);
        assertEquals(Curves.CIRCLE_SAMPLES, c.size());
        assertTrue(c.get(0).a().approx(c.get(c.size() - 1).b(), 1e-12));
        for (Segment s : c) {
            assertEquals(3, s.a().distance(new Vec2(1, 2)), 1e-9);
        }
    }

    @Test
    void curvedPresetsHaveFieldsAndOldJsonStaysStraight() {
        for (String id : List.of("yazd-schleifen", "umayyad", "kairouan", "chellah-sebka")) {
            Variant v = StylePresets.byId(id).load();
            assertFalse(FaceFinder.find(v.motif()).isEmpty(), id);
            Variant back = VariantIO.fromJson(VariantIO.toJson(v));
            assertEquals(VariantIO.toJson(v), VariantIO.toJson(back), id);
        }
        Variant old = VariantIO.fromJson("{\"generator\": \"hankin\", \"tiling\": \"achteck\"}");
        assertEquals(0, old.swirl);
        assertEquals(0, old.loop);
        assertEquals(0, old.circle);
        assertFalse(old.circleOnly);
    }
}
