package patternart.core;

import org.junit.jupiter.api.Test;
import patternart.core.color.Palettes;
import patternart.core.construct.HankinAccess;
import patternart.core.geom.Polygon;
import patternart.core.geom.Segment;
import patternart.core.geom.Vec2;
import patternart.core.io.StylePresets;
import patternart.core.io.Variant;
import patternart.core.io.VariantIO;
import patternart.core.model.LineRole;
import patternart.core.model.Primitive;
import patternart.core.tiling.GirihFill;
import patternart.core.tiling.Tiling;
import patternart.core.tiling.Tilings;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.*;

/** Phase 3b: Girih-Kacheln, Rosetten, Drehung, neue Paletten und Stilvorlagen. */
class StyleConsolidationTest {

    @Test
    void girihShapesHaveUnitEdgesAndKnownAreas() {
        double[] areas = {7.694, 1.720, 2.127, 1.314, 0.951};
        List<Polygon> shapes = GirihFill.shapes();
        for (int k = 0; k < shapes.size(); k++) {
            Polygon s = shapes.get(k);
            for (int i = 0; i < s.size(); i++) {
                assertEquals(1, s.edge(i).length(), 1e-9);
            }
            assertEquals(areas[k], s.signedArea(), 1e-3);
            assertTrue(GirihFill.isGirihTile(s));
        }
    }

    @Test
    void decagonHexagonGapIsSplitIntoFourBowties() {
        Map<Integer, Integer> sizes = new TreeMap<>();
        Map<String, Integer> areas = new HashMap<>();
        for (Polygon p : Tilings.decagonHexagon().cellFaces()) {
            sizes.merge(p.size(), 1, Integer::sum);
            areas.merge(String.format("%.3f", p.signedArea()), 1, Integer::sum);
            assertTrue(GirihFill.isGirihTile(p), "kein Girih-Feld: " + p);
        }
        assertEquals(Map.of(10, 1, 6, 6), sizes);
        assertEquals(4, areas.get(String.format("%.3f", GirihFill.bowtie().signedArea())));
    }

    @Test
    void fillReturnsEmptyForImpossibleRegion() {
        Polygon square = Polygon.regular(4, Vec2.ZERO, 1, 0);
        assertTrue(GirihFill.fill(square).isEmpty());
    }

    @Test
    void collinearRaysAtGirihTipsAreJoined() {
        // Bei 54° liegen die Strahlen an den 72°-Spitzen des Sechsecks auf einer Geraden
        Polygon hex = Tilings.girihHexagon(Vec2.ZERO, 0);
        assertEquals(12, HankinAccess.starLines(hex, Math.toRadians(54), 0).size());
        assertEquals(12, HankinAccess.starLines(hex, Math.toRadians(54), -0.2).size());
        assertEquals(12, HankinAccess.starLines(GirihFill.bowtie(), Math.toRadians(54), 0).size());
    }

    @Test
    void negativeOffsetLinesCrossNearTheEdge() {
        Polygon dec = Polygon.regular(10, Vec2.ZERO, 1, 0);
        List<Segment> plain = HankinAccess.starLines(dec, Math.toRadians(54), 0);
        List<Segment> crossed = HankinAccess.starLines(dec, Math.toRadians(54), -0.2);
        assertEquals(plain.size(), crossed.size());
        // Der zur End-Ecke geneigte Strahl startet nun vor der Kantenmitte
        Vec2 m = dec.edge(0).midpoint();
        Vec2 d = dec.edge(0).direction().normalize();
        assertTrue(crossed.stream().anyMatch(s -> s.a().distance(m.sub(d.mul(0.1))) < 1e-9));
    }

    @Test
    void twistRotatesTheStar() {
        Polygon oct = Polygon.regular(8, Vec2.ZERO, 1, 0);
        List<Segment> sym = HankinAccess.starLines(oct, Math.toRadians(67.5), Math.toRadians(67.5), 0);
        List<Segment> tw = HankinAccess.starLines(oct, Math.toRadians(77.5), Math.toRadians(57.5), 0);
        assertEquals(sym.size(), tw.size());
        // gedreht: die Spitzen liegen nicht mehr auf den Winkelhalbierenden der Ecken
        Vec2 tipSym = sym.get(0).b(), tipTw = tw.get(0).b();
        assertNotEquals(Math.atan2(tipSym.y(), tipSym.x()), Math.atan2(tipTw.y(), tipTw.x()), 1e-3);
    }

