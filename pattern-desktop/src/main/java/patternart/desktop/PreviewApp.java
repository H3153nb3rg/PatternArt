package patternart.desktop;

import patternart.core.color.Palettes;
import patternart.core.io.StylePresets;
import patternart.core.construct.EightFoldStarConstruction;
import patternart.core.fill.RenderMode;
import patternart.core.construct.HankinConstruction;
import patternart.core.io.Randomizer;
import patternart.core.io.Variant;
import patternart.core.io.VariantIO;
import patternart.core.model.LineRole;
import patternart.core.model.Scene;
import patternart.core.render.RoleStyle;
import patternart.core.render.SceneRenderer;
import patternart.core.render.Style;
import patternart.core.tiling.Tiling;
import patternart.core.tiling.Tilings;
import processing.awt.PGraphicsJava2D;
import processing.core.PApplet;

import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.Rectangle2D;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;
import javax.swing.SwingUtilities;

/**
 * Bildschirmvorschau mit Reglern, Knöpfen und Tastatursteuerung. Zeichnet mit demselben Renderer wie der
 * Druckexport, daher sieht der Druck genauso aus wie die Vorschau, nur feiner.
 *
 * <p>Start: {@code gradlew run} oder {@code gradlew run --args="variants/girih.json"}</p>
 */
public class PreviewApp extends PApplet {

    private static final float SIDEBAR = 400;
    private static final float MARGIN = 24;
    private static final float ROW = 27;
    private static final Path OUTPUT = Path.of("output");

    private static String startFile;

    private Variant variant = new Variant();
    private Scene scene;
    /** Im Dateidialog gewählte Datei; der Dialog ruft {@link #fileSelected} auf einem eigenen Thread auf. */
    private volatile File pendingFile;
    private volatile String status = "Bereit";
    private volatile boolean busy;

    private final List<Widget> widgets = new ArrayList<>();
    private Slider dragging;

    public static void main(String[] args) {
        if (args.length > 0) {
            startFile = args[0];
        }
        PApplet.main(PreviewApp.class);
    }

    /** Mustertypen in der Reihenfolge des Umschaltknopfs: Achter-Stern, dann alle Kachelungen. */
    private static final List<String> TYPES = new ArrayList<>();

    static {
        TYPES.add(EightFoldStarConstruction.ID);
        for (Tiling t : Tilings.all()) {
            TYPES.add(t.id());
        }
    }

    @Override
    public void settings() {
        size(1320, 980);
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
        buildWidgets();
        noLoop();
        redrawOnResize();
    }

    /**
     * Ohne {@code loop()} zeichnet Processing nach einer Größenänderung nicht neu: Sein eigener Rückruf am
     * Canvas löst {@code redraw()} aus, bevor die Skizze die neue Größe übernimmt, und danach streckt AWT nur
     * das alte Bild. Dieser Rückruf am Fenster läuft nach dem von Processing und zeichnet in der neuen Größe.
     */
    private void redrawOnResize() {
        Window window = SwingUtilities.getWindowAncestor((Component) surface.getNative());
        if (window != null) {
            window.addComponentListener(new ComponentAdapter() {
                @Override
                public void componentResized(ComponentEvent e) {
                    redraw();
                }
            });
        }
    }

    private boolean isHankin() {
        return HankinConstruction.ID.equals(variant.generator);
    }

    private int presetIndex = -1;

    private String presetLabel() {
        return presetIndex < 0 ? "–" : StylePresets.all().get(presetIndex).label();
    }

    /** Lädt die nächste Stilvorlage (Startvariante je historischem Stil). */
    private void nextPreset() {
        List<StylePresets.Preset> all = StylePresets.all();
        presetIndex = (presetIndex + 1) % all.size();
        variant = all.get(presetIndex).load();
        status = "Stilvorlage: " + all.get(presetIndex).label();
    }

    private Tiling tiling() {
        return Tilings.byId(variant.tiling);
    }

