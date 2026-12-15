package patternart.core.construct;

import patternart.core.geom.Polygon;
import patternart.core.geom.Segment;

import java.util.List;

/** Testzugang zur paketinternen Linienberechnung. */
public final class HankinAccess {

    private HankinAccess() {
    }

    public static List<Segment> starLines(Polygon p, double theta, double offset) {
        return HankinConstruction.starLines(p, theta, offset);
    }
}
