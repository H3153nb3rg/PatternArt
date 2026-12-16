package patternart.core.model;

import patternart.core.geom.Rect;
import patternart.core.geom.Vec2;

import java.util.List;

/**
 * Fertig angeordnete Zeichnung in Millimetern, Ursprung oben links, y nach unten.
 *
 * @param primitives   Linien und Kreise
 * @param faces        gefärbte Felder (leer bei reiner Liniengrafik)
 * @param zoneCenters  Mittelpunkte der Farbzonen
 * @param zoneRadiusMm Radius der Farbzonen
 * @param area         Musterfläche bei nahtlosen Rändern; außerhalb bleibt das Papier frei. {@code null}: ganze Seite
 */
public record Scene(List<Primitive> primitives, double widthMm, double heightMm,
                   List<Face> faces, List<Vec2> zoneCenters, double zoneRadiusMm, Rect area) {

    public Scene(List<Primitive> primitives, double widthMm, double heightMm,
                 List<Face> faces, List<Vec2> zoneCenters, double zoneRadiusMm) {
        this(primitives, widthMm, heightMm, faces, zoneCenters, zoneRadiusMm, null);
    }

    public Scene(List<Primitive> primitives, double widthMm, double heightMm) {
        this(primitives, widthMm, heightMm, List.of(), List.of(), 0, null);
    }

    /** Fläche, auf der Muster liegt: {@link #area} oder die ganze Seite. */
    public Rect patternArea() {
        return area != null ? area : new Rect(0, 0, widthMm, heightMm);
    }
}
