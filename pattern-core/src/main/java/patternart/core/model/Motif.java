package patternart.core.model;

import patternart.core.geom.Vec2;

import java.util.List;

/**
 * Das Motiv einer Kachel in Kachelkoordinaten, mit dem Gitter, über das es wiederholt wird.
 *
 * @param steps    Konstruktionsschritte in Zeichenreihenfolge
 * @param latticeA erster Gittervektor
 * @param latticeB zweiter Gittervektor
 */
public record Motif(List<ConstructionStep> steps, Vec2 latticeA, Vec2 latticeB) {

    public List<Primitive> primitives() {
        return steps.stream().flatMap(s -> s.primitives().stream()).toList();
    }
}
