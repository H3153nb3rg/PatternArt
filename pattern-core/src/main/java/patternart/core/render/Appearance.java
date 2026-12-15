package patternart.core.render;

import patternart.core.color.Palette;
import patternart.core.fill.BandSettings;
import patternart.core.fill.BrickSettings;
import patternart.core.fill.RenderMode;
import patternart.core.fill.ZoneSettings;

/** Aussehen einer Grafik: Linienstil, Darstellungsart, Palette, Bänder, Farbzone und Ziegeldarstellung. */
public record Appearance(Style style, RenderMode mode, Palette palette, BandSettings band, ZoneSettings zone,
                         BrickSettings brick) {

    public Appearance(Style style, RenderMode mode, Palette palette, BandSettings band, ZoneSettings zone) {
        this(style, mode, palette, band, zone, null);
    }

    /** Ziegeldarstellung eingeschaltet? */
    public boolean bricks() {
        return brick != null && brick.active();
    }

    public static Appearance lines(Style style) {
        return new Appearance(style, RenderMode.LINIEN, null, null, null);
    }
}
