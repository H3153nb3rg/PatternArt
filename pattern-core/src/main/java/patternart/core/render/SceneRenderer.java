package patternart.core.render;

import patternart.core.color.Palette;
import patternart.core.fill.BandSettings;
import patternart.core.fill.Interlace;
import patternart.core.fill.RenderMode;
import patternart.core.geom.Polylines;
import patternart.core.geom.Segment;
import patternart.core.geom.Vec2;
import patternart.core.model.Face;
import patternart.core.model.LineRole;
import patternart.core.model.Primitive;
import patternart.core.model.Scene;

import java.util.ArrayList;
import java.util.List;

/**
 * Zeichnet eine Szene: Grund, gefärbte Felder, Konstruktionslinien, dann Musterlinien oder Bänder.
 */
public final class SceneRenderer {

    private static final double DASH_MM = 1.6;
    private static final double GAP_MM = 1.0;

    private SceneRenderer() {
    }

    /** Reine Liniengrafik. */
    public static void render(Scene scene, Style style, Canvas canvas, double pxPerMm,
                              double offsetX, double offsetY, double minStrokePx) {
        render(scene, Appearance.lines(style), canvas, pxPerMm, offsetX, offsetY, minStrokePx);
    }

    /**
     * @param pxPerMm     Pixel je Millimeter
     * @param offsetX     Verschiebung in Pixeln
     * @param offsetY     Verschiebung in Pixeln
     * @param minStrokePx kleinste Strichstärke in Pixeln, damit feine Linien in der Vorschau sichtbar bleiben
     */
    public static void render(Scene scene, Appearance look, Canvas canvas, double pxPerMm,
                              double offsetX, double offsetY, double minStrokePx) {
        renderContent(scene, look, canvas, pxPerMm, offsetX, offsetY, minStrokePx);
        if (scene.area() != null) {
            paper(scene, canvas, pxPerMm, offsetX, offsetY);
        }
    }

    /** Papierweiß um die Musterfläche bei nahtlosen Rändern: deckt alles ab, was über die Fläche hinausragt. */
    private static void paper(Scene scene, Canvas canvas, double pxPerMm, double offsetX, double offsetY) {
        double w = scene.widthMm(), h = scene.heightMm();
        var r = scene.area();
        double[][] strips = {
                {0, 0, w, r.minY()}, {0, r.maxY(), w, h}, {0, r.minY(), r.minX(), r.maxY()}, {r.maxX(), r.minY(), w, r.maxY()}};
        for (double[] s : strips) {
            if (s[2] - s[0] > 1e-6 && s[3] - s[1] > 1e-6) {
                double x0 = offsetX + s[0] * pxPerMm, y0 = offsetY + s[1] * pxPerMm;
                double x1 = offsetX + s[2] * pxPerMm, y1 = offsetY + s[3] * pxPerMm;
                canvas.fillPolygon(new double[]{x0, y0, x1, y0, x1, y1, x0, y1}, PAPER);
            }
        }
    }

    /** Farbe des freien Randes: unbedrucktes Papier. */
    public static final int PAPER = 0xFFFFFFFF;

