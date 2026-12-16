package patternart.core.io;

import patternart.core.construct.Generators;
import patternart.core.fill.BandSettings;
import patternart.core.fill.FaceFinder;
import patternart.core.fill.FillSettings;
import patternart.core.fill.RenderMode;
import patternart.core.fill.ZoneSettings;
import patternart.core.render.Appearance;
import patternart.core.layout.PageFormat;
import patternart.core.layout.PageLayout;
import patternart.core.model.Motif;
import patternart.core.model.Scene;
import patternart.core.construct.HankinConstruction;
import patternart.core.fill.MotifFace;
import patternart.core.geom.Polygon;
import patternart.core.geom.Vec2;
import patternart.core.layout.Composer;
import patternart.core.tiling.Tilings;

import java.util.List;
import patternart.core.render.Style;

/**
 * Vollständiger Parametersatz einer Grafik. Als JSON gespeichert lässt sich jede Grafik exakt wieder erzeugen.
 */
public class Variant {

    /** Name, erscheint im Dateinamen des Exports. */
    public String name = "achter-stern";

    /** Mustergenerator, siehe {@link Generators}. */
    public String generator = "achter-stern";

    /** Sternpolygon {8/k}: 2 oder 3 (nur Generator "achter-stern"). */
    public int starStep = 2;

    /** Kachelung für den Generator "hankin", siehe {@link patternart.core.tiling.Tilings}. */
    public String tiling = "achteck";

    /** Kontaktwinkel in Grad zwischen Strahl und Kante (Generator "hankin"). */
    public double contactAngle = 67.5;

    /** Kontaktabstand als Anteil der Kantenlänge, 0 = beide Strahlen starten in der Kantenmitte. */
    public double contactOffset = 0;

    /**
     * Drehung in Grad: Die zur End-Ecke geneigten Strahlen bekommen Kontaktwinkel + Drehung, die anderen
     * Kontaktwinkel − Drehung. So entstehen gedrehte Sterne (Mashhad twist). 0 = symmetrisch.
     */
    public double twist = 0;

    /**
     * Rosetten nach Lee in regelmäßigen Feldern ab dem Achteck: 0 = aus, sonst Länge der Blattseite im Verhältnis
     * zum Strahl bis zur Schulter (typisch 0,5 bis 1,5). Nur wirksam, wenn sich die Strahlen benachbarter Kanten im
     * Feld treffen, also bei kleineren Kontaktwinkeln.
     */
    public double rosette = 0;

    /** Schwung der Musterlinien −1..1: S-Kurven über die Kontaktpunkte (Extended Yazd), 0 = gerade. */
    public double swirl = 0;

    /** Schleifen an den Sternspitzen 0..1: die Linien laufen über die Spitze hinaus und kehren im Bogen zurück. */
    public double loop = 0;

    /** Kreise um die Feldmitten, Radius im Verhältnis zum Umkreis des Feldes; 0 = keine (Umayyad, Kairouan). */
    public double circle = 0;

    /** Nur die Kreise zeichnen, ohne Sternlinien. */
    public boolean circleOnly = false;

    /** Rapporte über die Breite des Endformats. */
    public double columns = 4;

    public PageFormat format = PageFormat.A2;

    /** true = Querformat. */
    public boolean landscape = false;

    /** Muster so skalieren, dass es an gegenüberliegenden Rändern zusammenpasst; übrig bleibt ein freier Rand. */
    public boolean seamless = false;

    public double bleedMm = 0;

    public int dpi = 360;

    /** Startwert für künftige Zufallsvarianten. */
    public long seed = 1;

    /** Vollständiger Stil, damit eine gespeicherte Variante nicht von späteren Preset-Änderungen abhängt. */
    public Style style = Style.construction();

    /** Darstellung: Linien, Fläche oder Fläche mit Bändern. */
    public RenderMode mode = RenderMode.LINIEN;

    public FillSettings fill = new FillSettings();

    public BandSettings band = new BandSettings();

    public ZoneSettings zone = new ZoneSettings();

    /** Video vom Zeichenprozess. */
    public patternart.core.video.VideoSettings video = new patternart.core.video.VideoSettings();

    /** Zentralkomposition: Medaillon mit Rahmen statt Flächenmuster. */
    public patternart.core.layout.CompositionSettings composition = new patternart.core.layout.CompositionSettings();

    /** Ziegeldarstellung: Mauerverband, Banna'i oder Ablaq. */
    public patternart.core.fill.BrickSettings brick = new patternart.core.fill.BrickSettings();

    public PageLayout layout() {
        double w = landscape ? format.heightMm : format.widthMm;
        double h = landscape ? format.widthMm : format.heightMm;
        return new PageLayout(w, h, bleedMm, columns, seamless && (composition == null || !composition.central));
    }

    public Motif motif() {
        return Generators.byId(generator).build(this);
    }

    public Scene scene() {
        return scene(layout());
    }

    /**
     * Szene auf einer anderen Seite, etwa einem Vorschaubild im Varianten- oder Stilblatt. Die Rahmenmaße der
     * Zentralkomposition werden dabei im Verhältnis zur echten Seite verkleinert.
     */
    public Scene scene(PageLayout layout) {
        Motif m = motif();
        List<MotifFace> faces = mode == RenderMode.LINIEN ? List.of() : FaceFinder.find(m);
        ZoneSettings z = mode == RenderMode.LINIEN ? null : zone;
        if (composition == null || !composition.central) {
            return layout.arrange(m, faces, z);
        }
        PageLayout page = layout();
        double k = Math.min(layout.trimWidthMm(), layout.trimHeightMm()) / Math.min(page.trimWidthMm(), page.trimHeightMm());
        patternart.core.layout.CompositionSettings cs = copy().composition;
        cs.frameMm *= k;
        cs.innerFrameMm *= k;
        // Zentralkomposition: größte regelmäßige Fläche der Kachelung (die Rosette) in die Seitenmitte
        Polygon rosette = centerFace();
        Vec2 anchor = rosette != null ? rosette.centroid() : null;
        Scene s = layout.arrange(m, faces, z, anchor);
        Polygon placed = null;
        if (rosette != null) {
            double ks = layout.scale(m);
            Vec2 c = new Vec2(layout.totalWidthMm() / 2, layout.totalHeightMm() / 2);
            List<Vec2> pts = new java.util.ArrayList<>();
            for (Vec2 v : rosette.vertices()) {
                pts.add(c.add(v.sub(anchor).mul(ks)));
            }
            placed = new Polygon(pts);
        }
        return Composer.apply(s, cs, layout, placed);
    }

    /** Die Mittelfläche für die Zentralkomposition: das größte regelmäßige Vieleck der Kachelung. */
    public Polygon centerFace() {
        if (!HankinConstruction.ID.equals(generator)) {
            return null;
        }
        Polygon best = null;
        for (Polygon f : Tilings.byId(tiling).cellFaces()) {
            if (f.isRegular(1e-6) && (best == null || Math.abs(f.signedArea()) > Math.abs(best.signedArea()))) {
                best = f;
            }
        }
        return best;
    }

    /** Alles, was der Renderer außer der Szene braucht. */
    public Appearance appearance() {
        return new Appearance(style, mode, fill.palette, band, zone, brick);
    }

    public Variant copy() {
        return VariantIO.fromJson(VariantIO.toJson(this));
    }
}
