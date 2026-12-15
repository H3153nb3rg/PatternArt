package patternart.core.model;

import patternart.core.geom.Affine;
import patternart.core.geom.Circle;
import patternart.core.geom.Segment;

/** Ein gezeichnetes Element mit seiner Rolle. */
public sealed interface Primitive permits Primitive.Line, Primitive.Ring {

    LineRole role();

    Primitive transform(Affine t);

    /** Gerade Linie. */
    record Line(Segment segment, LineRole role) implements Primitive {
        @Override
        public Primitive transform(Affine t) {
            return new Line(t.apply(segment), role);
        }
    }

    /** Vollkreis. */
    record Ring(Circle circle, LineRole role) implements Primitive {
        @Override
        public Primitive transform(Affine t) {
            return new Ring(t.apply(circle), role);
        }
    }
}
