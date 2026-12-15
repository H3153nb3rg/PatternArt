package patternart.core;

import org.junit.jupiter.api.Test;
import patternart.core.color.Oklch;
import patternart.core.color.Palette;
import patternart.core.color.Palettes;
import patternart.core.fill.FaceFinder;
import patternart.core.fill.MotifFace;
import patternart.core.fill.RenderMode;
import patternart.core.geom.Polylines;
import patternart.core.geom.Segment;
import patternart.core.geom.Vec2;
import patternart.core.io.Randomizer;
import patternart.core.io.Variant;
import patternart.core.io.VariantIO;
import patternart.core.model.Motif;
import patternart.core.model.Scene;
import patternart.core.tiling.Tiling;
import patternart.core.tiling.Tilings;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FillTest {

    private static Variant hankin(String tiling) {
        Variant v = new Variant();
        v.generator = "hankin";
        v.tiling = tiling;
        v.contactAngle = Tilings.byId(tiling).defaultAngle();
        return v;
    }

    @Test
    void starAndCrossHasTwoFieldClasses() {
        List<MotifFace> faces = FaceFinder.find(new Variant().motif());
        assertEquals(2, faces.size());
        assertEquals(2, faces.stream().mapToInt(MotifFace::shapeClass).distinct().count());
        assertNotEquals(faces.get(0).colorIndex(), faces.get(1).colorIndex(), "Stern und Kreuz grenzen aneinander");
    }

    @Test
    void facesCoverTheCellForClosedPatterns() {
        // Ohne Kontaktabstand bilden die Musterlinien ein geschlossenes Netz: die Felder füllen die Zelle.
        for (Tiling t : Tilings.all()) {
            Motif m = hankin(t.id()).motif();
            double area = FaceFinder.find(m).stream().mapToDouble(f -> f.polygon().signedArea()).sum();
            assertEquals(Math.abs(m.latticeA().cross(m.latticeB())), area, 1e-6, t.id());
        }
    }

    @Test
    void sameShapeSameClass() {
        List<MotifFace> faces = FaceFinder.find(hankin("achteck").motif());
        for (MotifFace a : faces) {
            for (MotifFace b : faces) {
                if (a.shapeClass() == b.shapeClass()) {
                    assertEquals(a.polygon().signedArea(), b.polygon().signedArea(), 1e-6);
                    assertEquals(a.colorIndex(), b.colorIndex());
                }
            }
        }
    }

    @Test
    void oklchConversion() {
        assertEquals("#FFFFFF", Oklch.toHex(1, 0, 0));
        assertEquals("#000000", Oklch.toHex(0, 0, 0));
        String grey = Oklch.toHex(0.6, 0, 0);
        assertEquals(grey.substring(1, 3), grey.substring(3, 5));
        // sehr bunte Werte werden in den sRGB-Bereich zurückgeholt
        assertTrue(Oklch.toHex(0.7, 0.5, 140).matches("#[0-9A-F]{6}"));
    }

    @Test
    void harmonicPalettesHaveSixValidColors() {
        for (String scheme : Palettes.SCHEMES) {
            Palette p = Palettes.harmonic(scheme, 200, 0.12);
            assertEquals(6, p.fields().size());
            for (String c : p.fields()) {
                assertTrue(c.matches("#[0-9A-F]{6}"), scheme + " " + c);
            }
        }
    }

    @Test
    void polylinesJoinCornersAndRunStraightThroughCrossings() {
        Vec2 a = new Vec2(0, 0), b = new Vec2(1, 0), c = new Vec2(1, 1), d = new Vec2(0, 1);
        List<Polylines.Polyline> square = Polylines.chain(List.of(
                new Segment(a, b), new Segment(c, b), new Segment(c, d), new Segment(d, a)), 1e-6);
        assertEquals(1, square.size());
        assertTrue(square.get(0).closed());
        assertEquals(4, square.get(0).points().size());

        Vec2 m = new Vec2(0, 0);
        List<Polylines.Polyline> cross = Polylines.chain(List.of(
                new Segment(new Vec2(-1, 0), m), new Segment(m, new Vec2(1, 0)),
                new Segment(new Vec2(0, -1), m), new Segment(m, new Vec2(0, 1))), 1e-6);
        assertEquals(2, cross.size());
        for (Polylines.Polyline p : cross) {
            assertEquals(3, p.points().size());
            assertFalse(p.closed());
        }
    }

    @Test
    void sceneHasFacesOnlyInFillModes() {
        Variant v = hankin("girih");
        assertTrue(v.scene().faces().isEmpty());
        v.mode = RenderMode.FLAECHE;
        Scene s = v.scene();
        assertFalse(s.faces().isEmpty());
        assertTrue(s.zoneCenters().isEmpty());
        v.zone.enabled = true;
        v.zone.every = 2;
        assertFalse(v.scene().zoneCenters().isEmpty());
    }

    @Test
    void fillSettingsSurviveJson() {
        Variant v = hankin("sechzehn");
        v.mode = RenderMode.MISCHUNG;
        v.fill.paletteName = "harmonisch";
        v.fill.scheme = "triadisch";
        v.fill.hue = 33;
        v.fill.resolve();
        v.band.widthMm = 2.5;
        v.zone.enabled = true;
        Variant back = VariantIO.fromJson(VariantIO.toJson(v));
        assertEquals(VariantIO.toJson(v), VariantIO.toJson(back));
        assertEquals(v.fill.palette, back.fill.palette);
    }

    @Test
    void oldFilesWithoutFillLoad() {
        Variant v = VariantIO.fromJson("{\"generator\":\"hankin\",\"tiling\":\"girih\",\"contactAngle\":72}");
        assertEquals(RenderMode.LINIEN, v.mode);
        assertNotNull(v.fill.palette);
        assertNotNull(v.band);
        assertNotNull(v.zone);
    }

    @Test
    void randomFillVariantsRender() {
        Variant base = hankin("zwoelfeck");
        base.mode = RenderMode.MISCHUNG;
        for (long seed = 0; seed < 20; seed++) {
            Variant r = Randomizer.randomize(base, seed, true);
            assertNotNull(r.fill.palette);
            assertDoesNotThrow(() -> r.scene());
        }
    }
}
