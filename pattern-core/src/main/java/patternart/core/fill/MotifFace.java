package patternart.core.fill;

import patternart.core.geom.Polygon;

/**
 * Ein Feld des Musters in Motivkoordinaten.
 *
 * @param polygon    Umriss
 * @param shapeClass Formklasse: Felder gleicher Form (auch gespiegelt) haben dieselbe Klasse
 * @param colorIndex Index in die Feldfarben der Palette
 */
public record MotifFace(Polygon polygon, int shapeClass, int colorIndex) {
}
