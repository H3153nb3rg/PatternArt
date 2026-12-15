package patternart.desktop;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import patternart.core.io.StylePresets;
import patternart.core.io.Variant;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class VideoExporterTest {

    private static Variant small() {
        Variant v = StylePresets.byId("sikandra").load();
        v.video.seconds = 1;
        v.video.holdSeconds = 0.5;
        v.video.fps = 10;
        v.video.widthPx = 320;
        v.video.heightPx = 180;
        return v;
    }

    private static int distinctColors(BufferedImage img) {
        java.util.Set<Integer> c = new java.util.HashSet<>();
        for (int y = 0; y < img.getHeight(); y += 4) {
            for (int x = 0; x < img.getWidth(); x += 4) {
                c.add(img.getRGB(x, y));
            }
        }
        return c.size();
    }

    @Test
    void firstFrameIsEmptyPaperLastFrameIsTheFinalGraphic() {
        Variant v = small();
        VideoExporter.FrameRenderer fr = new VideoExporter.FrameRenderer(v);
        assertEquals(15, fr.frameCount());
        BufferedImage first = fr.newImage(), last = fr.newImage(), drawEnd = fr.newImage();
        fr.render(0, first);
        fr.render(fr.frameCount() - 1, last);
        fr.render(v.video.drawFrames() - 1, drawEnd);
        assertEquals(1, distinctColors(first), "leeres Blatt");
        assertTrue(distinctColors(last) > 4, "fertige Grafik in Farbe");
        // Ende der Zeichenzeit = vollständig übergeblendet = Standbild
        for (int y = 0; y < 180; y += 9) {
            for (int x = 0; x < 320; x += 9) {
                assertEquals(last.getRGB(x, y), drawEnd.getRGB(x, y));
            }
        }
    }

    @Test
    void writesFramesWhenAsked(@TempDir Path dir) throws Exception {
        AtomicInteger seen = new AtomicInteger();
        VideoExporter.Result r = VideoExporter.export(small(), dir, true, i -> seen.set(i));
        assertTrue(r.frames());
        assertEquals(15, seen.get());
        try (var s = Files.list(r.output())) {
            assertEquals(15, s.count());
        }
        assertTrue(Files.exists(r.json()));
    }

    @Test
    void writesMp4WhenFfmpegIsAvailable(@TempDir Path dir) throws Exception {
        if (VideoExporter.findFfmpeg() == null) {
            return; // ohne ffmpeg nur der Rückfall auf Einzelbilder, siehe oben
        }
        VideoExporter.Result r = VideoExporter.export(small(), dir, false, null);
        assertFalse(r.frames());
        assertTrue(r.output().toString().endsWith(".mp4"));
        assertTrue(Files.size(r.output()) > 1000);
    }
}
