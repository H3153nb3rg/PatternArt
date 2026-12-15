package patternart.core.geom;

/** Unveränderlicher 2D-Vektor bzw. Punkt. */
public record Vec2(double x, double y) {

    public static final Vec2 ZERO = new Vec2(0, 0);

    /** Punkt auf einem Kreis um den Ursprung, Winkel in Radiant. */
    public static Vec2 polar(double radius, double angle) {
        return new Vec2(radius * Math.cos(angle), radius * Math.sin(angle));
    }

    public Vec2 add(Vec2 o) { return new Vec2(x + o.x, y + o.y); }

    public Vec2 sub(Vec2 o) { return new Vec2(x - o.x, y - o.y); }

    public Vec2 mul(double f) { return new Vec2(x * f, y * f); }

    public double dot(Vec2 o) { return x * o.x + y * o.y; }

    /** z-Komponente des Kreuzprodukts. */
    public double cross(Vec2 o) { return x * o.y - y * o.x; }

    public double length() { return Math.hypot(x, y); }

    public double distance(Vec2 o) { return Math.hypot(x - o.x, y - o.y); }

    public Vec2 normalize() {
        double l = length();
        return l == 0 ? this : new Vec2(x / l, y / l);
    }

    public Vec2 lerp(Vec2 o, double t) { return new Vec2(x + (o.x - x) * t, y + (o.y - y) * t); }

    public boolean approx(Vec2 o, double eps) { return Math.abs(x - o.x) <= eps && Math.abs(y - o.y) <= eps; }
}
