package patternart.desktop;

import patternart.core.io.Variant;
import patternart.core.io.VariantIO;
import patternart.core.model.LineRole;
import patternart.core.model.Scene;
import patternart.core.render.RoleStyle;
import patternart.core.render.SceneRenderer;
import patternart.core.render.Style;
import processing.awt.PGraphicsJava2D;
import processing.core.PApplet;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Rectangle2D;
import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * Bildschirmvorschau mit Tastatursteuerung. Zeichnet mit demselben Renderer wie der Druckexport,
 * daher sieht der Druck genauso aus wie die Vorschau, nur feiner.
 *
 * <p>Start: {@code gradlew run} oder {@code gradlew run --args="variants/achter-stern.json"}</p>
 */
public class PreviewApp extends PApplet {

    private static final float SIDEBAR = 380;
    private static final float MARGIN = 24;
    private static final Path OUTPUT = Path.of("output");

    private static String startFile;

    private Variant variant = new Variant();
    private Scene scene;
    private volatile String status = "Bereit";
    private volatile boolean exporting;

    public static void main(String[] args) {
        if (args.length > 0) {
            startFile = args[0];
        }
        PApplet.main(PreviewApp.class);
    }

    @Override
    public void settings() {
        size(1280, 960);
        smooth(8);
    }

    @Override
    public void setup() {
        surface.setTitle("PatternArt");
        surface.setResizable(true);
        textFont(createFont("SansSerif", 13));
        if (startFile != null) {
            load(new File(startFile));
        }
        noLoop();
    }

    @Override
    public void draw() {
        if (scene == null) {
            try {
                scene = variant.scene();
            } catch (RuntimeException e) {
                status = "Fehler: " + e.getMessage();
                scene = new Variant().scene();
            }
        }
        background(0x33);

        double availW = width - SIDEBAR - 2 * MARGIN;
        double availH = height - 2 * MARGIN;
        double pxPerMm = Math.min(availW / scene.widthMm(), availH / scene.heightMm());
        double pageW = scene.widthMm() * pxPerMm;
        double pageH = scene.heightMm() * pxPerMm;
        double ox = MARGIN + (availW - pageW) / 2;
        double oy = MARGIN + (availH - pageH) / 2;

        Graphics2D g2 = ((PGraphicsJava2D) g).g2;
        Shape oldClip = g2.getClip();
        Rectangle2D page = new Rectangle2D.Double(ox, oy, pageW, pageH);
        g2.clip(page);
        SceneRenderer.render(scene, variant.style, new Java2DCanvas(g2, page), pxPerMm, ox, oy, 0.6);
        g2.setClip(oldClip);

        drawSidebar();
    }

    private void drawSidebar() {
        float x = width - SIDEBAR + 16;
        float y = 32;
        fill(0x22);
        noStroke();
        rect(width - SIDEBAR, 0, SIDEBAR, height);
        fill(0xEE);
        textSize(16);
        text("PatternArt", x, y);
        textSize(13);
        y += 28;
        for (String line : info()) {
            text(line, x, y);
            y += 19;
        }
        y += 12;
        fill(0xAA);
        for (String line : HELP) {
            text(line, x, y);
            y += 19;
        }
        fill(exporting ? color(240, 190, 80) : color(150, 210, 150));
        text(status, x, height - 24);
    }

    private List<String> info() {
        Style s = variant.style;
        return List.of(
                "Muster: " + variant.generator + "  {8/" + variant.starStep + "}",
                String.format(Locale.GERMAN, "Rapporte: %.0f   Format: %s %s", variant.columns, variant.format,
                        variant.landscape ? "quer" : "hoch"),
                "Stil: " + s.name(),
                String.format(Locale.GERMAN, "Musterlinie: %.1f mm", s.role(LineRole.PATTERN).widthMm()),
                "Sichtbar: " + visible(LineRole.GRID, "G") + visible(LineRole.CONSTRUCTION_CIRCLE, "C")
                        + visible(LineRole.AUXILIARY, "H") + visible(LineRole.PATTERN, "M"),
                "Export: " + RasterExporter.pixels(variant.layout().totalWidthMm(), variant.dpi) + " × "
                        + RasterExporter.pixels(variant.layout().totalHeightMm(), variant.dpi) + " px bei " + variant.dpi + " dpi");
    }

