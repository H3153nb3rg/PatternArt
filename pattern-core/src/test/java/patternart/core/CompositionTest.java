package patternart.core;

import org.junit.jupiter.api.Test;
import patternart.core.geom.Polygon;
import patternart.core.geom.Vec2;
import patternart.core.io.StylePresets;
import patternart.core.io.Variant;
import patternart.core.io.VariantIO;
import patternart.core.model.Face;
import patternart.core.model.LineRole;
import patternart.core.model.Primitive;
import patternart.core.model.Scene;

import static org.junit.jupiter.api.Assertions.*;

class CompositionTest {

    private static Variant central(boolean background) {
        Variant v = StylePresets.byId("mamluk-koran").load();
        v.composition.background = background;
        return v;
    }

    @Test
    void rosetteSitsInPageCenterAndEverythingStaysInsideFrame() {
        Variant v = central(false);
        Scene s = v.scene();
        Vec2 c = new Vec2(s.widthMm() / 2, s.heightMm() / 2);
        double inner = v.composition.frameMm + v.composition.innerFrameMm;
        double r = v.composition.radius * Math.min(s.widthMm() - 2 * inner, s.heightMm() - 2 * inner) / 2;
        boolean centerFace = false;
        for (Face f : s.faces()) {
            Polygon p = f.polygon();
            if (p.contains(c, 1e-9) && p.centroid().distance(c) < 1e-6) {
                centerFace = true;
            }
        }
        assertTrue(centerFace, "Der Innenstern der Rosette liegt genau in der Seitenmitte");
        for (Primitive p : s.primitives()) {
            if (p instanceof Primitive.Line l) {
                for (Vec2 q : new Vec2[]{l.segment().a(), l.segment().b()}) {
                    assertTrue(q.x() >= v.composition.frameMm - 1e-6 && q.x() <= s.widthMm() - v.composition.frameMm + 1e-6);
                    assertTrue(q.y() >= v.composition.frameMm - 1e-6 && q.y() <= s.heightMm() - v.composition.frameMm + 1e-6);
                }
            }
        }
        // ohne Fond: Musterlinien nur im Medaillon, in den Ecken und auf den Rahmen
        long field = s.primitives().stream().filter(p -> p instanceof Primitive.Line l && l.role() == LineRole.PATTERN)
                .map(p -> ((Primitive.Line) p).segment().midpoint())
                .filter(m -> m.distance(c) > r + 1e-6 && m.x() > inner + 60 && m.x() < s.widthMm() - inner - 60
                        && m.y() > inner + 60 && m.y() < s.heightMm() - inner - 60).count();
        assertEquals(0, field);
    }

    @Test
    void backgroundKeepsBandsButNoFieldColorsOutside() {
        Scene withField = central(true).scene(), without = central(false).scene();
        assertTrue(withField.primitives().size() > without.primitives().size());
        assertEquals(without.faces().size(), withField.faces().size(), "Feldfarben nur im Medaillon und in den Ecken");
    }

    @Test
    void offByDefaultAndOldJsonLoads() {
        Variant old = VariantIO.fromJson("{\"generator\": \"hankin\", \"tiling\": \"achteck\"}");
        assertNotNull(old.composition);
        assertFalse(old.composition.central);
        Variant v = central(true);
        assertEquals(VariantIO.toJson(v), VariantIO.toJson(VariantIO.fromJson(VariantIO.toJson(v))));
    }
}
