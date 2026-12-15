package patternart.core.render;

/**
 * Darstellung einer Linienrolle.
 *
 * @param color   Farbe als "#RRGGBB"
 * @param widthMm Strichstärke in Millimetern
 * @param opacity Deckkraft 0 bis 1
 * @param dashed  gestrichelt
 * @param visible sichtbar
 */
public record RoleStyle(String color, double widthMm, double opacity, boolean dashed, boolean visible) {

    public RoleStyle withVisible(boolean v) {
        return new RoleStyle(color, widthMm, opacity, dashed, v);
    }

    public RoleStyle withWidth(double w) {
        return new RoleStyle(color, w, opacity, dashed, visible);
    }
}
