package patternart.core.fill;

import patternart.core.color.Palette;
import patternart.core.color.Palettes;

/** Einstellungen der Flächengrafik. */
public class FillSettings {

    /** Name eines Presets (zellij, isfahan, erde) oder "harmonisch". */
    public String paletteName = "zellij";

    /** Für "harmonisch": analog, komplementaer, triadisch, ton-in-ton. */
    public String scheme = "analog";

    /** Für "harmonisch": Grundton in Grad. */
    public double hue = 220;

    /** Für "harmonisch": Buntheit. */
    public double chroma = 0.12;

    /** Aufgelöste Palette; wird gespeichert, damit die Variante unabhängig von späteren Preset-Änderungen bleibt. */
    public Palette palette = Palettes.zellij();

    /** Berechnet {@link #palette} aus Name, Schema und Grundton neu. */
    public void resolve() {
        if ("harmonisch".equals(paletteName)) {
            palette = Palettes.harmonic(scheme, hue, chroma);
        } else {
            palette = Palettes.presets().stream().filter(p -> p.name().equals(paletteName)).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Unbekannte Palette: " + paletteName));
        }
    }
}