    private String visible(LineRole r, String label) {
        return variant.style.role(r).visible() ? label + " " : "- ";
    }

    private static final List<String> HELP = List.of(
            "Tasten",
            "k        Stern {8/2} oder {8/3}",
            "+ / -    Rapporte mehr / weniger",
            "1 - 4    Stil: Konstruktion, Muster, Gold, Türkis",
            "g c h m  Ebenen: Gitter, Kreise, Hilfs-, Musterlinien",
            "[ / ]    Musterlinie dünner / dicker",
            "q        Hoch- oder Querformat",
            "s        Variante als JSON speichern",
            "o        Variante öffnen",
            "p / t    Export PNG / TIFF",
            "e        Export PNG und TIFF");

    @Override
    public void keyPressed() {
        if (exporting) {
            return;
        }
        switch (key) {
            case 'k' -> variant.starStep = variant.starStep == 2 ? 3 : 2;
            case '+', '=' -> variant.columns = Math.min(24, variant.columns + 1);
            case '-' -> variant.columns = Math.max(1, variant.columns - 1);
            case '1' -> setStyle(Style.construction());
            case '2' -> setStyle(Style.pattern());
            case '3' -> setStyle(Style.gold());
            case '4' -> setStyle(Style.turquoise());
            case 'g' -> toggle(LineRole.GRID);
            case 'c' -> toggle(LineRole.CONSTRUCTION_CIRCLE);
            case 'h' -> toggle(LineRole.AUXILIARY);
            case 'm' -> toggle(LineRole.PATTERN);
            case '[' -> patternWidth(-0.1);
            case ']' -> patternWidth(0.1);
            case 'q' -> variant.landscape = !variant.landscape;
            case 's' -> save();
            case 'o' -> selectInput("Variante öffnen", "fileSelected");
            case 'p' -> export(RasterExporter.Format.PNG);
            case 't' -> export(RasterExporter.Format.TIFF);
            case 'e' -> export(RasterExporter.Format.PNG, RasterExporter.Format.TIFF);
            default -> {
                return;
            }
        }
        scene = null;
        redraw();
    }

    private void setStyle(Style s) {
        variant.style = s;
    }

    private void toggle(LineRole r) {
        RoleStyle rs = variant.style.role(r);
        variant.style = variant.style.with(r, rs.withVisible(!rs.visible()));
    }

    private void patternWidth(double delta) {
        RoleStyle rs = variant.style.role(LineRole.PATTERN);
        double w = Math.max(0.1, Math.round((rs.widthMm() + delta) * 10) / 10.0);
        variant.style = variant.style.with(LineRole.PATTERN, rs.withWidth(w));
    }

    private void save() {
        try {
            Path file = OUTPUT.resolve(variant.name + ".json");
            VariantIO.save(variant, file);
            status = "Gespeichert: " + file;
        } catch (Exception e) {
            status = "Speichern fehlgeschlagen: " + e.getMessage();
        }
    }

    /** Rückruf von {@link #selectInput}. */
    public void fileSelected(File file) {
        if (file != null) {
            load(file);
            scene = null;
            redraw();
        }
    }

    private void load(File file) {
        try {
            variant = VariantIO.load(file.toPath());
            status = "Geladen: " + file.getName();
        } catch (Exception e) {
            status = "Laden fehlgeschlagen: " + e.getMessage();
        }
    }

    private void export(RasterExporter.Format... formats) {
        Variant snapshot = variant.copy();
        exporting = true;
        status = "Export läuft …";
        redraw();
        Thread t = new Thread(() -> {
            long t0 = System.currentTimeMillis();
            try {
                List<Path> files = RasterExporter.export(snapshot, OUTPUT, formats);
                status = String.format(Locale.GERMAN, "Export fertig (%.0f s): %s",
                        (System.currentTimeMillis() - t0) / 1000.0, files.get(0).getFileName());
            } catch (Throwable e) {
                status = "Export fehlgeschlagen: " + e.getMessage();
            } finally {
                exporting = false;
                redraw();
            }
        }, "export");
        t.setDaemon(true);
        t.start();
    }
}