    private static void renderContent(Scene scene, Appearance look, Canvas canvas, double pxPerMm,
                                      double offsetX, double offsetY, double minStrokePx) {
        Style style = look.style();
        boolean filled = look.mode() != RenderMode.LINIEN && look.palette() != null;
        Palette pal = look.palette();
        boolean bricks = look.bricks();
        if (bricks) {
            // Mauerwerk statt Grund und Feldern: jeder Ziegel trägt die Farbe der Stelle, an der er liegt
            canvas.clear(Colors.parse(look.brick().jointColor));
            Bricks.Colorer colorer = new Bricks.Colorer(scene, look);
            for (Bricks.Brick b : Bricks.layout(scene.widthMm(), scene.heightMm(), look.brick())) {
                double x0 = offsetX + b.x0() * pxPerMm, y0 = offsetY + b.y0() * pxPerMm;
                double x1 = offsetX + b.x1() * pxPerMm, y1 = offsetY + b.y1() * pxPerMm;
                canvas.fillPolygon(new double[]{x0, y0, x1, y0, x1, y1, x0, y1}, colorer.color(b));
            }
        } else {
            canvas.clear(Colors.parse(filled ? pal.ground() : style.background()));
        }

        if (filled && !bricks) {
            for (Face f : scene.faces()) {
                canvas.fillPolygon(xy(f.polygon().vertices(), false, pxPerMm, offsetX, offsetY), faceColor(f, scene, pal));
            }
        }

        LineRole[] construction = {LineRole.GRID, LineRole.CONSTRUCTION_CIRCLE, LineRole.AUXILIARY};
        for (LineRole role : construction) {
            drawRole(scene, style, role, canvas, pxPerMm, offsetX, offsetY, minStrokePx, null);
        }

        RoleStyle pattern = style.role(LineRole.PATTERN);
        if (!pattern.visible() || (bricks && look.brick().is("bannai"))) {
            // Banna'i: das Muster steckt schon in den Ziegeln
            return;
        }

        if (look.mode() == RenderMode.MISCHUNG && look.band() != null) {
            List<Segment> segs = new ArrayList<>();
            for (Primitive p : scene.primitives()) {
                if (p.role() == LineRole.PATTERN && p instanceof Primitive.Line l) {
                    segs.add(l.segment());
                }
            }
            List<Polylines.Polyline> lines = Polylines.chain(segs, 1e-4);
            double band = Math.max(minStrokePx, look.band().widthMm * pxPerMm);
            double contour = look.band().contourMm * pxPerMm;
            Runnable joints = bricks && look.brick().is("ziegel") && look.brick().bandJoints
                    ? () -> drawBandJoints(lines, look, canvas, pxPerMm, offsetX, offsetY, band)
                    : () -> { };
            if (look.band().interlace) {
                drawInterlace(lines, look.band(), pal, canvas, pxPerMm, offsetX, offsetY, band,
                        contour > 0 ? Math.max(contour, minStrokePx / 2) : 0, joints);
                return;
            }
            if (contour > 0) {
                canvas.stroke(Colors.parse(pal.contour()), band + 2 * Math.max(contour, minStrokePx / 2), null, true);
                for (Polylines.Polyline pl : lines) {
                    canvas.polyline(xy(pl.points(), false, pxPerMm, offsetX, offsetY), pl.closed());
                }
            }
            canvas.stroke(Colors.parse(pal.band()), band, null, true);
            for (Polylines.Polyline pl : lines) {
                canvas.polyline(xy(pl.points(), false, pxPerMm, offsetX, offsetY), pl.closed());
            }
            joints.run();
        } else {
            Integer color = filled ? Colors.parse(pal.contour(), pattern.opacity()) : null;
            drawRole(scene, style, LineRole.PATTERN, canvas, pxPerMm, offsetX, offsetY, minStrokePx, color);
        }
    }

