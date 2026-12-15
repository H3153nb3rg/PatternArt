package patternart.core.geom;

/** Achsenparalleles Rechteck. */
public record Rect(double minX, double minY, double maxX, double maxY) {

    public double width() { return maxX - minX; }

    public double height() { return maxY - minY; }

    public boolean contains(Vec2 p, double eps) {
        return p.x() >= minX - eps && p.x() <= maxX + eps && p.y() >= minY - eps && p.y() <= maxY + eps;
    }

    public boolean intersectsCircle(Circle c) {
        double cx = Math.max(minX, Math.min(c.center().x(), maxX));
        double cy = Math.max(minY, Math.min(c.center().y(), maxY));
        return c.center().distance(new Vec2(cx, cy)) <= c.radius();
    }
}
