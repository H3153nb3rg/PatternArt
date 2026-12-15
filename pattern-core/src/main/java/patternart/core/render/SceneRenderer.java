package patternart.core.render;

import patternart.core.model.LineRole;
import patternart.core.model.Primitive;
import patternart.core.model.Scene;

/** Zeichnet eine Szene Rolle für Rolle, von hinten (Grundgitter) nach vorn (Musterlinien). */
public final class SceneRenderer {

    private static final double DASH_MM = 1.6;
    private static final double GAP_MM = 1.0;

    private SceneRenderer() {
    }

    /**
     * @param pxPerMm Pixel je Millimeter
     * @param offsetX Verschiebung in Pixeln
     * @param offsetY Verschiebung in Pixeln
     * @param minStrokePx kleinste Strichstärke in Pixeln, damit feine Linien in der Vorschau sichtbar bleiben
     */
    public static void render(Scene scene, Style style, Canvas canvas, double pxPerMm,
                              double offsetX, double offsetY, double minStrokePx) {
        canvas.clear(Colors.parse(style.background()));
        for (LineRole role : LineRole.values()) {
            RoleStyle rs = style.role(role);
            if (!rs.visible()) {
                continue;
            }
            double[] dash = rs.dashed() ? new double[]{DASH_MM * pxPerMm, GAP_MM * pxPerMm} : null;
            canvas.stroke(Colors.parse(rs.color(), rs.opacity()), Math.max(minStrokePx, rs.widthMm() * pxPerMm), dash);
            for (Primitive p : scene.primitives()) {
                if (p.role() != role) {
                    continue;
                }
                if (p instanceof Primitive.Line l) {
                    canvas.line(offsetX + l.segment().a().x() * pxPerMm, offsetY + l.segment().a().y() * pxPerMm,
                            offsetX + l.segment().b().x() * pxPerMm, offsetY + l.segment().b().y() * pxPerMm);
                } else if (p instanceof Primitive.Ring r) {
                    canvas.circle(offsetX + r.circle().center().x() * pxPerMm, offsetY + r.circle().center().y() * pxPerMm,
                            r.circle().radius() * pxPerMm);
                }
            }
        }
    }
}
