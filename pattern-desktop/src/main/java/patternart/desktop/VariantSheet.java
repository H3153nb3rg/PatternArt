package patternart.desktop;

import patternart.core.construct.EightFoldStarConstruction;
import patternart.core.io.Variant;
import patternart.core.io.VariantIO;
import patternart.core.layout.PageLayout;
import patternart.core.model.Scene;
import patternart.core.tiling.Tiling;
import patternart.core.tiling.Tilings;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Variantenblatt: ein Raster kleiner Vorschauen, bei denen Parameter schrittweise variieren.
 * Bei der Hankin-Methode laufen die Spalten über den Kontaktwinkel und die Zeilen über den Kontaktabstand.
 * Unter jeder Vorschau stehen die Werte, damit man die Favoriten übernehmen kann.
 */
public final class VariantSheet {

    private static final int THUMB = 560;
    private static final int GAP = 24;
    private static final int LABEL = 44;
    private static final double THUMB_MM = 120;

    private VariantSheet() {
    }

    /** Die Varianten des Blatts, zeilenweise. */
    public static List<List<Variant>> variants(Variant base, int cols, int rows) {
        List<List<Variant>> grid = new ArrayList<>();
        boolean star = EightFoldStarConstruction.ID.equals(base.generator);
        Tiling t = star ? null : Tilings.byId(base.tiling);
        for (int r = 0; r < rows; r++) {
            List<Variant> row = new ArrayList<>();
            for (int c = 0; c < cols; c++) {
                Variant v = base.copy();
                if (star) {
                    v.starStep = 2 + (c % 2);
                    v.columns = 2 + r + (c / 2);
                } else {
                    double f = cols == 1 ? 0.5 : c / (double) (cols - 1);
                    v.contactAngle = Math.round((t.minAngle() + f * (t.maxAngle() - t.minAngle())) * 2) / 2.0;
                    v.contactOffset = Math.round(r * 0.1 * 100) / 100.0;
                }
                row.add(v);
            }
            grid.add(row);
        }
        return grid;
    }

    public static BufferedImage render(Variant base, int cols, int rows) {
        List<List<Variant>> grid = variants(base, cols, rows);
        int w = GAP + cols * (THUMB + GAP);
        int h = GAP + 40 + rows * (THUMB + LABEL + GAP);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w, h);
        g.setColor(new Color(0x222222));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26));
        String title = EightFoldStarConstruction.ID.equals(base.generator)
                ? "Achter-Stern: Sternform und Rapporte"
                : Tilings.byId(base.tiling).label() + ": Kontaktwinkel (Spalten) und Kontaktabstand (Zeilen)";
        g.drawString(title, GAP, GAP + 26);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 20));
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                Variant v = grid.get(r).get(c);
                double cols0 = Math.max(1, v.columns / 2);
                patternart.core.model.Motif motif = v.motif();
                PageLayout layout = new PageLayout(THUMB_MM, THUMB_MM, 0, cols0);
                Scene scene = v.mode == patternart.core.fill.RenderMode.LINIEN ? layout.arrange(motif)
                        : layout.arrange(motif, patternart.core.fill.FaceFinder.find(motif), v.zone);
                BufferedImage thumb = RasterExporter.renderScene(scene, v.appearance(), THUMB, 1.0);
                int x = GAP + c * (THUMB + GAP);
                int y = GAP + 40 + r * (THUMB + LABEL + GAP);
                g.drawImage(thumb, x, y, null);
                g.setColor(new Color(0xCCCCCC));
                g.drawRect(x, y, THUMB - 1, THUMB - 1);
                g.setColor(new Color(0x333333));
                g.drawString(label(v), x, y + THUMB + 28);
            }
        }
        g.dispose();
        return img;
    }

    static String label(Variant v) {
        if (EightFoldStarConstruction.ID.equals(v.generator)) {
            return String.format(Locale.GERMAN, "{8/%d}, %.0f Rapporte", v.starStep, v.columns);
        }
        return String.format(Locale.GERMAN, "Winkel %.1f°, Abstand %.2f", v.contactAngle, v.contactOffset);
    }

    /** Schreibt das Blatt als PNG und die Basisvariante als JSON. */
    public static Path write(Variant base, Path outDir, int cols, int rows) throws IOException {
        Files.createDirectories(outDir);
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Path file = outDir.resolve("variantenblatt-" + base.name + "-" + stamp + ".png");
        RasterExporter.writePng(render(base, cols, rows), 150, file);
        VariantIO.save(base, outDir.resolve("variantenblatt-" + base.name + "-" + stamp + ".json"));
        return file;
    }

    /** {@code gradlew sheet --args="variants/girih.json [spalten] [zeilen]"} */
    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.err.println("Aufruf: VariantSheet <variante.json> [spalten] [zeilen]");
            System.exit(2);
        }
        Variant v = VariantIO.load(Path.of(args[0]));
        int cols = args.length > 1 ? Integer.parseInt(args[1]) : 4;
        int rows = args.length > 2 ? Integer.parseInt(args[2]) : 4;
        System.out.println("Geschrieben: " + write(v, Path.of("output"), cols, rows));
    }
}
