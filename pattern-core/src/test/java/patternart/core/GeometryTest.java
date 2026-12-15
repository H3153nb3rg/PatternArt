package patternart.core;

import org.junit.jupiter.api.Test;
import patternart.core.geom.Affine;
import patternart.core.geom.Circle;
import patternart.core.geom.Geometry;
import patternart.core.geom.Rect;
import patternart.core.geom.Segment;
import patternart.core.geom.Vec2;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GeometryTest {

    private static final double EPS = 1e-9;

    @Test
    void lineIntersection() {
        Vec2 p = Geometry.intersectLines(new Vec2(0, 0), new Vec2(2, 2), new Vec2(0, 2), new Vec2(2, 0)).orElseThrow();
        assertTrue(p.approx(new Vec2(1, 1), EPS));
    }

    @Test
    void parallelLinesHaveNoIntersection() {
        assertTrue(Geometry.intersectLines(new Vec2(0, 0), new Vec2(1, 0), new Vec2(0, 1), new Vec2(1, 1)).isEmpty());
    }

    @Test
    void lineCircleIntersection() {
        List<Vec2> pts = Geometry.intersectLineCircle(new Vec2(-5, 0), new Vec2(5, 0), new Circle(Vec2.ZERO, 2));
        assertEquals(2, pts.size());
        assertTrue(pts.get(0).approx(new Vec2(-2, 0), EPS));
        assertTrue(pts.get(1).approx(new Vec2(2, 0), EPS));
        assertEquals(1, Geometry.intersectLineCircle(new Vec2(-5, 2), new Vec2(5, 2), new Circle(Vec2.ZERO, 2)).size());
        assertTrue(Geometry.intersectLineCircle(new Vec2(-5, 3), new Vec2(5, 3), new Circle(Vec2.ZERO, 2)).isEmpty());
    }

    @Test
    void circleCircleIntersection() {
        // Klassische Zirkelkonstruktion: zwei gleiche Kreise durch den Mittelpunkt des anderen.
        List<Vec2> pts = Geometry.intersectCircles(new Circle(Vec2.ZERO, 1), new Circle(new Vec2(1, 0), 1));
        assertEquals(2, pts.size());
        double h = Math.sqrt(3) / 2;
        assertTrue(pts.stream().anyMatch(p -> p.approx(new Vec2(0.5, h), EPS)));
        assertTrue(pts.stream().anyMatch(p -> p.approx(new Vec2(0.5, -h), EPS)));
    }

    @Test
    void clipSegmentToRect() {
        Rect r = new Rect(0, 0, 10, 10);
        Segment s = Geometry.clipSegment(new Segment(new Vec2(-5, 5), new Vec2(15, 5)), r).orElseThrow();
        assertTrue(s.a().approx(new Vec2(0, 5), EPS));
        assertTrue(s.b().approx(new Vec2(10, 5), EPS));
        assertTrue(Geometry.clipSegment(new Segment(new Vec2(-5, -5), new Vec2(-1, -1)), r).isEmpty());
        Segment inside = new Segment(new Vec2(2, 2), new Vec2(3, 4));
        assertEquals(inside, Geometry.clipSegment(inside, r).orElseThrow());
    }

    @Test
    void clipInfiniteLine() {
        Segment s = Geometry.clipLine(new Vec2(4, 4), new Vec2(5, 5), new Rect(0, 0, 10, 10)).orElseThrow();
        assertTrue(s.a().approx(new Vec2(0, 0), EPS));
        assertTrue(s.b().approx(new Vec2(10, 10), EPS));
    }

    @Test
    void affineComposition() {
        Affine t = Affine.rotate(Math.PI / 2).then(Affine.translate(1, 0));
        assertTrue(t.apply(new Vec2(1, 0)).approx(new Vec2(1, 1), EPS));
        Affine m = Affine.reflect(Math.PI / 4);
        assertTrue(m.apply(new Vec2(1, 0)).approx(new Vec2(0, 1), EPS));
        assertEquals(3, Affine.scale(3).then(Affine.rotate(0.3)).scaleFactor(), EPS);
    }
}
