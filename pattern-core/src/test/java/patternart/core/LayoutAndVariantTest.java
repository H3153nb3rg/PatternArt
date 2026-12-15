package patternart.core;

import org.junit.jupiter.api.Test;
import patternart.core.io.Variant;
import patternart.core.io.VariantIO;
import patternart.core.model.LineRole;
import patternart.core.model.Primitive;
import patternart.core.model.Scene;
import patternart.core.render.Style;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class LayoutAndVariantTest {

    @Test
    void a2PortraitPageSize() {
        Scene s = new Variant().scene();
        assertEquals(420, s.widthMm(), 1e-9);
        assertEquals(594, s.heightMm(), 1e-9);
    }

    @Test
    void allLinesStayOnThePage() {
        Variant v = new Variant();
        v.columns = 5;
        v.bleedMm = 3;
        Scene s = v.scene();
        for (Primitive p : s.primitives()) {
            if (p instanceof Primitive.Line l) {
                for (var pt : new patternart.core.geom.Vec2[]{l.segment().a(), l.segment().b()}) {
                    assertTrue(pt.x() >= -1e-6 && pt.x() <= s.widthMm() + 1e-6);
                    assertTrue(pt.y() >= -1e-6 && pt.y() <= s.heightMm() + 1e-6);
                }
            }
        }
    }

    @Test
    void sharedTileEdgesAreDrawnOnce() {
        Scene s = new Variant().scene();
        Set<String> keys = new HashSet<>();
        for (Primitive p : s.primitives()) {
            if (p instanceof Primitive.Line l && p.role() == LineRole.GRID) {
                var a = l.segment().a();
                var b = l.segment().b();
                String k1 = Math.round(a.x()) + "," + Math.round(a.y()) + "-" + Math.round(b.x()) + "," + Math.round(b.y());
                String k2 = Math.round(b.x()) + "," + Math.round(b.y()) + "-" + Math.round(a.x()) + "," + Math.round(a.y());
                assertFalse(keys.contains(k1) || keys.contains(k2), "Doppelte Kachelkante " + k1);
                keys.add(k1);
            }
        }
    }

    @Test
    void columnsSetTheTileSize() {
        Variant v = new Variant();
        v.columns = 4;
        Scene s = v.scene();
        // Kachel = 105 mm, Inkreis-Radius = 52,5 mm
        assertTrue(s.primitives().stream().anyMatch(p -> p instanceof Primitive.Ring r
                && Math.abs(r.circle().radius() - 52.5) < 1e-9));
    }

    @Test
    void jsonRoundTripKeepsEverything() {
        Variant v = new Variant();
        v.name = "test";
        v.starStep = 3;
        v.columns = 6.5;
        v.landscape = true;
        v.style = Style.gold();
        Variant back = VariantIO.fromJson(VariantIO.toJson(v));
        assertEquals(VariantIO.toJson(v), VariantIO.toJson(back));
        assertEquals(Style.gold(), back.style);
    }
}
