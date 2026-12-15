package patternart.core;

import org.junit.jupiter.api.Test;
import patternart.core.fill.BandSettings;
import patternart.core.fill.Interlace;
import patternart.core.geom.Polylines;
import patternart.core.geom.Polylines.Polyline;
import patternart.core.geom.Segment;
import patternart.core.geom.Vec2;
import patternart.core.io.StylePresets;
import patternart.core.io.Variant;
import patternart.core.io.VariantIO;
import patternart.core.model.LineRole;
import patternart.core.model.Primitive;
import patternart.core.model.Scene;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InterlaceTest {

    private static Polyline line(double... xy) {
        List<Vec2> pts = new ArrayList<>();
        for (int i = 0; i < xy.length; i += 2) {
            pts.add(new Vec2(xy[i], xy[i + 1]));
        }
        return new Polyline(pts, false);
    }

    @Test
    void simpleCrossIsFound() {
        Interlace.Result r = Interlace.compute(List.of(line(-1, 0, 1, 0), line(0, -1, 0, 1)), 1e-6);
        assertEquals(1, r.crossings().size());
        Interlace.Crossing c = r.crossings().get(0);
        assertEquals(0, c.point().x(), 1e-9);
        assertEquals(0, c.point().y(), 1e-9);
        assertEquals(1, c.sinAngle(), 1e-9);
        assertNotEquals(c.overStrand(), c.underStrand());
    }

    @Test
    void tJointAndTouchAreNoCrossings() {
        // T-Stoß: ein Zug endet auf dem anderen
        Interlace.Result t = Interlace.compute(List.of(line(-1, 0, 1, 0), line(0, 0, 0, 1)), 1e-6);
        assertEquals(0, t.crossings().size());
        // Berührung: zwei Züge mit gemeinsamer Ecke, die sich nicht durchdringen
        Interlace.Result v = Interlace.compute(List.of(line(-1, 1, 0, 0, 1, 1), line(-1, -1, 0, 0, 1, -1)), 1e-6);
        assertEquals(0, v.crossings().size());
    }

    @Test
    void crossingsAlternateAlongEachStrand() {
        // Gitter aus 3 waagrechten und 3 senkrechten Linien: entlang jeder Linie über, unter, über
        List<Polyline> lines = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            lines.add(line(-1, i, 3, i));
            lines.add(line(i, -1, i, 3));
        }
        Interlace.Result r = Interlace.compute(lines, 1e-6);
        assertEquals(9, r.crossings().size());
        assertEquals(1.0, Interlace.alternationQuality(r), 1e-9);
    }

    @Test
    void allStylePresetsInterlaceCleanly() {
        for (StylePresets.Preset p : StylePresets.all()) {
            Scene s = p.load().scene();
            List<Segment> segs = new ArrayList<>();
            for (Primitive pr : s.primitives()) {
                if (pr.role() == LineRole.PATTERN && pr instanceof Primitive.Line l) {
                    segs.add(l.segment());
                }
            }
            Interlace.Result r = Interlace.compute(Polylines.chain(segs, 1e-4), 1e-4);
            assertFalse(r.crossings().isEmpty(), p.id());
            assertEquals(1.0, Interlace.alternationQuality(r), 1e-9, p.id());
        }
    }

    @Test
    void piecesWrapAroundClosedStrands() {
        Polyline square = new Polyline(List.of(new Vec2(0, 0), new Vec2(1, 0), new Vec2(1, 1), new Vec2(0, 1)), true);
        Interlace.Result r = Interlace.compute(List.of(square, line(0.5, -1, 0.5, 2)), 1e-6);
        assertEquals(2, r.crossings().size());
        Interlace.Strand st = r.strands().get(0);
        assertEquals(4, st.length(), 1e-9);
        List<Vec2> piece = st.piece(-0.25, 0.25);
        assertEquals(3, piece.size(), "Stück über den Anfang hinweg mit der Ecke (0,0)");
        assertEquals(0, piece.get(1).x(), 1e-9);
        assertEquals(0, piece.get(1).y(), 1e-9);
        double[] range = st.straightRange(0.5, 1, 1, Math.toRadians(30));
        assertEquals(0, range[0], 1e-9, "endet an der Ecke vorher");
        assertEquals(1, range[1], 1e-9, "endet an der Ecke danach");
    }

    @Test
    void bandDefaultsAndOldJson() {
        BandSettings b = new BandSettings();
        assertFalse(b.interlace);
        assertTrue(b.shadow);
        Variant old = VariantIO.fromJson("{\"band\": {\"widthMm\": 4}}");
        assertEquals(4, old.band.widthMm, 1e-9);
        assertFalse(old.band.interlace);
        assertEquals(0.3, old.band.shadowOpacity, 1e-9);
        assertTrue(StylePresets.byId("mashhad-band").load().band.interlace);
    }
}
