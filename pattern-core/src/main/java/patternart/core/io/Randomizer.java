package patternart.core.io;

import patternart.core.construct.EightFoldStarConstruction;
import patternart.core.construct.HankinConstruction;
import patternart.core.color.Palettes;
import patternart.core.fill.RenderMode;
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
            if (v.contactOffset > 0 && r.nextBoolean()) {
                v.contactOffset = -v.contactOffset;
            }
            v.twist = r.nextDouble() < 0.75 ? 0 : Math.round((r.nextBoolean() ? 1 : -1) * (3 + r.nextDouble() * 9) * 2) / 2.0;
            v.rosette = r.nextDouble() < 0.7 ? 0 : Math.round((0.6 + r.nextDouble() * 0.8) * 20) / 20.0;
        }
        v.columns = 3 + r.nextInt(6);
        v.name = (EightFoldStarConstruction.ID.equals(v.generator) ? v.generator : v.tiling) + "-zufall-" + seed;
        if (v.mode == RenderMode.LINIEN) {
            List<Style> styles = Style.presets();
            v.style = styles.get(1 + r.nextInt(styles.size() - 1));
        } else {
            List<String> names = List.of("zellij", "isfahan", "erde", "harmonisch");
            v.fill.paletteName = names.get(r.nextInt(names.size()));
            v.fill.scheme = Palettes.SCHEMES.get(r.nextInt(Palettes.SCHEMES.size()));
            v.fill.hue = r.nextInt(360);
            v.fill.resolve();
            v.band.widthMm = Math.round((1 + r.nextDouble() * 4) * 10) / 10.0;
            v.zone.enabled = r.nextDouble() < 0.3;
            v.zone.every = 2 + r.nextInt(3);
            v.band.interlace = r.nextDouble() < 0.5;
        }
        // Phase 6, am Ende gezogen, damit ältere Startwerte ihre übrigen Werte behalten
        v.swirl = 0;
        v.loop = 0;
        v.circle = 0;
        v.circleOnly = false;
        if (!EightFoldStarConstruction.ID.equals(v.generator)) {
            if (r.nextDouble() < 0.2) {
                v.swirl = Math.round((r.nextBoolean() ? 1 : -1) * (0.15 + r.nextDouble() * 0.45) * 20) / 20.0;
            }
            if (r.nextDouble() < 0.2) {
                v.loop = Math.round((0.2 + r.nextDouble() * 0.4) * 20) / 20.0;
            }
            if (r.nextDouble() < 0.1) {
                v.circle = Math.round((0.7 + r.nextDouble() * 0.7) * 100) / 100.0;
                v.circleOnly = r.nextDouble() < 0.3;
            }
        }
        return v;
    }
}
