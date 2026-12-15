package patternart.core.model;

import patternart.core.geom.Polygon;

/** Gefärbtes Feld auf der Seite (Millimeter). */
public record Face(Polygon polygon, int colorIndex) {
}
