package patternart.core.plot;

import patternart.core.fill.RenderMode;
import patternart.core.geom.Polylines;
import patternart.core.geom.Polylines.Polyline;
import patternart.core.geom.Segment;
import patternart.core.geom.Vec2;
import patternart.core.model.LineRole;
import patternart.core.model.Primitive;
import patternart.core.model.Scene;
import patternart.core.fill.BrickSettings;
import patternart.core.render.Appearance;
import patternart.core.render.Bricks;
import patternart.core.render.RoleStyle;

import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Einfarbige Vektorgrafik für den Stiftplotter.
 * <p>
 * Jede sichtbare Linienrolle wird eine eigene Ebene (Inkscape-Ebenen), damit sie mit einem anderen Stift oder gar
 * nicht geplottet werden kann. Bänder werden als ihre Umrisslinien ausgegeben, beim Flechtband mit Unterbrechung
 * am unteren Band. Felder und Schatten gibt es nicht. Gestrichelte Linien werden in echte Striche zerlegt, Kreise in
 * feine Vielecke, damit jede Plottersoftware sie gleich versteht.
 */
public final class SvgPlot {

    private static final double DASH_MM = 1.6;
    private static final double GAP_MM = 1.0;
    /** größte Abweichung der Kreis-Vielecke vom Kreis in mm */
    private static final double CIRCLE_TOL_MM = 0.01;

    /** Eine Ebene mit ihren Linienzügen in Plotreihenfolge. */
    public record Layer(String name, List<Polyline> paths) {
    }

    /**
     * @param layers      Ebenen in Plotreihenfolge
     * @param drawMm      Strecke mit gesenktem Stift
     * @param travelMm    Leerfahrt
     */
    public record Plot(double widthMm, double heightMm, List<Layer> layers, double drawMm, double travelMm) {

        public int pathCount() {
            return layers.stream().mapToInt(l -> l.paths().size()).sum();
        }
    }

    private SvgPlot() {
    }

    public static Plot build(Scene scene, Appearance look) {
        List<Layer> layers = new ArrayList<>();
        Vec2 cur = Vec2.ZERO;
        double draw = 0, travel = 0;
        LineRole[] roles = {null, LineRole.GRID, LineRole.CONSTRUCTION_CIRCLE, LineRole.AUXILIARY, LineRole.PATTERN};
        int no = 1;
        boolean bannai = look.bricks() && look.brick().is("bannai");
        for (LineRole role : roles) {
            if (role == null && !look.bricks()) {
                continue;
            }
            List<Segment> segs = role == null ? masonry(scene, look)
                    : role == LineRole.PATTERN && bannai ? List.of() : segments(scene, look, role);
            if (segs.isEmpty()) {
                continue;
            }
            List<Polyline> paths = PlotPaths.order(PlotPaths.prepare(segs, scene.widthMm(), scene.heightMm()), cur);
            if (paths.isEmpty()) {
                continue;
            }
            draw += PlotPaths.drawLength(paths);
            travel += PlotPaths.travelLength(paths, cur);
            cur = PlotPaths.end(paths, cur);
            String name = role == null ? (bannai ? "Glasierte Ziegel" : "Mauerwerk")
                    : role == LineRole.PATTERN && bands(look) ? "Bänder" : role.label();
            layers.add(new Layer(no++ + " " + name, paths));
        }
        return new Plot(scene.widthMm(), scene.heightMm(), layers, draw, travel);
    }

    /**
     * Mauerwerk für den Plotter. Banna'i: Umriss jedes glasierten Ziegels, denn das Muster besteht nur aus ihnen.
     * Sonst die Fugen als einzelne Linien, unter Bändern ausgespart.
     */
    private static List<Segment> masonry(Scene scene, Appearance look) {
        BrickSettings bs = look.brick();
        List<Segment> out = new ArrayList<>();
        if (bs.is("bannai")) {
            Bricks.Colorer colorer = new Bricks.Colorer(scene, look);
            for (Bricks.Brick b : Bricks.layout(scene.widthMm(), scene.heightMm(), bs)) {
                if (colorer.glazed(b)) {
                    Vec2 p0 = new Vec2(b.x0(), b.y0()), p1 = new Vec2(b.x1(), b.y0());
                    Vec2 p2 = new Vec2(b.x1(), b.y1()), p3 = new Vec2(b.x0(), b.y1());
                    out.add(new Segment(p0, p1));
                    out.add(new Segment(p1, p2));
                    out.add(new Segment(p2, p3));
                    out.add(new Segment(p3, p0));
                }
            }
            return out;
        }
        double w = scene.widthMm(), h = scene.heightMm();
        double l = Math.max(1, bs.lengthMm), lh = Math.max(0.5, bs.heightMm);
        int rows = (int) Math.ceil(h / lh);
        for (int r = 0; r < rows; r++) {
            double y0 = r * lh, y1 = Math.min(h, (r + 1) * lh);
            if (r > 0) {
                out.add(new Segment(new Vec2(0, y0), new Vec2(w, y0)));
            }
            double off = Bricks.offset(bs, r) % l;
            for (double x = off > 1e-9 ? off : l; x < w - 1e-9; x += l) {
                out.add(new Segment(new Vec2(x, y0), new Vec2(x, y1)));
            }
        }
        if (bands(look)) {
            List<Segment> center = new ArrayList<>();
            for (Primitive p : scene.primitives()) {
                if (p.role() == LineRole.PATTERN && p instanceof Primitive.Line ln) {
                    center.add(ln.segment());
                }
            }
            out = BandOutline.outside(out, Polylines.chain(center, 1e-4), look.band().widthMm);
        }
        return out;
    }

