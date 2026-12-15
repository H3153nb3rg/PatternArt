package patternart.desktop;

import org.w3c.dom.Node;
import patternart.core.io.Variant;
import patternart.core.io.VariantIO;
import patternart.core.model.Scene;
import patternart.core.render.SceneRenderer;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.plugins.tiff.BaselineTIFFTagSet;
import javax.imageio.plugins.tiff.TIFFDirectory;
import javax.imageio.plugins.tiff.TIFFField;
import javax.imageio.plugins.tiff.TIFFTag;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Rendert eine Variante in Druckauflösung und schreibt PNG und TIFF mit dpi-Angabe. */
public final class RasterExporter {

    public enum Format { PNG, TIFF }

    private RasterExporter() {
    }

    public static int pixels(double mm, int dpi) {
        return (int) Math.round(mm / 25.4 * dpi);
    }

    /** Rendert die Szene neu in Zielauflösung; die Bildschirmvorschau wird nie hochskaliert. */
    public static BufferedImage render(Variant v) {
        Scene scene = v.scene();
        return renderScene(scene, v.appearance(), pixels(scene.widthMm(), v.dpi), 0);
    }

    /** Rendert eine Szene in der Breite {@code widthPx}; die Höhe folgt aus dem Seitenverhältnis. */
    public static BufferedImage renderScene(Scene scene, patternart.core.render.Appearance look, int widthPx, double minStrokePx) {
        int w = widthPx;
        int h = (int) Math.round(widthPx * scene.heightMm() / scene.widthMm());
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        try {
            double pxPerMm = w / scene.widthMm();
            SceneRenderer.render(scene, look, new Java2DCanvas(g, new Rectangle2D.Double(0, 0, w, h)), pxPerMm, 0, 0, minStrokePx);
        } finally {
            g.dispose();
        }
        return img;
    }

    /**
     * Rendert und schreibt die gewünschten Formate sowie die Varianten-JSON in {@code outDir}.
     *
     * @return geschriebene Dateien
     */
    public static List<Path> export(Variant v, Path outDir, Format... formats) throws IOException {
        Files.createDirectories(outDir);
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        String base = sanitize(v.name) + "-" + stamp;
        BufferedImage img = render(v);
        List<Path> written = new ArrayList<>();
        for (Format f : formats) {
            Path file = outDir.resolve(base + (f == Format.PNG ? ".png" : ".tif"));
            if (f == Format.PNG) {
                writePng(img, v.dpi, file);
            } else {
                writeTiff(img, v.dpi, file);
            }
            written.add(file);
        }
        Path json = outDir.resolve(base + ".json");
        VariantIO.save(v, json);
        written.add(json);
        return written;
    }

    public static void writePng(BufferedImage img, int dpi, Path file) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("png").next();
        ImageWriteParam param = writer.getDefaultWriteParam();
        IIOMetadata meta = writer.getDefaultImageMetadata(ImageTypeSpecifier.createFromRenderedImage(img), param);
        String fmt = "javax_imageio_png_1.0";
        IIOMetadataNode root = new IIOMetadataNode(fmt);
        IIOMetadataNode phys = new IIOMetadataNode("pHYs");
        String ppm = Long.toString(Math.round(dpi / 0.0254));
        phys.setAttribute("pixelsPerUnitXAxis", ppm);
        phys.setAttribute("pixelsPerUnitYAxis", ppm);
        phys.setAttribute("unitSpecifier", "meter");
        root.appendChild(phys);
        meta.mergeTree(fmt, root);
        write(writer, param, img, meta, file);
    }

    public static void writeTiff(BufferedImage img, int dpi, Path file) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("tiff").next();
        ImageWriteParam param = writer.getDefaultWriteParam();
        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionType("LZW");
        IIOMetadata meta = writer.getDefaultImageMetadata(ImageTypeSpecifier.createFromRenderedImage(img), param);
        TIFFDirectory dir = TIFFDirectory.createFromMetadata(meta);
        BaselineTIFFTagSet base = BaselineTIFFTagSet.getInstance();
        long[][] res = {{dpi, 1}};
        dir.addTIFFField(new TIFFField(base.getTag(BaselineTIFFTagSet.TAG_X_RESOLUTION), TIFFTag.TIFF_RATIONAL, 1, res));
        dir.addTIFFField(new TIFFField(base.getTag(BaselineTIFFTagSet.TAG_Y_RESOLUTION), TIFFTag.TIFF_RATIONAL, 1, res));
        dir.addTIFFField(new TIFFField(base.getTag(BaselineTIFFTagSet.TAG_RESOLUTION_UNIT), TIFFTag.TIFF_SHORT, 1,
                new char[]{(char) BaselineTIFFTagSet.RESOLUTION_UNIT_INCH}));
        write(writer, param, img, dir.getAsMetadata(), file);
    }

    private static void write(ImageWriter writer, ImageWriteParam param, BufferedImage img, IIOMetadata meta, Path file)
            throws IOException {
        Files.deleteIfExists(file);
        try (ImageOutputStream out = ImageIO.createImageOutputStream(file.toFile())) {
            writer.setOutput(out);
            writer.write(null, new IIOImage(img, null, meta), param);
        } finally {
            writer.dispose();
        }
    }

    private static String sanitize(String name) {
        String s = name == null ? "muster" : name.replaceAll("[^A-Za-z0-9äöüÄÖÜß_-]+", "-");
        return s.isBlank() ? "muster" : s;
    }

    /** Für Tests: dpi aus einem PNG-Metadatenbaum lesen. */
    static long pngPixelsPerMeter(Node root) {
        for (Node n = root.getFirstChild(); n != null; n = n.getNextSibling()) {
            if ("pHYs".equals(n.getNodeName())) {
                return Long.parseLong(n.getAttributes().getNamedItem("pixelsPerUnitXAxis").getNodeValue());
            }
        }
        return -1;
    }
}
