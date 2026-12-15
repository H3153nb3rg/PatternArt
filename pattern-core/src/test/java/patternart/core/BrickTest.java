package patternart.core;

import org.junit.jupiter.api.Test;
import patternart.core.fill.BrickSettings;
import patternart.core.fill.RenderMode;
import patternart.core.geom.Segment;
import patternart.core.geom.Vec2;
import patternart.core.io.StylePresets;
import patternart.core.io.Variant;
import patternart.core.io.VariantIO;
import patternart.core.model.LineRole;
import patternart.core.model.Primitive;
import patternart.core.model.Scene;
import patternart.core.plot.SvgPlot;
import patternart.core.render.Appearance;
import patternart.core.render.Bricks;
import patternart.core.render.Colors;
import patternart.core.render.Style;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class BrickTest {

    private static BrickSettings bricks(String kind, String bond) {
        BrickSettings bs = new BrickSettings();
        bs.kind = kind;
        bs.bond = bond;
        bs.lengthMm = 20;
        bs.heightMm = 5;
        bs.jointMm = 1;
        bs.variation = 0;
        return bs;
    }

    @Test
    void runningBondOffsetsEveryOtherCourseByHalfABrick() {
        List<Bricks.Brick> all = Bricks.layout(100, 50, bricks("ziegel", "laeufer"));
        assertEquals(10, all.stream().mapToInt(Bricks.Brick::row).distinct().count());
        for (Bricks.Brick b : all) {
            assertTrue(b.x0() >= 0 && b.x1() <= 100 && b.y0() >= 0 && b.y1() <= 50);
            assertEquals(5 * b.row() + 0.5, b.y0(), 1e-9);
        }
        // erste ganze Fuge: Lage 0 bei 20 mm, Lage 1 bei 10 mm
        assertTrue(all.stream().anyMatch(b -> b.row() == 0 && Math.abs(b.x1() - 19.5) < 1e-9));
        assertTrue(all.stream().anyMatch(b -> b.row() == 1 && Math.abs(b.x1() - 9.5) < 1e-9));
        // Fläche: Ziegel ohne Fugen decken den Großteil der Seite
        double area = all.stream().mapToDouble(b -> (b.x1() - b.x0()) * (b.y1() - b.y0())).sum();
        assertTrue(area > 0.7 * 100 * 50 && area < 100 * 50);
    }

    @Test
    void stackBondKeepsHeadJointsAligned() {
        var ends = Bricks.layout(60, 20, bricks("ziegel", "stapel")).stream()
                .collect(Collectors.groupingBy(Bricks.Brick::row, Collectors.mapping(Bricks.Brick::x1, Collectors.toSet())));
        assertEquals(1, ends.values().stream().distinct().count());
    }

    @Test
    void bannaiColoursBricksOnThePatternWithTheBandColour() {
        Scene scene = new Scene(List.of(new Primitive.Line(new Segment(new Vec2(0, 25), new Vec2(100, 25)), LineRole.PATTERN)),
                100, 50);
        var band = new patternart.core.fill.BandSettings();
        band.widthMm = 6;
        Style style = Style.pattern();
        Appearance look = new Appearance(style, RenderMode.LINIEN, null, band, null, bricks("bannai", "stapel"));
        Bricks.Colorer c = new Bricks.Colorer(scene, look);
        int lineColor = Colors.parse(style.role(LineRole.PATTERN).color());
        int brick = Colors.parse(look.brick().brickColor);
        for (Bricks.Brick b : Bricks.layout(100, 50, look.brick())) {
            boolean on = Math.abs(b.center().y() - 25) <= 3;
            assertEquals(on ? lineColor : brick, c.color(b));
            assertEquals(on, c.glazed(b));
        }
    }

    @Test
    void ablaqAlternatesCourses() {
        Scene scene = new Scene(List.of(), 50, 40);
        BrickSettings bs = bricks("ablaq", "laeufer");
        bs.ablaqCourses = 2;
        Bricks.Colorer c = new Bricks.Colorer(scene, new Appearance(Style.pattern(), RenderMode.LINIEN, null, null, null, bs));
        for (Bricks.Brick b : Bricks.layout(50, 40, bs)) {
            String expect = (b.row() / 2) % 2 == 0 ? bs.stoneLight : bs.stoneDark;
            assertEquals(Colors.parse(expect), c.color(b));
        }
    }

    @Test
    void brickPresetsSurviveJsonAndPlot() {
        for (String id : List.of("kharraqan", "mustansiriya", "herat-bannai", "bibi-jawindi", "darwish-ablaq")) {
            Variant v = StylePresets.byId(id).load();
            assertTrue(v.brick.active(), id);
            Variant back = VariantIO.fromJson(VariantIO.toJson(v));
            assertEquals(v.brick.kind, back.brick.kind);
            assertEquals(v.brick.lengthMm, back.brick.lengthMm);
            v.columns = 2;
            SvgPlot.Plot plot = SvgPlot.build(v.scene(), v.appearance());
            String first = plot.layers().get(0).name();
            assertEquals(v.brick.is("bannai") ? "1 Glasierte Ziegel" : "1 Mauerwerk", first, id);
            if (v.brick.is("bannai")) {
                assertTrue(plot.layers().stream().noneMatch(l -> l.name().endsWith("Bänder")), id);
            }
        }
    }

    @Test
    void oldJsonWithoutBricksLoadsWithBricksOff() {
        Variant v = VariantIO.fromJson("{\"name\":\"alt\"}");
        assertNotNull(v.brick);
        assertFalse(v.brick.active());
        assertFalse(v.appearance().bricks());
    }
}
