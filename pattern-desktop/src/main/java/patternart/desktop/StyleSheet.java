package patternart.desktop;

import patternart.core.fill.FaceFinder;
import patternart.core.fill.RenderMode;
import patternart.core.io.StylePresets;
import patternart.core.io.Variant;
import patternart.core.io.VariantIO;
import patternart.core.layout.PageLayout;
import patternart.core.model.Motif;
import patternart.core.model.Scene;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Stilblatt: alle Stilvorlagen nebeneinander, dazu je Vorlage eine JSON-Datei. */
public final class StyleSheet {

    private static final int COLS = 4;
    private static final int THUMB = 560;
    private static final double THUMB_MM = 140;
    private static final int GAP = 30;
    private static final int LABEL = 70;

    private StyleSheet() {
    }

    public static BufferedImage render(List<StylePresets.Preset> presets) {
        int rows = (presets.size() + COLS - 1) / COLS;
        int w = GAP + COLS * (THUMB + GAP);
        int h = GAP + 40 + rows * (THUMB + LABEL + GAP);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w, h);
        g.setColor(new Color(0x222222));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26));
        g.drawString("Stilvorlagen", GAP, GAP + 26);
        for (int i = 0; i < presets.size(); i++) {
            StylePresets.Preset p = presets.get(i);
            Variant v = p.load();
            Motif motif = v.motif();
            PageLayout layout = new PageLayout(THUMB_MM, THUMB_MM, 0, Math.max(1, v.columns * 0.6));
            Scene scene = v.mode == RenderMode.LINIEN ? layout.arrange(motif)
                    : layout.arrange(motif, FaceFinder.find(motif), v.zone);
            BufferedImage thumb = RasterExporter.renderScene(scene, v.appearance(), THUMB, 1.0);
            int x = GAP + (i % COLS) * (THUMB + GAP);
            int y = GAP + 40 + (i / COLS) * (THUMB + LABEL + GAP);
            g.drawImage(thumb, x, y, null);
            g.setColor(new Color(0xCCCCCC));
            g.drawRect(x, y, THUMB - 1, THUMB - 1);
            g.setColor(new Color(0x222222));
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
            g.drawString(p.label(), x, y + THUMB + 26);
            g.setColor(new Color(0x555555));
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
            g.drawString(shorten(p.note(), 68), x, y + THUMB + 50);
        }
        g.dispose();
        return img;
    }

    private static String shorten(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    /** Schreibt alle Vorlagen als JSON nach {@code jsonDir}. */
    public static void writeJson(Path jsonDir) throws IOException {
        Files.createDirectories(jsonDir);
        for (StylePresets.Preset p : StylePresets.all()) {
            VariantIO.save(p.load(), jsonDir.resolve(p.id() + ".json"));
        }
    }

    /** {@code gradlew stilblatt}: schreibt output/stilblatt.png und variants/stile/*.json. */
    public static void main(String[] args) throws Exception {
        Path out = Path.of(args.length > 0 ? args[0] : "output");
        Files.createDirectories(out);
        Path file = out.resolve("stilblatt.png");
        RasterExporter.writePng(render(StylePresets.all()), 150, file);
        writeJson(Path.of("variants", "stile"));
        System.out.println("Geschrieben: " + file + " und variants/stile/*.json");
    }
}
