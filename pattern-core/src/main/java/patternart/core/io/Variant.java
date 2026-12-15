package patternart.core.io;

import patternart.core.construct.Generators;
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

    public PageLayout layout() {
        double w = landscape ? format.heightMm : format.widthMm;
        double h = landscape ? format.widthMm : format.heightMm;
        return new PageLayout(w, h, bleedMm, columns);
    }

    public Motif motif() {
        return Generators.byId(generator).build(this);
    }

    public Scene scene() {
        return layout().arrange(motif());
    }

    public Variant copy() {
        return VariantIO.fromJson(VariantIO.toJson(this));
    }
}