    /**
     * Flechtband: Schatten aller Bänder auf die Felder, dann alle Bänder, dann an jeder Kreuzung das obere Band
     * als kurzes Stück noch einmal darüber, mit seinem Schatten auf dem unteren Band.
     */
    private static void drawInterlace(List<Polylines.Polyline> lines, BandSettings bs, Palette pal, Canvas canvas,
                                      double pxPerMm, double ox, double oy, double band, double contour,
                                      Runnable joints) {
        Interlace.Result res = Interlace.compute(lines, 1e-4);
        double total = band + 2 * contour;
        boolean shadow = bs.shadow && bs.shadowOpacity > 0;
        int shadowColor = Colors.parse("#000000", Math.max(0, Math.min(1, bs.shadowOpacity)));
        double d = bs.shadowMm * pxPerMm, blur = bs.shadowBlurMm * pxPerMm;
        List<double[]> all = new ArrayList<>();
        List<Boolean> closed = new ArrayList<>();
        for (Polylines.Polyline pl : lines) {
            if (pl.points().size() >= 2) {
                all.add(xy(pl.points(), false, pxPerMm, ox, oy));
                closed.add(pl.closed());
            }
        }
        if (shadow) {
            if (canvas.supportsMask()) {
                canvas.beginMask();
                canvas.stroke(0xffffffff, total, null, true);
                for (int i = 0; i < all.size(); i++) {
                    canvas.polyline(all.get(i), closed.get(i));
                }
                canvas.endMask(shadowColor, blur, d, d, null, null, 0);
            } else {
                canvas.stroke(shadowColor, total, null, true);
                for (int i = 0; i < all.size(); i++) {
                    canvas.polyline(shift(all.get(i), d), closed.get(i));
                }
            }
        }
        drawBands(all, closed, pal, canvas, band, contour);
        joints.run();

        List<double[]> over = new ArrayList<>(), overShadow = new ArrayList<>(), under = new ArrayList<>(),
                crossClip = new ArrayList<>();
        for (Interlace.Crossing c : res.crossings()) {
            double sin = Math.max(0.12, c.sinAngle());
            // Länge, über die sich die Bänder überdecken, mit etwas Zugabe; bei flachen Kreuzungen lang, das obere
            // Stück wird ja auf das untere Band zugeschnitten
            // Die Überdeckung zweier Bänder ist ein Parallelogramm; seine Ecken liegen entlang eines Bandes
            // (total/2)·(1 + cos)/sin von der Kreuzung entfernt
            double reach = (total / 2) * (1 + Math.sqrt(1 - sin * sin)) / sin;
            double half = Math.min(total * 8, reach + total * 0.2) / pxPerMm;
            // Zuschnitt nur so lang wie die Überdeckung selbst, damit kein drittes Band in der Nähe mitgetroffen wird
            double clipHalf = Math.min(total * 8, reach + 2) / pxPerMm;
            Interlace.Strand os = res.strands().get(c.overStrand()), us = res.strands().get(c.underStrand());
            double[] or = os.straightRange(c.overPos(), half, half, Math.toRadians(30));
            over.add(xy(os.piece(or[0], or[1]), false, pxPerMm, ox, oy));
            double ext = 0.6 * total / pxPerMm;
            // Schattenstück länger als das sichtbare Stück, damit der Schatten nicht stumpf am Stückende abbricht
            overShadow.add(xy(os.piece(c.overPos() - half - ext, c.overPos() + half + ext), false, pxPerMm, ox, oy));
            double[] ur = us.straightRange(c.underPos(), half + ext, half + ext, Math.toRadians(30));
            under.add(xy(us.piece(ur[0], ur[1]), false, pxPerMm, ox, oy));
            double[] cr = us.straightRange(c.underPos(), clipHalf, clipHalf, Math.toRadians(30));
            // Liegt die Kreuzung dicht an einer spitzen Ecke, verschmelzen dort die Bänder ohnehin; ein neu
            // gezeichnetes Stück endete dann mitten in der Fläche und hinterließe Kerben. Solche Kreuzungen bleiben,
            // wie die Bänder liegen.
            boolean nearCorner = cr[1] - cr[0] < 2 * clipHalf * 0.999 || or[1] - or[0] < 2 * half * 0.999;
            crossClip.add(nearCorner ? null : xy(us.piece(cr[0], cr[1]), false, pxPerMm, ox, oy));
        }
        if (shadow && canvas.supportsMask() && !over.isEmpty()) {
            canvas.beginMask();
            canvas.stroke(0xffffffff, total, null, true);
            for (double[] xy : overShadow) {
                canvas.polyline(xy, false);
            }
            // Der Schatten fällt nur aufs untere Band, nicht auf die Fortsetzung des oberen Bandes (enge Schleifen)
            canvas.endMask(shadowColor, blur, d, d, under, overShadow, total);
        }
        // Das obere Band nur dort neu zeichnen, wo es das untere Band überdeckt. Ohne diesen Zuschnitt legten sich
        // die Stückenden mit ihrer Kontur über benachbarte Bänder (dunkle Kerben an dichten Stellen).
        int contourColor = Colors.parse(pal.contour()), bandColor = Colors.parse(pal.band());
        // Erst das Band, dann nur die beiden Konturstreifen, beides auf das untere Band zugeschnitten. Würde die
        // Kontur als volle Breite unter dem Band gezeichnet, bliebe am geglätteten Rand des Zuschnitts eine feine
        // Konturlinie quer im Band stehen.
        for (int i = 0; i < over.size(); i++) {
            if (crossClip.get(i) == null) {
                continue;
            }
            boolean clipped = canvas.pushClip(crossClip.get(i), total);
            canvas.stroke(bandColor, band, null, true);
            canvas.polyline(over.get(i), false);
            if (contour > 0) {
                canvas.rails(over.get(i), total, band, contourColor);
            }
            if (clipped) {
                canvas.popClip();
            }
        }
    }

