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

    public static List<Segment> starLines(Polygon p, double thetaF, double thetaB, double offset) {
        return HankinConstruction.starLines(p, thetaF, thetaB, offset);
    }

    public static List<Segment> rosetteLines(Polygon p, double theta, double size) {
        return HankinConstruction.rosetteLines(p, theta, theta, 0, size);
    }
}
