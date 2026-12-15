package patternart.desktop;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Node;
import patternart.core.io.Variant;
import patternart.core.io.VariantIO;
import patternart.core.layout.PageFormat;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.plugins.tiff.BaselineTIFFTagSet;
import javax.imageio.plugins.tiff.TIFFDirectory;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RasterExporterTest {

    @Test
    void a2At360DpiHasExpectedPixelSize() {
        assertEquals(5953, RasterExporter.pixels(420, 360));
        assertEquals(8419, RasterExporter.pixels(594, 360));
    }

    @Test
    void writesPngAndTiffWithResolution(@TempDir Path dir) throws Exception {
        Variant v = new Variant();
        v.format = PageFormat.A4;
        v.dpi = 72;
        v.name = "test";
        List<Path> files = RasterExporter.export(v, dir, RasterExporter.Format.PNG, RasterExporter.Format.TIFF);
        assertEquals(3, files.size());

        BufferedImage png = ImageIO.read(files.get(0).toFile());
        assertEquals(RasterExporter.pixels(210, 72), png.getWidth());
        assertEquals(RasterExporter.pixels(297, 72), png.getHeight());
        IIOMetadata pngMeta = metadata(files.get(0));
        Node root = pngMeta.getAsTree("javax_imageio_png_1.0");
        assertEquals(Math.round(72 / 0.0254), RasterExporter.pngPixelsPerMeter(root));

        IIOMetadata tifMeta = metadata(files.get(1));
        TIFFDirectory tif = TIFFDirectory.createFromMetadata(tifMeta);
        long[] xres = tif.getTIFFField(BaselineTIFFTagSet.TAG_X_RESOLUTION).getAsRational(0);
        assertEquals(72, xres[0] / xres[1]);
        assertEquals(BaselineTIFFTagSet.RESOLUTION_UNIT_INCH,
                tif.getTIFFField(BaselineTIFFTagSet.TAG_RESOLUTION_UNIT).getAsInt(0));

        Variant back = VariantIO.load(files.get(2));
        assertEquals(VariantIO.toJson(v), VariantIO.toJson(back));
    }

    @Test
    void patternLinesAreDrawn() {
        Variant v = new Variant();
        v.format = PageFormat.A4;
        v.dpi = 50;
        BufferedImage img = RasterExporter.render(v);
        int background = img.getRGB(1, 1);
        long differing = 0;
        for (int y = 0; y < img.getHeight(); y += 2) {
            for (int x = 0; x < img.getWidth(); x += 2) {
                if (img.getRGB(x, y) != background) {
                    differing++;
                }
            }
        }
        assertTrue(differing > 500, "Es sollten Linien gezeichnet sein, gefunden: " + differing);
    }

    private static IIOMetadata metadata(Path file) throws Exception {
        try (ImageInputStream in = ImageIO.createImageInputStream(file.toFile())) {
            ImageReader r = ImageIO.getImageReaders(in).next();
            r.setInput(in);
            return r.getImageMetadata(0);
        }
    }

    @Test
    void bandModeDrawsBandAndFieldColors() {
        Variant v = new Variant();
        v.format = PageFormat.A4;
        v.dpi = 60;
        v.mode = patternart.core.fill.RenderMode.MISCHUNG;
        v.band.widthMm = 4;
        BufferedImage img = RasterExporter.render(v);
        java.util.Set<Integer> colors = new java.util.HashSet<>();
        for (int y = 0; y < img.getHeight(); y += 3) {
            for (int x = 0; x < img.getWidth(); x += 3) {
                colors.add(img.getRGB(x, y) & 0xFFFFFF);
            }
        }
        int band = Integer.parseInt(v.fill.palette.band().substring(1), 16);
        assertTrue(colors.contains(band), "Bandfarbe fehlt");
        long fieldColors = v.fill.palette.fields().stream()
                .filter(c -> colors.contains(Integer.parseInt(c.substring(1), 16))).count();
        assertTrue(fieldColors >= 2, "mindestens zwei Feldfarben erwartet, gefunden " + fieldColors);
    }

    @Test
    void interlaceAddsShadowAndCrossings() {
        Variant v = patternart.core.io.StylePresets.byId("sikandra").load();
        v.format = PageFormat.A4;
        v.dpi = 60;
        BufferedImage flat = RasterExporter.render(v);
        v.band.interlace = true;
        v.band.shadow = false;
        BufferedImage woven = RasterExporter.render(v);
        v.band.shadow = true;
        v.band.shadowOpacity = 0.5;
        BufferedImage shaded = RasterExporter.render(v);
        long wovenDiff = diff(flat, woven), shadowDiff = diff(woven, shaded);
        assertTrue(wovenDiff > 50, "Kreuzungen sollten anders aussehen: " + wovenDiff);
        assertTrue(shadowDiff > wovenDiff, "Schatten sollte viele Pixel abdunkeln: " + shadowDiff);
        assertTrue(darker(woven, shaded) > 0.95, "Schatten macht nur dunkler");
    }

    @Test
    void boxBlurKeepsSumAndSpreads() {
        byte[] px = new byte[21 * 21];
        px[10 * 21 + 10] = (byte) 255;
        for (int i = 0; i < 9; i++) {
            px[(9 + i / 3) * 21 + 9 + i % 3] = (byte) 255;
        }
        Blur.box(px, 21, 21, 2, 3);
        assertTrue((px[10 * 21 + 10] & 0xFF) < 255, "Mitte wird weicher");
        assertTrue((px[10 * 21 + 15] & 0xFF) > 0, "Rand bekommt etwas ab");
        assertEquals(0, px[0] & 0xFF, "Ecke bleibt leer");
    }

    private static long diff(BufferedImage a, BufferedImage b) {
        long n = 0;
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                if (a.getRGB(x, y) != b.getRGB(x, y)) {
                    n++;
                }
            }
        }
        return n;
    }

    /** Anteil der geänderten Pixel, die dunkler geworden sind. */
    private static double darker(BufferedImage a, BufferedImage b) {
        long changed = 0, dark = 0;
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                int p = a.getRGB(x, y), q = b.getRGB(x, y);
                if (p != q) {
                    changed++;
                    int lp = (p >> 16 & 0xFF) + (p >> 8 & 0xFF) + (p & 0xFF);
                    int lq = (q >> 16 & 0xFF) + (q >> 8 & 0xFF) + (q & 0xFF);
                    if (lq <= lp) {
                        dark++;
                    }
                }
            }
        }
        return changed == 0 ? 0 : (double) dark / changed;
    }
}