    /**
     * Querfugen über die Bänder: das Band wirkt wie aus geschnittenen Ziegeln gelegt. An Ecken wird keine Fuge
     * gesetzt, dort stoßen die Ziegel auf Gehrung.
     */
    private static void drawBandJoints(List<Polylines.Polyline> lines, Appearance look, Canvas canvas, double pxPerMm,
                                       double ox, double oy, double bandPx) {
        double bandMm = look.band().widthMm;
        double step = Math.max(bandMm * 1.6, look.brick().lengthMm / 2);
        double halfPx = bandPx / 2;
        canvas.stroke(Colors.parse(look.brick().jointColor), Math.max(0.5, look.brick().jointMm * pxPerMm * 0.6), null, true);
        for (Polylines.Polyline pl : lines) {
            List<Vec2> pts = new ArrayList<>(pl.points());
            if (pl.closed()) {
                pts.add(pts.get(0));
            }
            double carry = step / 2;
            for (int i = 0; i + 1 < pts.size(); i++) {
                Vec2 a = pts.get(i), b = pts.get(i + 1);
                double len = a.distance(b);
                if (len < 1e-9) {
                    continue;
                }
                Vec2 u = b.sub(a).mul(1 / len);
                Vec2 n = new Vec2(-u.y(), u.x());
                double s = carry;
                while (s < len) {
                    // Abstand zur nächsten Ecke: dort keine Fuge
                    boolean nearA = s < bandMm * 0.8 && i > 0 && turns(pts.get(i - 1), a, b);
                    boolean nearB = len - s < bandMm * 0.8 && i + 2 < pts.size() && turns(a, b, pts.get(i + 2));
                    if (!nearA && !nearB) {
                        Vec2 p = a.add(u.mul(s));
                        double px = ox + p.x() * pxPerMm, py = oy + p.y() * pxPerMm;
                        canvas.line(px + n.x() * halfPx, py + n.y() * halfPx, px - n.x() * halfPx, py - n.y() * halfPx);
                    }
                    s += step;
                }
                carry = s - len;
            }
        }
    }

    private static boolean turns(Vec2 a, Vec2 b, Vec2 c) {
        Vec2 u = b.sub(a), v = c.sub(b);
        double l = u.length() * v.length();
        return l > 1e-18 && u.dot(v) / l < Math.cos(Math.toRadians(8));
    }

    private static void drawBands(List<double[]> lines, List<Boolean> closed, Palette pal, Canvas canvas,
                                  double band, double contour) {
        if (contour > 0) {
            canvas.stroke(Colors.parse(pal.contour()), band + 2 * contour, null, true);
            for (int i = 0; i < lines.size(); i++) {
                canvas.polyline(lines.get(i), closed.get(i));
            }
        }
        canvas.stroke(Colors.parse(pal.band()), band, null, true);
        for (int i = 0; i < lines.size(); i++) {
            canvas.polyline(lines.get(i), closed.get(i));
        }
    }

    private static double[] shift(double[] xy, double d) {
        double[] out = xy.clone();
        for (int i = 0; i < out.length; i++) {
            out[i] += d;
        }
        return out;
    }

    private static void drawRole(Scene scene, Style style, LineRole role, Canvas canvas, double pxPerMm,
                                 double ox, double oy, double minStrokePx, Integer colorOverride) {
        RoleStyle rs = style.role(role);
        if (!rs.visible()) {
            return;
        }
        double[] dash = rs.dashed() ? new double[]{DASH_MM * pxPerMm, GAP_MM * pxPerMm} : null;
        int color = colorOverride != null ? colorOverride : Colors.parse(rs.color(), rs.opacity());
        canvas.stroke(color, Math.max(minStrokePx, rs.widthMm() * pxPerMm), dash);
        for (Primitive p : scene.primitives()) {
            if (p.role() != role) {
                continue;
            }
            if (p instanceof Primitive.Line l) {
                canvas.line(ox + l.segment().a().x() * pxPerMm, oy + l.segment().a().y() * pxPerMm,
                        ox + l.segment().b().x() * pxPerMm, oy + l.segment().b().y() * pxPerMm);
            } else if (p instanceof Primitive.Ring r) {
                canvas.circle(ox + r.circle().center().x() * pxPerMm, oy + r.circle().center().y() * pxPerMm,
                        r.circle().radius() * pxPerMm);
            }
        }
    }

    /** Feldfarbe, in Farbzonen weich zur Zonenfarbe übergeblendet. */
    static int faceColor(Face f, Scene scene, Palette pal) {
        String base = pal.field(f.colorIndex());
        if (scene.zoneCenters().isEmpty() || scene.zoneRadiusMm() <= 0) {
            return Colors.parse(base);
        }
        Vec2 c = f.polygon().centroid();
        double d = Double.MAX_VALUE;
        for (Vec2 z : scene.zoneCenters()) {
            d = Math.min(d, c.distance(z));
        }
        double r = scene.zoneRadiusMm();
        double t = d <= 0.55 * r ? 1 : d >= r ? 0 : 1 - (d - 0.55 * r) / (0.45 * r);
        return Colors.mix(base, pal.zoneField(f.colorIndex()), t);
    }

    private static double[] xy(List<Vec2> pts, boolean ignored, double s, double ox, double oy) {
        double[] out = new double[pts.size() * 2];
        for (int i = 0; i < pts.size(); i++) {
            out[2 * i] = ox + pts.get(i).x() * s;
            out[2 * i + 1] = oy + pts.get(i).y() * s;
        }
        return out;
    }
}