    @Test
    void rosetteHasPetalsAndInnerStar() {
        for (int n : new int[]{8, 10, 12, 16}) {
            Polygon p = Polygon.regular(n, Vec2.ZERO, 1, 0);
            List<Segment> lines = HankinAccess.rosetteLines(p, Math.toRadians(50), 1);
            assertNotNull(lines, "n=" + n);
            assertEquals(5 * n, lines.size());
            for (Segment s : lines) {
                assertTrue(p.contains(s.a(), 1e-9) && p.contains(s.b(), 1e-9));
                assertTrue(s.length() > 1e-6);
            }
        }
        // zu großer Winkel: die Strahlen benachbarter Kanten treffen sich nicht, keine Rosette
        assertNull(HankinAccess.rosetteLines(Polygon.regular(10, Vec2.ZERO, 1, 0), Math.toRadians(75), 1));
    }

    @Test
    void rosetteVariantFallsBackToStarWhenAngleTooLarge() {
        Variant v = new Variant();
        v.generator = "hankin";
        v.tiling = "achteck";
        v.contactAngle = 80;
        v.rosette = 1;
        long n = v.motif().steps().get(3).primitives().size();
        v.rosette = 0;
        assertEquals(v.motif().steps().get(3).primitives().size(), n);
    }

    @Test
    void newPalettesHaveSixFields() {
        for (String name : List.of("sandstein", "timuriden", "iznik", "gitter", "blau-weiss", "marmor", "gold-lapis")) {
            var p = Palettes.presets().stream().filter(x -> x.name().equals(name)).findFirst().orElseThrow();
            assertEquals(6, p.fields().size());
            assertEquals(6, p.zone().size());
        }
    }

    @Test
    void everyStylePresetBuildsAndSurvivesJson() {
        assertEquals(17, StylePresets.all().size());
        for (StylePresets.Preset p : StylePresets.all()) {
            Variant v = p.load();
            Tiling t = Tilings.byId(v.tiling);
            assertTrue(v.contactAngle >= t.minAngle() && v.contactAngle <= t.maxAngle(), p.id());
            long patternLines = v.scene().primitives().stream()
                    .filter(x -> x instanceof Primitive.Line l && l.role() == LineRole.PATTERN).count();
            assertTrue(patternLines > 50, p.id());
            Variant back = VariantIO.fromJson(VariantIO.toJson(v));
            assertEquals(v.twist, back.twist);
            assertEquals(v.rosette, back.rosette);
            assertEquals(v.contactOffset, back.contactOffset);
        }
    }

    @Test
    void twentyFourTilingsHaveExpectedFaces() {
        Map<Integer, Integer> a = new TreeMap<>();
        Tilings.twentyFour().cellFaces().forEach(p -> a.merge(p.size(), 1, Integer::sum));
        assertEquals(Map.of(24, 1, 9, 2), a);
        Map<Integer, Integer> b = new TreeMap<>();
        Tilings.twentyFourTwelve().cellFaces().forEach(p -> b.merge(p.size(), 1, Integer::sum));
        assertEquals(Map.of(24, 1, 12, 1, 14, 2), b);
        List<Segment> rosette = HankinAccess.rosetteLines(Polygon.regular(24, Vec2.ZERO, 1, 0), Math.toRadians(60), 1);
        assertNotNull(rosette);
        assertEquals(5 * 24, rosette.size());
    }

    @Test
    void oldVariantFilesGetNeutralTwistAndRosette() {
        Variant v = VariantIO.fromJson("{\"generator\":\"hankin\",\"tiling\":\"girih\",\"contactAngle\":72}");
        assertEquals(0, v.twist);
        assertEquals(0, v.rosette);
    }
}
