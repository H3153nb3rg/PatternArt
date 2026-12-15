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

    public PageLayout layout() {
        double w = landscape ? format.heightMm : format.widthMm;
        double h = landscape ? format.widthMm : format.heightMm;
        return new PageLayout(w, h, bleedMm, columns);
    }

    public Motif motif() {
        return Generators.byId(generator).build(this);
    }

    public Scene scene() {
        Motif m = motif();
        if (mode == RenderMode.LINIEN) {
            return layout().arrange(m);
        }
        return layout().arrange(m, FaceFinder.find(m), zone);
    }

    /** Alles, was der Renderer außer der Szene braucht. */
    public Appearance appearance() {
        return new Appearance(style, mode, fill.palette, band, zone);
    }

    public Variant copy() {
        return VariantIO.fromJson(VariantIO.toJson(this));
    }
}
