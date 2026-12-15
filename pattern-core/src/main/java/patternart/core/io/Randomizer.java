package patternart.core.io;

import patternart.core.construct.EightFoldStarConstruction;
import patternart.core.construct.HankinConstruction;
import patternart.core.render.Style;
import patternart.core.tiling.Tiling;
import patternart.core.tiling.Tilings;

import java.util.List;
import java.util.Random;

/**
 * Zufallsvarianten, abhängig vom Mustertyp: es werden nur Werte gewählt, die zur gewählten Kachelung passen.
 * Der Startwert wird in der Variante gespeichert, damit sich jede Zufallsvariante wieder erzeugen lässt.
 */
public final class Randomizer {

    private Randomizer() {
    }

    /** Neue Variante aus dem Startwert; Mustertyp und Kachelung bleiben, wenn {@code keepType}. */
    public static Variant randomize(Variant base, long seed, boolean keepType) {
        Variant v = base.copy();
        v.seed = seed;
        Random r = new Random(seed);
        if (!keepType) {
            v.generator = HankinConstruction.ID;
            List<Tiling> all = Tilings.all();
            v.tiling = all.get(r.nextInt(all.size())).id();
        }
        if (EightFoldStarConstruction.ID.equals(v.generator)) {
            v.starStep = 2 + r.nextInt(2);
        } else {
            Tiling t = Tilings.byId(v.tiling);
            double angle = t.minAngle() + r.nextDouble() * (t.maxAngle() - t.minAngle());
            v.contactAngle = Math.round(angle * 2) / 2.0;
            v.contactOffset = r.nextDouble() < 0.6 ? 0 : Math.round((0.05 + r.nextDouble() * 0.25) * 100) / 100.0;
        }
        v.columns = 3 + r.nextInt(6);
        v.name = (EightFoldStarConstruction.ID.equals(v.generator) ? v.generator : v.tiling) + "-zufall-" + seed;
        List<Style> styles = Style.presets();
        v.style = styles.get(1 + r.nextInt(styles.size() - 1));
        return v;
    }
}
