package patternart.core.geom;

/**
 * Affine Abbildung x' = a*x + c*y + e, y' = b*x + d*y + f.
 * Für Kreise werden nur Ähnlichkeitsabbildungen (Drehung, Spiegelung, gleichmäßige Skalierung, Verschiebung) unterstützt.
 */
public record Affine(double a, double b, double c, double d, double e, double f) {

    public static final Affine IDENTITY = new Affine(1, 0, 0, 1, 0, 0);

    public static Affine translate(double tx, double ty) { return new Affine(1, 0, 0, 1, tx, ty); }

    public static Affine scale(double s) { return new Affine(s, 0, 0, s, 0, 0); }

    public static Affine rotate(double angle) {
        double cos = Math.cos(angle), sin = Math.sin(angle);
        return new Affine(cos, sin, -sin, cos, 0, 0);
    }

    /** Spiegelung an der Geraden durch den Ursprung mit dem Winkel {@code angle}. */
    public static Affine reflect(double angle) {
        double cos = Math.cos(2 * angle), sin = Math.sin(2 * angle);
        return new Affine(cos, sin, sin, -cos, 0, 0);
    }

    /** Erst {@code this}, dann {@code next}. */
    public Affine then(Affine next) {
        return new Affine(
                next.a * a + next.c * b,
                next.b * a + next.d * b,
                next.a * c + next.c * d,
                next.b * c + next.d * d,
                next.a * e + next.c * f + next.e,
                next.b * e + next.d * f + next.f);
    }

    public Vec2 apply(Vec2 p) {
        return new Vec2(a * p.x() + c * p.y() + e, b * p.x() + d * p.y() + f);
    }

    public Segment apply(Segment s) { return new Segment(apply(s.a()), apply(s.b())); }

    public Circle apply(Circle circle) { return new Circle(apply(circle.center()), circle.radius() * scaleFactor()); }

    /** Längenfaktor einer Ähnlichkeitsabbildung. */
    public double scaleFactor() { return Math.sqrt(Math.abs(a * d - b * c)); }
}