    private void buildWidgets() {
        widgets.add(new Button(() -> "Stilvorlage: " + presetLabel(), this::nextPreset, () -> true));
        widgets.add(new Button(() -> "Muster: " + typeLabel(), this::nextType, () -> true));
        widgets.add(new Button(() -> "Sternform {8/" + variant.starStep + "}",
                () -> variant.starStep = variant.starStep == 2 ? 3 : 2, () -> !isHankin()));
        widgets.add(new Slider("Kontaktwinkel", "%.1f°", () -> tiling().minAngle(), () -> tiling().maxAngle(), 0.5,
                () -> variant.contactAngle, x -> variant.contactAngle = x, this::isHankin));
        widgets.add(new Slider("Kontaktabstand", "%.2f", () -> -0.4, () -> 0.4, 0.01,
                () -> variant.contactOffset, x -> variant.contactOffset = x, this::isHankin));
        widgets.add(new Slider("Drehung", "%.1f°", () -> -20, () -> 20, 0.5,
                () -> variant.twist, x -> variant.twist = x, this::isHankin));
        widgets.add(new Slider("Rosette", "%.2f", () -> 0, () -> 2, 0.05,
                () -> variant.rosette, x -> variant.rosette = x, this::isHankin));
        widgets.add(new Slider("Schwung", "%.2f", () -> -1, () -> 1, 0.05,
                () -> variant.swirl, x -> variant.swirl = x, this::isHankin));
        widgets.add(new Slider("Schleifen", "%.2f", () -> 0, () -> 1, 0.05,
                () -> variant.loop, x -> variant.loop = x, this::isHankin));
        widgets.add(new Slider("Kreise", "%.2f", () -> 0, () -> 1.5, 0.01,
                () -> variant.circle, x -> variant.circle = x, this::isHankin));
        widgets.add(new Button(() -> "Kreise: " + (variant.circleOnly ? "nur Kreise" : "mit Sternlinien"),
                () -> variant.circleOnly = !variant.circleOnly, () -> isHankin() && variant.circle > 0));
        widgets.add(new Button(() -> "Komposition: " + (variant.composition.central ? "Medaillon mit Rahmen" : "Fläche"),
                () -> variant.composition.central = !variant.composition.central, () -> true));
        widgets.add(new Button(() -> "Medaillon: " + ("vieleck".equals(variant.composition.shape) ? "Vieleck" : "Kreis")
                + (variant.composition.background ? ", Fond mit Muster" : ", Fond leer"), this::nextMedallion,
                () -> variant.composition.central));
        widgets.add(new Slider("Medaillon", "%.2f", () -> 0.3, () -> 1, 0.01,
                () -> variant.composition.radius, x -> variant.composition.radius = x, () -> variant.composition.central));
        widgets.add(new Slider("Eckmedaillons", "%.2f", () -> 0, () -> 0.8, 0.01,
                () -> variant.composition.corner, x -> variant.composition.corner = x, () -> variant.composition.central));
        widgets.add(new Slider("Rahmen", "%.0f mm", () -> 0, () -> 40, 1,
                () -> variant.composition.frameMm, x -> variant.composition.frameMm = x, () -> variant.composition.central));
        widgets.add(new Slider("Rapporte", "%.1f", () -> 1, () -> 16, 0.5,
                () -> variant.columns, x -> variant.columns = x, () -> true));
        widgets.add(new Slider("Musterlinie", "%.1f mm", () -> 0.1, () -> 3, 0.1,
                () -> variant.style.role(LineRole.PATTERN).widthMm(),
                x -> variant.style = variant.style.with(LineRole.PATTERN, variant.style.role(LineRole.PATTERN).withWidth(x)),
                () -> variant.mode != RenderMode.MISCHUNG));
        widgets.add(new Button(() -> "Darstellung: " + variant.mode.label(), this::nextMode, () -> true));
        widgets.add(new Button(() -> "Palette: " + variant.fill.paletteName, this::nextPalette, this::filled));
        widgets.add(new Button(() -> "Farbschema: " + variant.fill.scheme, this::nextScheme,
                () -> filled() && harmonic()));
        widgets.add(new Slider("Grundton", "%.0f°", () -> 0, () -> 359, 1,
                () -> variant.fill.hue, x -> { variant.fill.hue = x; variant.fill.resolve(); },
                () -> filled() && harmonic()));
        widgets.add(new Slider("Bandbreite", "%.1f mm", () -> 0.5, () -> 10, 0.1,
                () -> variant.band.widthMm, x -> variant.band.widthMm = x,
                () -> variant.mode == RenderMode.MISCHUNG || variant.brick.is("bannai")));
        widgets.add(new Slider("Bandkontur", "%.2f mm", () -> 0, () -> 1.5, 0.05,
                () -> variant.band.contourMm, x -> variant.band.contourMm = x, () -> variant.mode == RenderMode.MISCHUNG));
        widgets.add(new Button(() -> "Flechtband: " + (variant.band.interlace ? "über/unter" : "aus"),
                () -> variant.band.interlace = !variant.band.interlace, () -> variant.mode == RenderMode.MISCHUNG));
        widgets.add(new Slider("Schatten", "%.2f", () -> 0, () -> 0.6, 0.01,
                () -> variant.band.shadow ? variant.band.shadowOpacity : 0,
                x -> { variant.band.shadowOpacity = x; variant.band.shadow = x > 0; },
                () -> variant.mode == RenderMode.MISCHUNG && variant.band.interlace));
        widgets.add(new Button(() -> "Farbzone: " + (variant.zone.enabled ? "an, jede " + variant.zone.every + ". Rosette" : "aus"),
                this::nextZone, this::filled));
        widgets.add(new Slider("Zonenradius", "%.1f Rapporte", () -> 0.5, () -> 3, 0.1,
                () -> variant.zone.radius, x -> variant.zone.radius = x, () -> filled() && variant.zone.enabled));
        widgets.add(new Button(() -> "Ziegel: " + brickLabel(variant.brick.kind), this::nextBrick, () -> true));
        widgets.add(new Button(() -> "Verband: " + bondLabel(variant.brick.bond), this::nextBond,
                () -> variant.brick.active()));
        widgets.add(new Slider("Ziegellänge", "%.1f mm", () -> 3, () -> 60, 0.5,
                () -> variant.brick.lengthMm, x -> variant.brick.lengthMm = x, () -> variant.brick.active()));
        widgets.add(new Slider("Lagenhöhe", "%.1f mm", () -> 2, () -> 20, 0.5,
                () -> variant.brick.heightMm, x -> variant.brick.heightMm = x, () -> variant.brick.active()));
        widgets.add(new Slider("Fuge", "%.1f mm", () -> 0, () -> 3, 0.1,
                () -> variant.brick.jointMm, x -> variant.brick.jointMm = x, () -> variant.brick.active()));
        widgets.add(new Button(() -> "Stil: " + variant.style.name(), this::nextStyle, () -> variant.mode == RenderMode.LINIEN));
        widgets.add(new Button(() -> "Ebenen: " + layers(), this::nextLayerSet, () -> true));
        widgets.add(new Button(() -> variant.landscape ? "Format: A2 quer" : "Format: A2 hoch",
                () -> variant.landscape = !variant.landscape, () -> true));
        widgets.add(new Button(() -> "Zufall (gleicher Typ)", () -> random(true), () -> true));
        widgets.add(new Button(() -> "Zufall (alles)", () -> random(false), () -> true));
        widgets.add(new Button(() -> "Variantenblatt", this::sheet, () -> true));
        widgets.add(new Button(() -> "Variante speichern", this::save, () -> true));
        widgets.add(new Button(() -> "Variante öffnen", () -> selectInput("Variante öffnen", "fileSelected"), () -> true));
        widgets.add(new Slider("Videodauer", "%.0f s", () -> 5, () -> 60, 1,
                () -> variant.video.seconds, x -> variant.video.seconds = x, () -> true));
        widgets.add(new Slider("Videoausschnitt", "%.1f×", () -> 1, () -> 4, 0.1,
                () -> variant.video.zoom, x -> variant.video.zoom = x, () -> true));
        widgets.add(new Button(() -> String.format(Locale.GERMAN, "Video %.0f s (1080p)", variant.video.seconds),
                this::video, () -> true));
        widgets.add(new Button(() -> "Export PNG und TIFF",
                () -> export(RasterExporter.Format.PNG, RasterExporter.Format.TIFF), () -> true));
        widgets.add(new Button(() -> "Export SVG (Plotter)", this::exportSvg, () -> true));
    }

