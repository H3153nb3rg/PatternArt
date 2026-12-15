package patternart.core.render;

import patternart.core.color.Palette;
import patternart.core.fill.BandSettings;
import patternart.core.fill.RenderMode;
import patternart.core.fill.ZoneSettings;

/** Aussehen einer Grafik: Linienstil, Darstellungsart, Palette, Bänder und Farbzone. */
public record Appearance(Style style, RenderMode mode, Palette palette, BandSettings band, ZoneSettings zone) {

    public static Appearance lines(Style style) {
        return new Appearance(style, RenderMode.LINIEN, null, null, null);
    }
}
