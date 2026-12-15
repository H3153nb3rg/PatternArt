package patternart.core;

import org.junit.jupiter.api.Test;
import patternart.core.io.StylePresets;
import patternart.core.io.Variant;
import patternart.core.io.VariantIO;
import patternart.core.model.LineRole;
import patternart.core.model.Scene;
import patternart.core.render.Canvas;
import patternart.core.video.DrawingTimeline;
import patternart.core.video.VideoSettings;
import patternart.core.video.Viewport;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VideoTimelineTest {

    /** Zählt nur, was gezeichnet wird. */
    private static final class CountingCanvas implements Canvas {
        int lines, circles, polylines;

        public void clear(int argb) { }

        public void stroke(int argb, double widthPx, double[] dashPx, boolean sharp) { }

        public void line(double x1, double y1, double x2, double y2) { lines++; }

        public void circle(double cx, double cy, double r) { circles++; }

        public void polyline(double[] xy, boolean closed) { polylines++; }

        public void fillPolygon(double[] xy, int argb) { }
    }

    private static Variant hankin() {
        Variant v = new Variant();
        v.generator = "hankin";
        v.tiling = "achteck";
        return v;
    }

    @Test
    void viewportIsCentered16By9() {
        Viewport portrait = Viewport.of(420, 594, 1920, 1080, 1);
        assertEquals(420, portrait.widthMm(), 1e-9);
        assertEquals(420 * 9 / 16.0, portrait.heightMm(), 1e-9);
        assertEquals((594 - portrait.heightMm()) / 2, portrait.y(), 1e-9);
        Viewport landscape = Viewport.of(594, 420, 1920, 1080, 2);
        assertEquals(594 / 2.0, landscape.widthMm(), 1e-9);
        assertEquals(1920 / landscape.widthMm(), landscape.pxPerMm(), 1e-9);
        assertEquals(297, landscape.center().x(), 1e-9);
        assertEquals(210, landscape.center().y(), 1e-9);
    }

    @Test
    void rolesAreDrawnInConstructionOrderAndFromTheCenter() {
        Variant v = hankin();
        Scene scene = v.scene();
        Viewport view = Viewport.of(scene.widthMm(), scene.heightMm(), 1920, 1080, 1);
        DrawingTimeline tl = new DrawingTimeline(scene, v.style, view);
        List<DrawingTimeline.Item> items = tl.items();
        assertFalse(items.isEmpty());
        int lastOrdinal = -1;
        double lastStart = -1;
        for (DrawingTimeline.Item it : items) {
            int ord = List.of(LineRole.GRID, LineRole.CONSTRUCTION_CIRCLE, LineRole.AUXILIARY, LineRole.PATTERN)
                    .indexOf(it.primitive().role());
            assertTrue(ord >= lastOrdinal, "Rollenfolge");
            lastOrdinal = ord;
            assertTrue(it.start() >= lastStart - 1e-12, "Startzeiten steigen");
            lastStart = it.start();
            assertTrue(it.start() >= 0 && it.end() <= 1 && it.end() > it.start());
        }
        assertEquals(LineRole.PATTERN, items.get(items.size() - 1).primitive().role());
    }

    @Test
    void drawingGrowsAndFinishesWithCrossfade() {
        Variant v = hankin();
        Scene scene = v.scene();
        DrawingTimeline tl = new DrawingTimeline(scene, v.style,
                Viewport.of(scene.widthMm(), scene.heightMm(), 1920, 1080, 1));
        CountingCanvas c0 = new CountingCanvas(), cMid = new CountingCanvas(), cEnd = new CountingCanvas();
        tl.draw(0, c0);
        tl.draw(0.5, cMid);
        tl.draw(1, cEnd);
        assertEquals(0, c0.lines + c0.circles + c0.polylines);
        assertTrue(cMid.lines + cMid.circles + cMid.polylines > 0);
        assertTrue(cEnd.lines + cEnd.circles >= cMid.lines + cMid.circles);
        assertEquals(tl.items().size(), cEnd.lines + cEnd.circles, "am Ende ist alles vollständig");
        assertEquals(0, tl.finishAlpha(0.5));
        assertEquals(1, tl.finishAlpha(1), 1e-9);
        assertTrue(tl.finishAlpha(0.93) > 0 && tl.finishAlpha(0.93) < 1);
    }

    @Test
    void videoSettingsSurviveJsonAndOldFilesGetDefaults() {
        Variant v = StylePresets.byId("samarkand").load();
        v.video.seconds = 12;
        v.video.zoom = 2.5;
        Variant back = VariantIO.fromJson(VariantIO.toJson(v));
        assertEquals(12, back.video.seconds);
        assertEquals(2.5, back.video.zoom);
        Variant old = VariantIO.fromJson("{\"generator\":\"hankin\",\"tiling\":\"girih\"}");
        assertNotNull(old.video);
        VideoSettings d = new VideoSettings();
        assertEquals(d.totalFrames(), old.video.totalFrames());
        assertEquals(1920, old.video.widthPx);
        assertEquals(690, d.totalFrames());
    }
}
