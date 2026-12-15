package patternart.core.video;

import patternart.core.geom.Vec2;
import patternart.core.model.LineRole;
import patternart.core.model.Primitive;
import patternart.core.model.Scene;
import patternart.core.render.Canvas;
import patternart.core.render.Colors;
import patternart.core.render.RoleStyle;
import patternart.core.render.Style;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Ablauf des Zeichenprozesses: erst das Gitter, dann die Kreise, die Hilfsstrahlen und zuletzt die Musterlinien.
 * Innerhalb jedes Schritts wachsen die Linien von der Bildmitte nach außen. Am Ende wird die fertige Grafik
 * übergeblendet ({@link #finishAlpha}). Gitter, Kreise und Hilfslinien erscheinen immer in den Farben des
 * Konstruktionsstils, die Musterlinien in den Farben des gewählten Stils.
 *
 * <p>Die Zeit t läuft von 0 bis 1 über die Zeichendauer; das Standbild danach gehört nicht dazu.</p>
 */
public final class DrawingTimeline {

    private static final LineRole[] ORDER = {LineRole.GRID, LineRole.CONSTRUCTION_CIRCLE, LineRole.AUXILIARY, LineRole.PATTERN};

    /** Anteile an der Zeichendauer: leeres Blatt, je Rolle, Überblendung. */
    static final double START = 0.03;
    static final double FINISH = 0.15;
    private static final Map<LineRole, Double> WEIGHT = new EnumMap<>(Map.of(
            LineRole.GRID, 0.20, LineRole.CONSTRUCTION_CIRCLE, 0.15, LineRole.AUXILIARY, 0.20, LineRole.PATTERN, 0.27));

    /** Anteil der Phasendauer, den eine einzelne Linie zum Wachsen braucht. */
    private static final double DRAW_SHARE = 0.25;

    private static final double DASH_MM = 1.6;
    private static final double GAP_MM = 1.0;

    /** Ein Element mit seinem Zeitfenster [start, end] in Gesamtzeit. */
    public record Item(Primitive primitive, double start, double end) {

        public double progress(double t) {
            if (t <= start) {
                return 0;
            }
            if (t >= end) {
                return 1;
            }
            return (t - start) / (end - start);
        }
    }

    private static final Style CONSTRUCTION = Style.construction();

    private final List<Item> items;
    private final Style style;
    private final Viewport view;
    private final double finishStart;

    public DrawingTimeline(Scene scene, Style style, Viewport view) {
        this.style = style;
        this.view = view;
        double margin = 5;
        Vec2 c = view.center();
        Map<LineRole, List<Primitive>> byRole = new EnumMap<>(LineRole.class);
        for (Primitive p : scene.primitives()) {
            if (view.near(anchor(p), margin + extent(p))) {
                byRole.computeIfAbsent(p.role(), k -> new ArrayList<>()).add(p);
            }
        }
        double total = 0;
        for (LineRole r : ORDER) {
            if (byRole.containsKey(r)) {
                total += WEIGHT.get(r);
            }
        }
        double span = 1 - START - FINISH;
        double t = START;
        List<Item> out = new ArrayList<>();
        for (LineRole r : ORDER) {
            List<Primitive> list = byRole.get(r);
            if (list == null) {
                continue;
            }
            double dur = span * WEIGHT.get(r) / total;
            list.sort(Comparator.comparingDouble(p -> anchor(p).distance(c)));
            int n = list.size();
            double each = dur * DRAW_SHARE;
            for (int i = 0; i < n; i++) {
                double s = t + (n == 1 ? 0 : (dur - each) * i / (n - 1));
                out.add(new Item(list.get(i), s, s + each));
            }
            t += dur;
        }
        this.items = List.copyOf(out);
        this.finishStart = 1 - FINISH;
    }

    public List<Item> items() {
        return items;
    }

    /** Deckkraft der fertigen Grafik über der Konstruktion: 0 bis zum Beginn der Überblendung, dann bis 1. */
    public double finishAlpha(double t) {
        if (t <= finishStart) {
            return 0;
        }
        double x = Math.min(1, (t - finishStart) / FINISH);
        return x * x * (3 - 2 * x);
    }

    /** Zeichnet den Stand zum Zeitpunkt t (ohne Überblendung) auf hellem Papier. */
    public void draw(double t, Canvas canvas) {
        canvas.clear(Colors.parse(style.background()));
        double s = view.pxPerMm(), ox = view.offsetX(), oy = view.offsetY();
        LineRole current = null;
        for (Item it : items) {
            double p = it.progress(t);
            if (p <= 0) {
                continue;
            }
            Primitive prim = it.primitive();
            if (prim.role() != current) {
                current = prim.role();
                // Konstruktionslinien immer im Konstruktionsstil, damit sie auch bei ausgeblendeten Ebenen sichtbar sind
                RoleStyle rs = current == LineRole.PATTERN ? style.role(current) : CONSTRUCTION.role(current);
                double[] dash = rs.dashed() ? new double[]{DASH_MM * s, GAP_MM * s} : null;
                canvas.stroke(Colors.parse(rs.color(), rs.opacity()), Math.max(1.2, rs.widthMm() * s), dash);
            }
            if (prim instanceof Primitive.Line l) {
                Vec2 a = l.segment().a(), b = l.segment().b();
                Vec2 e = a.add(b.sub(a).mul(p));
                canvas.line(ox + a.x() * s, oy + a.y() * s, ox + e.x() * s, oy + e.y() * s);
            } else if (prim instanceof Primitive.Ring r) {
                double cx = ox + r.circle().center().x() * s, cy = oy + r.circle().center().y() * s;
                double rad = r.circle().radius() * s;
                if (p >= 1) {
                    canvas.circle(cx, cy, rad);
                } else {
                    int n = Math.max(2, (int) Math.ceil(96 * p));
                    double[] xy = new double[2 * (n + 1)];
                    for (int k = 0; k <= n; k++) {
                        double a = -Math.PI / 2 + 2 * Math.PI * p * k / n;
                        xy[2 * k] = cx + rad * Math.cos(a);
                        xy[2 * k + 1] = cy + rad * Math.sin(a);
                    }
                    canvas.polyline(xy, false);
                }
            }
        }
    }

    private static Vec2 anchor(Primitive p) {
        if (p instanceof Primitive.Line l) {
            return l.segment().a().add(l.segment().b()).mul(0.5);
        }
        return ((Primitive.Ring) p).circle().center();
    }

    private static double extent(Primitive p) {
        if (p instanceof Primitive.Line l) {
            return l.segment().length() / 2;
        }
        return ((Primitive.Ring) p).circle().radius();
    }
}
