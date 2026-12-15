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
        Style style = look.style();
        boolean filled = look.mode() != RenderMode.LINIEN && look.palette() != null;
        Palette pal = look.palette();
        canvas.clear(Colors.parse(filled ? pal.ground() : style.background()));

        if (filled) {
            for (Face f : scene.faces()) {
                canvas.fillPolygon(xy(f.polygon().vertices(), false, pxPerMm, offsetX, offsetY), faceColor(f, scene, pal));
            }
        }

        LineRole[] construction = {LineRole.GRID, LineRole.CONSTRUCTION_CIRCLE, LineRole.AUXILIARY};
        for (LineRole role : construction) {
            drawRole(scene, style, role, canvas, pxPerMm, offsetX, offsetY, minStrokePx, null);
        }

        RoleStyle pattern = style.role(LineRole.PATTERN);
        if (!pattern.visible()) {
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
            if (look.band().interlace) {
                drawInterlace(lines, look.band(), pal, canvas, pxPerMm, offsetX, offsetY, band,
                        contour > 0 ? Math.max(contour, minStrokePx / 2) : 0);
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
                                      double pxPerMm, double ox, double oy, double band, double contour) {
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

        List<double[]> over = new ArrayList<>(), overContour = new ArrayList<>(), overShadow = new ArrayList<>(),
                under = new ArrayList<>();
        // Kontur des oberen Stücks etwas kürzer: sonst bleibt an den Stückenden eine feine Naht im Band sichtbar
        double trim = 1.5 / pxPerMm;
        for (Interlace.Crossing c : res.crossings()) {
            double sin = Math.max(0.25, c.sinAngle());
            double half = Math.min(total * 3, (total / 2) / sin + total * 0.2) / pxPerMm;
            Interlace.Strand os = res.strands().get(c.overStrand()), us = res.strands().get(c.underStrand());
            over.add(xy(os.piece(c.overPos() - half, c.overPos() + half), false, pxPerMm, ox, oy));
            overContour.add(xy(os.piece(c.overPos() - half + trim, c.overPos() + half - trim), false, pxPerMm, ox, oy));
            double ext = 0.6 * total / pxPerMm;
            // Schattenstück länger als das sichtbare Stück, damit der Schatten nicht stumpf am Stückende abbricht
            overShadow.add(xy(os.piece(c.overPos() - half - ext, c.overPos() + half + ext), false, pxPerMm, ox, oy));
            double[] ur = us.straightRange(c.underPos(), half + ext, half + ext, Math.toRadians(30));
            under.add(xy(us.piece(ur[0], ur[1]), false, pxPerMm, ox, oy));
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
        if (contour > 0) {
            canvas.stroke(Colors.parse(pal.contour()), total, null, true);
            for (double[] xy : overContour) {
                canvas.polyline(xy, false);
            }
        }
        canvas.stroke(Colors.parse(pal.band()), band, null, true);
        for (double[] xy : over) {
            canvas.polyline(xy, false);
        }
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
