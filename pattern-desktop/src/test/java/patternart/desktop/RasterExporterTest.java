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
}
