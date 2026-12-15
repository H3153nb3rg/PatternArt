package patternart.core;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import patternart.core.fill.RenderMode;
import patternart.core.geom.Polylines.Polyline;
import patternart.core.geom.Segment;
import patternart.core.geom.Vec2;
import patternart.core.io.StylePresets;
import patternart.core.io.Variant;
import patternart.core.plot.BandOutline;
import patternart.core.plot.PlotPaths;
import patternart.core.plot.SvgPlot;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SvgPlotTest {

    private static final Polyline HORIZONTAL = new Polyline(List.of(new Vec2(0, 50), new Vec2(100, 50)), false);
    private static final Polyline VERTICAL = new Polyline(List.of(new Vec2(50, 0), new Vec2(50, 100)), false);

    /** Gibt es ein Umrissstück auf der Geraden, das die Stelle überdeckt? */
    private static boolean covers(List<Segment> segs, boolean horizontalEdge, double line, double at) {
        for (Segment s : segs) {
            double a = horizontalEdge ? s.a().y() : s.a().x(), b = horizontalEdge ? s.b().y() : s.b().x();
            double u0 = horizontalEdge ? s.a().x() : s.a().y(), u1 = horizontalEdge ? s.b().x() : s.b().y();
            if (Math.abs(a - line) < 1e-6 && Math.abs(b - line) < 1e-6
                    && Math.min(u0, u1) <= at + 1e-6 && Math.max(u0, u1) >= at - 1e-6) {
                return true;
            }
        }
        return false;
    }

    @Test
    void interlacedCrossingKeepsOnlyTheUpperBandsEdges() {
        List<Segment> out = BandOutline.outline(List.of(HORIZONTAL, VERTICAL), 4, true);
        boolean horizontalOver = covers(out, true, 48, 50) && covers(out, true, 52, 50);
        boolean verticalOver = covers(out, false, 48, 50) && covers(out, false, 52, 50);
        assertTrue(horizontalOver ^ verticalOver, "genau ein Band läuft durch die Kreuzung");
        // die Ränder des unteren Bandes enden am oberen Band
        if (horizontalOver) {
            assertFalse(covers(out, false, 48, 50));
            assertTrue(covers(out, false, 48, 47.9));
        } else {
            assertFalse(covers(out, true, 48, 50));
            assertTrue(covers(out, true, 48, 47.9));
        }
    }

    @Test
    void flatBandsMergeAtCrossings() {
        List<Segment> out = BandOutline.outline(List.of(HORIZONTAL, VERTICAL), 4, false);
        assertFalse(covers(out, true, 48, 50));
        assertFalse(covers(out, false, 48, 50));
        // vier Ecken mit je zwei Randstücken plus vier Abschlüsse
        assertEquals(12, out.size());
    }

    @Test
    void duplicateAndOverlappingLinesArePlottedOnce() {
        List<Segment> segs = List.of(
                new Segment(new Vec2(10, 10), new Vec2(30, 10)),
                new Segment(new Vec2(30, 10), new Vec2(10, 10)),
                new Segment(new Vec2(20, 10), new Vec2(40, 10)),
                new Segment(new Vec2(10, 20), new Vec2(20, 30)));
        List<Polyline> paths = PlotPaths.prepare(segs, 100, 100);
        assertEquals(2, paths.size());
        assertEquals(30 + Math.sqrt(200), PlotPaths.drawLength(paths), 1e-6);
    }

    @Test
    void linesAreClippedToThePage() {
        List<Polyline> paths = PlotPaths.prepare(List.of(new Segment(new Vec2(-10, 5), new Vec2(50, 5))), 20, 20);
        assertEquals(1, paths.size());
        assertEquals(20, PlotPaths.drawLength(paths), 1e-9);
    }

    @Test
    void orderingReducesPenTravel() {
        List<Polyline> paths = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            double x = (i * 37 % 40) * 5;
            paths.add(new Polyline(List.of(new Vec2(x, 0), new Vec2(x, 10)), false));
        }
        double before = PlotPaths.travelLength(paths, Vec2.ZERO);
        List<Polyline> ordered = PlotPaths.order(paths, Vec2.ZERO);
        assertEquals(paths.size(), ordered.size());
        assertTrue(PlotPaths.travelLength(ordered, Vec2.ZERO) < before / 5);
        assertEquals(PlotPaths.drawLength(paths), PlotPaths.drawLength(ordered), 1e-9);
    }

    @Test
    void everyStyleGivesAValidPlotterSvgOnThePage() throws Exception {
        for (StylePresets.Preset p : StylePresets.all()) {
            Variant v = p.load();
            v.columns = Math.min(v.columns, 3);
            var scene = v.scene();
            SvgPlot.Plot plot = SvgPlot.build(scene, v.appearance());
            assertFalse(plot.layers().isEmpty(), p.id());
            boolean bands = v.mode == RenderMode.MISCHUNG && !v.brick.is("bannai");
            assertEquals(bands, plot.layers().stream().anyMatch(l -> l.name().endsWith("Bänder")), p.id());
            for (SvgPlot.Layer l : plot.layers()) {
                for (Polyline pl : l.paths()) {
                    for (Vec2 q : pl.points()) {
                        assertTrue(q.x() >= -1e-6 && q.x() <= scene.widthMm() + 1e-6
                                && q.y() >= -1e-6 && q.y() <= scene.heightMm() + 1e-6, p.id());
                    }
                }
            }
            StringWriter w = new StringWriter();
            SvgPlot.write(plot, p.id(), 0.3, w);
            Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                    .parse(new ByteArrayInputStream(w.toString().getBytes(StandardCharsets.UTF_8)));
            Element svg = doc.getDocumentElement();
            assertEquals(String.valueOf((int) Math.round(scene.widthMm())), svg.getAttribute("width").replace("mm", "").replaceAll("\\..*", ""));
            NodeList paths = doc.getElementsByTagName("path");
            assertEquals(plot.pathCount(), paths.getLength(), p.id());
        }
    }
}
