package patternart.core.render;

import patternart.core.model.LineRole;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Stil einer Liniengrafik: Hintergrund und je Linienrolle Farbe, Strich und Sichtbarkeit.
 *
 * @param name       Name des Presets
 * @param background Hintergrundfarbe "#RRGGBB"
 * @param roles      Stil je Rolle
 */
public record Style(String name, String background, Map<LineRole, RoleStyle> roles) {

    private static final String CREAM = "#FBF8F1";

    public RoleStyle role(LineRole r) {
        RoleStyle s = roles.get(r);
        return s != null ? s : new RoleStyle("#000000", 0.3, 1, false, false);
    }

    public Style with(LineRole r, RoleStyle s) {
        Map<LineRole, RoleStyle> copy = new EnumMap<>(LineRole.class);
        copy.putAll(roles);
        copy.put(r, s);
        return new Style(name, background, copy);
    }

    /** Alle Rollen sichtbar, jede in eigener Farbe: zeigt, wie das Muster konstruiert ist. */
    public static Style construction() {
        return of("konstruktion", CREAM,
                new RoleStyle("#9C978D", 0.15, 0.7, false, true),
                new RoleStyle("#2F6DB5", 0.2, 1, false, true),
                new RoleStyle("#C8453B", 0.15, 1, true, true),
                new RoleStyle("#1A1A1A", 0.6, 1, false, true));
    }

    /** Nur die Musterlinien, dunkel auf Creme. */
    public static Style pattern() {
        return of("muster", CREAM,
                new RoleStyle("#9C978D", 0.15, 0.7, false, false),
                new RoleStyle("#2F6DB5", 0.2, 1, false, false),
                new RoleStyle("#C8453B", 0.15, 1, true, false),
                new RoleStyle("#1A1A1A", 0.8, 1, false, true));
    }

    /** Gold auf Lapislazuli-Blau. */
    public static Style gold() {
        return of("gold", "#0E2A47",
                new RoleStyle("#3C5A7A", 0.15, 0.8, false, false),
                new RoleStyle("#6F8FB0", 0.2, 1, false, false),
                new RoleStyle("#8FA8C2", 0.15, 1, true, false),
                new RoleStyle("#C9A24A", 0.8, 1, false, true));
    }

    /** Türkis auf Sandton. */
    public static Style turquoise() {
        return of("tuerkis", "#F4EFE3",
                new RoleStyle("#B5AC98", 0.15, 0.7, false, false),
                new RoleStyle("#B5AC98", 0.2, 1, false, false),
                new RoleStyle("#D08A5B", 0.15, 1, true, false),
                new RoleStyle("#12707A", 0.8, 1, false, true));
    }

    public static List<Style> presets() {
        return List.of(construction(), pattern(), gold(), turquoise());
    }

    public static Style preset(String name) {
        return presets().stream().filter(s -> s.name().equals(name)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unbekannter Stil: " + name));
    }

    private static Style of(String name, String bg, RoleStyle grid, RoleStyle circle, RoleStyle aux, RoleStyle pattern) {
        Map<LineRole, RoleStyle> m = new EnumMap<>(LineRole.class);
        m.put(LineRole.GRID, grid);
        m.put(LineRole.CONSTRUCTION_CIRCLE, circle);
        m.put(LineRole.AUXILIARY, aux);
        m.put(LineRole.PATTERN, pattern);
        return new Style(name, bg, m);
    }
}