    private static String brickLabel(String kind) {
        return switch (kind == null ? "aus" : kind) {
            case "ziegel" -> "Mauerverband";
            case "bannai" -> "Banna'i";
            case "ablaq" -> "Ablaq";
            default -> "aus";
        };
    }

    private static String bondLabel(String bond) {
        return switch (bond == null ? "laeufer" : bond) {
            case "drittel" -> "Drittelversatz";
            case "stapel" -> "Stapel (Fugen übereinander)";
            default -> "Läufer (halber Versatz)";
        };
    }

    /** Ziegel: aus, Mauerverband, Banna'i, Ablaq. */
    private void nextBrick() {
        variant.brick.kind = next(patternart.core.fill.BrickSettings.KINDS, variant.brick.kind);
    }

    private void nextBond() {
        variant.brick.bond = next(patternart.core.fill.BrickSettings.BONDS, variant.brick.bond);
    }

    private static String next(String[] values, String current) {
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(current)) {
                return values[(i + 1) % values.length];
            }
        }
        return values[0];
    }

    /** Medaillon: Kreis, Vieleck, Kreis mit Fond, Vieleck mit Fond. */
    private void nextMedallion() {
        boolean poly = "vieleck".equals(variant.composition.shape);
        if (!poly) {
            variant.composition.shape = "vieleck";
        } else {
            variant.composition.shape = "kreis";
            variant.composition.background = !variant.composition.background;
        }
    }

    private boolean filled() {
        return variant.mode != RenderMode.LINIEN;
    }

    private boolean harmonic() {
        return "harmonisch".equals(variant.fill.paletteName);
    }

    private void nextMode() {
        RenderMode[] m = RenderMode.values();
        variant.mode = m[(variant.mode.ordinal() + 1) % m.length];
        if (variant.mode != RenderMode.LINIEN) {
            // In der Flächengrafik stören Konstruktionslinien meist: nur Musterlinien zeigen.
            for (LineRole r : LineRole.values()) {
                variant.style = variant.style.with(r, variant.style.role(r).withVisible(r == LineRole.PATTERN));
            }
        }
    }

    private static final List<String> PALETTES = List.of("zellij", "isfahan", "erde", "sandstein", "timuriden", "iznik", "gitter", "blau-weiss", "marmor", "gold-lapis", "harmonisch");

    private void nextPalette() {
        variant.fill.paletteName = PALETTES.get((PALETTES.indexOf(variant.fill.paletteName) + 1) % PALETTES.size());
        variant.fill.resolve();
    }

    private void nextScheme() {
        List<String> s = Palettes.SCHEMES;
        variant.fill.scheme = s.get((s.indexOf(variant.fill.scheme) + 1) % s.size());
        variant.fill.resolve();
    }

    /** Aus, dann jede 2., 3., 4. Rosette. */
    private void nextZone() {
        if (!variant.zone.enabled) {
            variant.zone.enabled = true;
            variant.zone.every = 2;
        } else if (variant.zone.every < 4) {
            variant.zone.every++;
        } else {
            variant.zone.enabled = false;
        }
    }

    private String typeLabel() {
        return isHankin() ? tiling().label() : "Achter-Stern (Zirkel)";
    }

    private void nextType() {
        String current = isHankin() ? variant.tiling : EightFoldStarConstruction.ID;
        String next = TYPES.get((TYPES.indexOf(current) + 1) % TYPES.size());
        if (EightFoldStarConstruction.ID.equals(next)) {
            variant.generator = EightFoldStarConstruction.ID;
        } else {
            variant.generator = HankinConstruction.ID;
            variant.tiling = next;
            variant.contactAngle = Tilings.byId(next).defaultAngle();
        }
        variant.name = next;
    }

    private void nextStyle() {
        List<Style> presets = Style.presets();
        int i = 0;
        for (int k = 0; k < presets.size(); k++) {
            if (presets.get(k).name().equals(variant.style.name())) {
                i = k;
            }
        }
        Style next = presets.get((i + 1) % presets.size());
        double w = variant.style.role(LineRole.PATTERN).widthMm();
        variant.style = next.with(LineRole.PATTERN, next.role(LineRole.PATTERN).withWidth(w));
    }

    private String layers() {
        StringBuilder sb = new StringBuilder();
        String[] names = {"Gitter", "Kreise", "Hilfslinien", "Muster"};
        for (LineRole r : LineRole.values()) {
            if (variant.style.role(r).visible()) {
                sb.append(sb.isEmpty() ? "" : ", ").append(names[r.ordinal()]);
            }
        }
        return sb.isEmpty() ? "keine" : sb.toString();
    }

    /** Schaltet zwischen "nur Muster" und "alles sichtbar" um. */
    private void nextLayerSet() {
        boolean all = variant.style.role(LineRole.GRID).visible();
        for (LineRole r : LineRole.values()) {
            boolean v = r == LineRole.PATTERN || !all;
            variant.style = variant.style.with(r, variant.style.role(r).withVisible(v));
        }
    }

    private void random(boolean keepType) {
        long seed = System.nanoTime() & 0xffffffL;
        variant = Randomizer.randomize(variant, seed, keepType);
        status = "Zufallsvariante, Startwert " + seed;
    }

    @Override
    public void draw() {
        File file = pendingFile;
        if (file != null) {
            pendingFile = null;
            load(file);
            scene = null;
        }
        Scene scene = this.scene;
        if (scene == null) {
            try {
                scene = variant.scene();
            } catch (RuntimeException e) {
                status = "Fehler: " + e.getMessage();
                variant = new Variant();
                scene = variant.scene();
            }
            this.scene = scene;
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
        java.awt.Stroke oldStroke = g2.getStroke();
        java.awt.Paint oldPaint = g2.getPaint();
        Rectangle2D page = new Rectangle2D.Double(ox, oy, pageW, pageH);
        g2.clip(page);
        SceneRenderer.render(scene, variant.appearance(), new Java2DCanvas(g2, page), pxPerMm, ox, oy, 0.6);
        g2.setClip(oldClip);
        g2.setStroke(oldStroke);
        g2.setPaint(oldPaint);

        drawSidebar();
    }

    private void drawSidebar() {
        float x0 = width - SIDEBAR;
        float x = x0 + 16;
        float w = SIDEBAR - 32;
        noStroke();
        fill(0x22);
        rect(x0, 0, SIDEBAR, height);
        textSize(13);
        float y = 48 - scroll;
        for (Widget wd : widgets) {
            if (!wd.visible()) {
                continue;
            }
            y = wd.layout(x, y, w);
            wd.draw();
        }
        fill(0xAA);
        textAlign(LEFT, BASELINE);
        y += 18;
        text("Export: " + RasterExporter.pixels(variant.layout().totalWidthMm(), variant.dpi) + " × "
                + RasterExporter.pixels(variant.layout().totalHeightMm(), variant.dpi) + " px bei " + variant.dpi + " dpi", x, y);
        y += 20;
        text("Tasten: r Zufall, v Blatt, s speichern, e Export, x SVG, w Video", x, y);
        // Seitenleiste mit dem Mausrad verschiebbar, wenn nicht alles passt
        float content = y + scroll + 10;
        maxScroll = Math.max(0, content - (height - 44));
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        fill(0x22);
        rect(x0, 0, SIDEBAR, 44);
        rect(x0, height - 40, SIDEBAR, 40);
        fill(0xEE);
        textSize(16);
        text("PatternArt", x, 32);
        textSize(13);
        if (maxScroll > 0) {
            fill(0x88);
            textAlign(RIGHT, BASELINE);
            text(scroll < maxScroll ? "Mausrad: mehr ▾" : "▴", x + w, 32);
            textAlign(LEFT, BASELINE);
        }
        fill(busy ? color(240, 190, 80) : color(150, 210, 150));
        text(status, x, height - 20);
    }

    private float scroll, maxScroll;

    @Override
    public void mouseWheel(processing.event.MouseEvent e) {
        if (mouseX >= width - SIDEBAR) {
            scroll = Math.max(0, Math.min(maxScroll, scroll + e.getCount() * 40));
            redraw();
        }
    }

    @Override
    public void mousePressed() {
        if (busy) {
            return;
        }
        for (Widget wd : widgets) {
            if (wd.visible() && wd.hit(mouseX, mouseY)) {
                if (wd instanceof Slider s) {
                    dragging = s;
                    s.set(mouseX);
                } else if (wd instanceof Button b) {
                    b.action.run();
                }
                changed();
                return;
            }
        }
    }

    @Override
    public void mouseDragged() {
        if (dragging != null) {
            dragging.set(mouseX);
            changed();
        }
    }

    @Override
    public void mouseReleased() {
        dragging = null;
    }

    private void changed() {
        scene = null;
        redraw();
    }

    @Override
    public void keyPressed() {
        if (busy) {
            return;
        }
        switch (key) {
            case 'n' -> nextType();
            case 'k' -> variant.starStep = variant.starStep == 2 ? 3 : 2;
            case '+', '=' -> variant.columns = Math.min(16, variant.columns + 1);
            case '-' -> variant.columns = Math.max(1, variant.columns - 1);
            case '1' -> setStyle(Style.construction());
            case '2' -> setStyle(Style.pattern());
            case '3' -> setStyle(Style.gold());
            case '4' -> setStyle(Style.turquoise());
            case 'g' -> toggle(LineRole.GRID);
            case 'c' -> toggle(LineRole.CONSTRUCTION_CIRCLE);
            case 'h' -> toggle(LineRole.AUXILIARY);
            case 'm' -> toggle(LineRole.PATTERN);
            case 'q' -> variant.landscape = !variant.landscape;
            case 'f' -> nextMode();
            case 'l' -> nextPalette();
            case 'z' -> nextZone();
            case 'i' -> variant.band.interlace = !variant.band.interlace;
            case 'r' -> random(true);
            case 'R' -> random(false);
            case 'v' -> sheet();
            case 's' -> save();
            case 'o' -> selectInput("Variante öffnen", "fileSelected");
            case 'p' -> export(RasterExporter.Format.PNG);
            case 't' -> export(RasterExporter.Format.TIFF);
            case 'e' -> export(RasterExporter.Format.PNG, RasterExporter.Format.TIFF);
            case 'w' -> video();
            case 'x' -> exportSvg();
            default -> {
                if (keyCode == LEFT || keyCode == RIGHT) {
                    double step = keyCode == LEFT ? -0.5 : 0.5;
                    if (isHankin()) {
                        Tiling t = tiling();
                        variant.contactAngle = Math.max(t.minAngle(), Math.min(t.maxAngle(), variant.contactAngle + step));
                    }
                } else {
                    return;
                }
            }
        }
        changed();
    }

    private void setStyle(Style s) {
        variant.style = s;
    }

    private void toggle(LineRole r) {
        RoleStyle rs = variant.style.role(r);
        variant.style = variant.style.with(r, rs.withVisible(!rs.visible()));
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

    /**
     * Rückruf von {@link #selectInput}. Läuft nicht auf dem Zeichen-Thread, deshalb wird die Datei nur übergeben
     * und erst in {@link #draw()} geladen; sonst könnte {@code scene} mitten im Zeichnen auf {@code null} springen.
     */
    public void fileSelected(File file) {
        if (file != null) {
            pendingFile = file;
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

    private void sheet() {
        Variant snapshot = variant.copy();
        background(() -> "Variantenblatt: " + VariantSheet.write(snapshot, OUTPUT, 4, 4).getFileName());
    }

    private void export(RasterExporter.Format... formats) {
        Variant snapshot = variant.copy();
        background(() -> "Export fertig: " + RasterExporter.export(snapshot, OUTPUT, formats).get(0).getFileName());
    }

    private void exportSvg() {
        Variant snapshot = variant.copy();
        background(() -> "Plotter-SVG: " + PlotExporter.export(snapshot, OUTPUT, PlotExporter.DEFAULT_PEN_MM).summary());
    }

    private void video() {
        Variant snapshot = variant.copy();
        int total = snapshot.video.totalFrames();
        background(() -> {
            VideoExporter.Result r = VideoExporter.export(snapshot, OUTPUT, false, i -> {
                if (i % snapshot.video.fps == 0) {
                    status = "Video: Bild " + i + " von " + total;
                    redraw();
                }
            });
            return (r.frames() ? "Einzelbilder (ffmpeg fehlt): " : "Video fertig: ") + r.output().getFileName();
        });
    }

    private interface Job {
        String run() throws Exception;
    }

    private void background(Job job) {
        busy = true;
        status = "Läuft …";
        redraw();
        Thread t = new Thread(() -> {
            long t0 = System.currentTimeMillis();
            try {
                status = job.run() + String.format(Locale.GERMAN, " (%.0f s)", (System.currentTimeMillis() - t0) / 1000.0);
            } catch (Throwable e) {
                status = "Fehlgeschlagen: " + e.getMessage();
            } finally {
                busy = false;
                redraw();
            }
        }, "export");
        t.setDaemon(true);
        t.start();
    }

    // ---- einfache Bedienelemente ----

    private abstract class Widget {
        float x, y, w, h;

        abstract boolean visible();

        abstract float layout(float x, float y, float w);

        abstract void draw();

        boolean hit(float mx, float my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private final class Button extends Widget {
        final Supplier<String> label;
        final Runnable action;
        final BooleanSupplier shown;

        Button(Supplier<String> label, Runnable action, BooleanSupplier shown) {
            this.label = label;
            this.action = action;
            this.shown = shown;
        }

        @Override
        boolean visible() {
            return shown.getAsBoolean();
        }

        @Override
        float layout(float x, float y, float w) {
            this.x = x;
            this.y = y + 6;
            this.w = w;
            this.h = ROW - 4;
            return y + ROW + 2;
        }

        @Override
        void draw() {
            boolean over = hit(mouseX, mouseY);
            fill(over ? 0x4A : 0x3A);
            stroke(0x55);
            rect(x, y, w, h, 5);
            noStroke();
            fill(0xEE);
            textAlign(LEFT, CENTER);
            text(label.get(), x + 10, y + h / 2);
        }
    }

    private final class Slider extends Widget {
        final String name;
        final String format;
        final DoubleSupplier min;
        final DoubleSupplier max;
        final double step;
        final DoubleSupplier get;
        final DoubleConsumer put;
        final BooleanSupplier shown;

        Slider(String name, String format, DoubleSupplier min, DoubleSupplier max, double step,
               DoubleSupplier get, DoubleConsumer put, BooleanSupplier shown) {
            this.name = name;
            this.format = format;
            this.min = min;
            this.max = max;
            this.step = step;
            this.get = get;
            this.put = put;
            this.shown = shown;
        }

        @Override
        boolean visible() {
            return shown.getAsBoolean();
        }

        @Override
        float layout(float x, float y, float w) {
            this.x = x;
            this.y = y + 20;
            this.w = w;
            this.h = 16;
            return y + 40;
        }

        @Override
        void draw() {
            double lo = min.getAsDouble(), hi = max.getAsDouble(), v = get.getAsDouble();
            fill(0xCC);
            textAlign(LEFT, BASELINE);
            text(name, x, y - 6);
            textAlign(RIGHT, BASELINE);
            text(String.format(Locale.GERMAN, format, v), x + w, y - 6);
            float f = (float) ((v - lo) / (hi - lo));
            f = Math.max(0, Math.min(1, f));
            noStroke();
            fill(0x44);
            rect(x, y + h / 2 - 3, w, 6, 3);
            fill(0xC9, 0xA2, 0x4A);
            rect(x, y + h / 2 - 3, w * f, 6, 3);
            fill(0xEE);
            ellipse(x + w * f, y + h / 2, 14, 14);
        }

        void set(float mx) {
            double lo = min.getAsDouble(), hi = max.getAsDouble();
            double f = Math.max(0, Math.min(1, (mx - x) / w));
            double v = lo + f * (hi - lo);
            v = Math.round(v / step) * step;
            put.accept(Math.max(lo, Math.min(hi, Math.round(v * 1000) / 1000.0)));
        }
    }
}
