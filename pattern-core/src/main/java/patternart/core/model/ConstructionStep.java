package patternart.core.model;

import java.util.List;

/**
 * Ein Schritt der Konstruktion, z. B. "Kreisteilung in 8 Teile".
 * Die Reihenfolge der Schritte ist die Zeichenreihenfolge und dient später auch dem Konstruktionsvideo.
 */
public record ConstructionStep(String description, List<Primitive> primitives) {
}
