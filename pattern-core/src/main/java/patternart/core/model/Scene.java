package patternart.core.model;

import patternart.core.geom.Vec2;

import java.util.List;

/**
 * Fertig angeordnete Zeichnung in Millimetern, Ursprung oben links, y nach unten.
 *
 * @param primitives   Linien und Kreise
 * @param faces        gefärbte Felder (leer bei reiner Liniengrafik)
 * @param zoneCenters  Mittelpunkte der Farbzonen
 * @param zoneRadiusMm Radius der Farbzonen
 */
public record Scene(List<Primitive> primitives, double widthMm, double heightMm,
                   List<Face> faces, List<Vec2> zoneCenters, double zoneRadiusMm) {

    public Scene(List<Primitive> primitives, double widthMm, double heightMm) {
        this(primitives, widthMm, heightMm, List.of(), List.of(), 0);
    }
}
