package patternart.core;

import org.junit.jupiter.api.Test;
import patternart.core.construct.EightFoldStarConstruction;
import patternart.core.construct.HankinConstruction;
import patternart.core.geom.Rect;
import patternart.core.geom.Vec2;
import patternart.core.io.Variant;
import patternart.core.model.LineRole;
import patternart.core.model.Primitive;
import patternart.core.model.Scene;
import patternart.core.tiling.Tiling;
import patternart.core.tiling.Tilings;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

/** Nahtlose Ränder: gegenüberliegende Kanten der Musterfläche schneiden die Musterlinien an denselben Stellen. */
class SeamlessTest {

    private static List<Variant> variants() {
        List<Variant> out = new ArrayList<>();
        Variant star = new Variant();
        star.generator = EightFoldStarConstruction.ID;
        out.add(star);
        for (Tiling t : Tilings.all()) {
            Variant v = new Variant();
            v.generator = HankinConstruction.ID;
            v.tiling = t.id();
            v.contactAngle = t.defaultAngle();
            out.add(v);
        }
        return out;
    }

    /** Positionen (entlang der Kante), an denen Musterlinien die Kante berühren, auf 0,01 mm gerundet. */
    private static TreeSet<Long> hits(Scene s, boolean vertical, double at) {
        TreeSet<Long> out = new TreeSet<>();
        for (Primitive p : s.primitives()) {
            if (p.role() == LineRole.PATTERN && p instanceof Primitive.Line l) {
                for (Vec2 q : new Vec2[]{l.segment().a(), l.segment().b()}) {
                    double c = vertical ? q.x() : q.y();
                    if (Math.abs(c - at) < 1e-6) {
                        out.add(Math.round((vertical ? q.y() : q.x()) * 100));
                    }
                }
            }
        }
        return out;
    }

    @Test
    void oppositeEdgesMatch() {
        for (Variant v : variants()) {
            for (double cols : new double[]{3, 4, 5.5}) {
                v.columns = cols;
                v.seamless = true;
                Scene s = v.scene();
                Rect r = s.area();
                assertNotNull(r, v.tiling);
                assertTrue(r.minX() >= -1e-9 && r.maxX() <= s.widthMm() + 1e-9, v.tiling);
                assertTrue(r.minY() >= -1e-9 && r.maxY() <= s.heightMm() + 1e-9, v.tiling);
                // mindestens eine Seite füllt das Format
                assertTrue(r.width() > s.widthMm() - 1e-6 || r.height() > s.heightMm() - 1e-6, v.tiling);
                TreeSet<Long> left = hits(s, true, r.minX()), right = hits(s, true, r.maxX());
                assertFalse(left.isEmpty(), v.tiling);
                assertEquals(left, right, v.tiling + " links/rechts, " + cols);
                boolean tenFold = v.tiling != null && (v.tiling.equals("girih") || v.tiling.equals("zehneck-sechseck"))
                        && HankinConstruction.ID.equals(v.generator);
                if (!tenFold) {
                    assertEquals(hits(s, false, r.minY()), hits(s, false, r.maxY()), v.tiling + " oben/unten, " + cols);
                }
                for (Primitive p : s.primitives()) {
                    if (p instanceof Primitive.Line l) {
                        assertTrue(r.contains(l.segment().a(), 1e-6) && r.contains(l.segment().b(), 1e-6));
                    }
                }
            }
        }
    }

    @Test
    void offByDefault() {
        assertNull(new Variant().scene().area());
    }
}
