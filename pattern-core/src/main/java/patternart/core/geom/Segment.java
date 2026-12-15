package patternart.core.geom;

/** Strecke zwischen zwei Punkten. */
public record Segment(Vec2 a, Vec2 b) {

    public double length() { return a.distance(b); }

    public Vec2 direction() { return b.sub(a); }

    public Vec2 midpoint() { return a.lerp(b, 0.5); }

    public Segment reversed() { return new Segment(b, a); }
}
