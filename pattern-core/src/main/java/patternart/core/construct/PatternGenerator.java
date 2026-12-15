package patternart.core.construct;

import patternart.core.io.Variant;
import patternart.core.model.Motif;

/** Erzeugt aus den Parametern einer Variante das Motiv einer Kachel. */
public interface PatternGenerator {

    /** Kennung, wie sie in der Varianten-JSON steht. */
    String id();

    Motif build(Variant variant);
}