    private static boolean bands(Appearance look) {
        return look.mode() == RenderMode.MISCHUNG && look.band() != null && look.palette() != null
                && look.band().widthMm > 0;
    }

    private static List<Segment> segments(Scene scene, Appearance look, LineRole role) {
        RoleStyle rs = look.style().role(role);
        boolean filled = look.mode() != RenderMode.LINIEN && look.palette() != null;
        // Bei Flächengrafiken sind die Musterlinien die Feldgrenzen und werden immer geplottet
        boolean visible = rs.visible() || (role == LineRole.PATTERN && filled);
        if (!visible) {
            return List.of();
        }
        if (role == LineRole.PATTERN && bands(look)) {
            List<Segment> center = new ArrayList<>();
            List<Segment> rest = new ArrayList<>();
            for (Primitive p : scene.primitives()) {
                if (p.role() == role) {
                    if (p instanceof Primitive.Line l) {
                        center.add(l.segment());
                    } else if (p instanceof Primitive.Ring r) {
                        rest.addAll(circle(r.circle().center(), r.circle().radius()));
                    }
                }
            }
            List<Polyline> lines = Polylines.chain(center, 1e-4);
            List<Segment> out = new ArrayList<>(BandOutline.outline(lines, look.band().widthMm, look.band().interlace));
            out.addAll(rest);
            return out;
        }
        List<Segment> out = new ArrayList<>();
        for (Primitive p : scene.primitives()) {
            if (p.role() != role) {
                continue;
            }
            List<Segment> segs = p instanceof Primitive.Line l ? List.of(l.segment())
                    : p instanceof Primitive.Ring r ? circle(r.circle().center(), r.circle().radius()) : List.of();
            if (rs.dashed() && !(role == LineRole.PATTERN && filled)) {
                out.addAll(dashes(segs));
            } else {
                out.addAll(segs);
            }
        }
        return out;
    }

    static List<Segment> circle(Vec2 c, double r) {
        int n = 24;
        if (r > CIRCLE_TOL_MM) {
            n = Math.max(24, (int) Math.ceil(Math.PI / Math.acos(1 - CIRCLE_TOL_MM / r)));
        }
        List<Segment> out = new ArrayList<>();
        Vec2 prev = c.add(new Vec2(r, 0));
        for (int i = 1; i <= n; i++) {
            Vec2 p = i == n ? c.add(new Vec2(r, 0)) : c.add(Vec2.polar(r, 2 * Math.PI * i / n));
            out.add(new Segment(prev, p));
            prev = p;
        }
        return out;
    }

    /** Strichelung wie in der Vorschau, durchlaufend über die Strecken einer Linie. */
    static List<Segment> dashes(List<Segment> segs) {
        List<Segment> out = new ArrayList<>();
        boolean on = true;
        double left = DASH_MM;
        for (Segment s : segs) {
            double len = s.length();
            double t = 0;
            while (len - t > 1e-9) {
                double e = Math.min(len, t + left);
                if (on && e - t > 1e-6) {
                    out.add(new Segment(s.a().lerp(s.b(), t / len), s.a().lerp(s.b(), e / len)));
                }
                left -= e - t;
                t = e;
                if (left <= 1e-9) {
                    on = !on;
                    left = on ? DASH_MM : GAP_MM;
                }
            }
        }
        return out;
    }

    /** Schreibt die Ebenen als SVG in Millimetern. */
    public static void write(Plot plot, String title, double penMm, Writer w) throws IOException {
        w.write("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        w.write("<svg xmlns=\"http://www.w3.org/2000/svg\" "
                + "xmlns:inkscape=\"http://www.inkscape.org/namespaces/inkscape\" "
                + "width=\"" + num(plot.widthMm()) + "mm\" height=\"" + num(plot.heightMm()) + "mm\" "
                + "viewBox=\"0 0 " + num(plot.widthMm()) + " " + num(plot.heightMm()) + "\">\n");
        w.write("  <title>" + escape(title) + "</title>\n");
        int id = 1;
        for (Layer layer : plot.layers()) {
            w.write("  <g id=\"ebene" + id++ + "\" inkscape:groupmode=\"layer\" inkscape:label=\"" + escape(layer.name())
                    + "\" fill=\"none\" stroke=\"#000000\" stroke-width=\"" + num(penMm)
                    + "\" stroke-linecap=\"round\" stroke-linejoin=\"round\">\n");
            for (Polyline p : layer.paths()) {
                StringBuilder d = new StringBuilder("    <path d=\"M");
                List<Vec2> pts = p.points();
                for (int i = 0; i < pts.size(); i++) {
                    if (i == 1) {
                        d.append(" L");
                    }
                    d.append(' ').append(num(pts.get(i).x())).append(' ').append(num(pts.get(i).y()));
                }
                if (p.closed()) {
                    d.append(" Z");
                }
                d.append("\"/>\n");
                w.write(d.toString());
            }
            w.write("  </g>\n");
        }
        w.write("</svg>\n");
    }

    static String num(double v) {
        String s = String.format(Locale.ROOT, "%.3f", v);
        if (s.contains(".")) {
            s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
        }
        return s.equals("-0") ? "0" : s;
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
