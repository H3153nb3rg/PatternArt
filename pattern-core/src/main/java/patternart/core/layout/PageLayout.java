package patternart.core.layout;

import patternart.core.geom.Affine;
import patternart.core.fill.MotifFace;
import patternart.core.fill.ZoneSettings;
import patternart.core.geom.Geometry;
import patternart.core.geom.Polygon;
import patternart.core.geom.Rect;
import patternart.core.geom.Vec2;
import patternart.core.model.ConstructionStep;
import patternart.core.model.Face;
import patternart.core.model.Motif;
import patternart.core.model.Primitive;
import patternart.core.model.Scene;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Verteilt ein Motiv über die Seite.
 *
 * @param trimWidthMm  Breite des Endformats
 * @param trimHeightMm Höhe des Endformats
 * @param bleedMm      Beschnittzugabe je Seite
 * @param columns      Anzahl der Rapporte über die Breite des Endformats
 * @param seamless     Muster so skalieren, dass es links/rechts und oben/unten zusammenpasst; was dabei vom
 *                     Format übrig bleibt, wird ein freier Rand
 */
public record PageLayout(double trimWidthMm, double trimHeightMm, double bleedMm, double columns, boolean seamless) {

    public PageLayout(double trimWidthMm, double trimHeightMm, double bleedMm, double columns) {
        this(trimWidthMm, trimHeightMm, bleedMm, columns, false);
    }

    public double totalWidthMm() { return trimWidthMm + 2 * bleedMm; }

    public double totalHeightMm() { return trimHeightMm + 2 * bleedMm; }

    public Scene arrange(Motif motif) {
        return arrange(motif, List.of(), null);
    }

    /**
     * Ordnet Linien und Felder an.
     *
     * @param faces Felder des Motivs, leer für reine Liniengrafik
     * @param zone  Farbzonen oder {@code null}
     */
    public Scene arrange(Motif motif, List<MotifFace> faces, ZoneSettings zone) {
        return arrange(motif, faces, zone, null);
    }

    /** Maßstab Millimeter je Motiveinheit. */
    public double scale(Motif motif) {
        return trimWidthMm / columns / motif.latticeA().length();
    }

    /**
     * Wie oben; mit {@code anchor} (Punkt in Motivkoordinaten, etwa die Mitte einer Rosette) liegt dieser Punkt
     * genau in der Seitenmitte.
     */
    public Scene arrange(Motif motif, List<MotifFace> faces, ZoneSettings zone, Vec2 anchor) {
        Seamless fit = seamless && anchor == null ? Seamless.fit(motif, this) : null;
        double tile = fit != null ? fit.scale * motif.latticeA().length() : trimWidthMm / columns;
        double scale = tile / motif.latticeA().length();
        Rect page = fit != null ? fit.area : new Rect(0, 0, totalWidthMm(), totalHeightMm());

        // Ein Kachelmittelpunkt in der Seitenmitte, Spalten symmetrisch zur Mitte.
        Vec2 a = motif.latticeA().mul(scale);
        Vec2 b = motif.latticeB().mul(scale);
        double shiftX = (Math.round(columns) % 2 == 0) ? tile / 2 : 0;
        Vec2 origin = anchor == null
                ? new Vec2(totalWidthMm() / 2 + shiftX, totalHeightMm() / 2)
                : new Vec2(totalWidthMm() / 2, totalHeightMm() / 2).sub(anchor.mul(scale));
        if (fit != null) {
            // Ränder genau zwischen zwei Rapporten, damit gegenüberliegende Kanten gleich aussehen
            origin = new Vec2(totalWidthMm() / 2 + (fit.cols % 2 == 0 ? fit.periodX * scale / 2 : 0),
                    totalHeightMm() / 2 + (fit.rows % 2 == 0 ? fit.periodY * scale / 2 : 0));
        }

        double extent = motif.primitives().stream().mapToDouble(PageLayout::extent).max().orElse(1);
        for (MotifFace f : faces) {
            for (Vec2 v : f.polygon().vertices()) {
                extent = Math.max(extent, v.length());
            }
        }
        double reach = extent * scale;
        Rect expanded = new Rect(-reach, -reach, page.maxX() + reach, page.maxY() + reach);
        int range = (int) Math.ceil(Math.max(totalWidthMm(), totalHeightMm()) / Math.min(a.length(), b.length())) + 2;

        Vec2 motifCenter = center(motif);
        List<Affine> placements = new ArrayList<>();
        List<Vec2> zoneCenters = new ArrayList<>();
        for (int j = -range; j <= range; j++) {
            for (int i = -range; i <= range; i++) {
                Vec2 c = origin.add(a.mul(i)).add(b.mul(j));
                if (expanded.contains(c, 0)) {
                    Affine t = Affine.scale(scale).then(Affine.translate(c.x(), c.y()));
                    placements.add(t);
                    if (zone != null && zone.enabled && zone.every > 0
                            && Math.floorMod(i, zone.every) == 0 && Math.floorMod(j, zone.every) == 0) {
                        zoneCenters.add(t.apply(motifCenter));
                    }
                }
            }
        }

        List<Primitive> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ConstructionStep step : motif.steps()) {
            for (Affine t : placements) {
                for (Primitive prim : step.primitives()) {
                    Primitive placed = prim.transform(t);
                    Primitive clipped = clip(placed, page);
                    if (clipped != null && seen.add(key(clipped))) {
                        out.add(clipped);
                    }
                }
            }
        }
        List<Face> placedFaces = new ArrayList<>();
        for (Affine t : placements) {
            for (MotifFace f : faces) {
                Polygon p = f.polygon().transform(t);
                if (overlaps(p, page)) {
                    placedFaces.add(new Face(p, f.colorIndex()));
                }
            }
        }
        double zoneRadius = zone != null && zone.enabled ? zone.radius * tile : 0;
        return new Scene(out, totalWidthMm(), totalHeightMm(), placedFaces, zoneCenters, zoneRadius,
                fit != null ? fit.area : null);
    }

    /** Wie viele ganze Rapporte quer und hoch passen, wenn das Muster an den Rändern nahtlos sein soll. */
    public String seamlessInfo(Motif motif) {
        Seamless fit = Seamless.fit(motif, this);
        return fit.cols + " × " + fit.rows + " Rapporte" + (fit.exactY ? "" : " (oben/unten seitlich versetzt)");
    }

    /**
     * Rechteckige Periode des Gitters und die Skalierung, bei der eine ganze Zahl davon in das Endformat passt.
     *
     * @param periodX Breite einer Periode in Motiveinheiten (der waagerechte Gittervektor)
     * @param periodY Höhe einer Periode; die kleinste senkrechte Kombination der Gittervektoren
     * @param exactY  {@code false}, wenn es keine senkrechte Periode gibt (Zehnergitter mit 72°): dann zählt die
     *                Zeilenhöhe, und oben/unten passen nur seitlich versetzt aneinander
     */
    private record Seamless(double periodX, double periodY, boolean exactY, int cols, int rows, double scale, Rect area) {

        static Seamless fit(Motif motif, PageLayout page) {
            Vec2 a = motif.latticeA(), b = motif.latticeB();
            double px = Math.abs(a.x());
            double py = Math.abs(b.y());
            boolean exact = false;
            for (int j = 1; j <= 6 && !exact; j++) {
                for (int i = -12; i <= 12; i++) {
                    Vec2 v = a.mul(i).add(b.mul(j));
                    if (Math.abs(v.x()) < 1e-6 * px) {
                        py = Math.abs(v.y());
                        exact = true;
                        break;
                    }
                }
            }
            double w = page.trimWidthMm, h = page.trimHeightMm;
            int cols = Math.max(1, (int) Math.round(page.columns * a.length() / px));
            // Breite füllen und so viele ganze Zeilen wie passen, oder eine Zeile mehr und dafür schmaler:
            // genommen wird, was weniger Papier frei lässt.
            double s1 = w / (cols * px);
            int rows1 = Math.max(1, (int) Math.floor(h / (py * s1) + 1e-9));
            s1 = Math.min(s1, h / (rows1 * py));
            int rows2 = rows1 + 1;
            double s2 = Math.min(w / (cols * px), h / (rows2 * py));
            double used1 = cols * px * s1 * rows1 * py * s1, used2 = cols * px * s2 * rows2 * py * s2;
            int rows = used2 > used1 ? rows2 : rows1;
            double s = used2 > used1 ? s2 : s1;
            double aw = cols * px * s, ah = rows * py * s;
            double x0 = page.totalWidthMm() / 2 - aw / 2, y0 = page.totalHeightMm() / 2 - ah / 2;
            return new Seamless(px, py, exact, cols, rows, s, new Rect(x0, y0, x0 + aw, y0 + ah));
        }
    }

    /** Mittelpunkt der Musterlinien eines Motivs (für Farbzonen). */
    private static Vec2 center(Motif motif) {
        double x = 0, y = 0;
        int n = 0;
        for (Primitive p : motif.primitives()) {
            if (p.role() == patternart.core.model.LineRole.PATTERN && p instanceof Primitive.Line l) {
                x += l.segment().midpoint().x();
                y += l.segment().midpoint().y();
                n++;
            }
        }
        return n == 0 ? Vec2.ZERO : new Vec2(x / n, y / n);
    }

    private static boolean overlaps(Polygon p, Rect page) {
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (Vec2 v : p.vertices()) {
            minX = Math.min(minX, v.x());
            minY = Math.min(minY, v.y());
            maxX = Math.max(maxX, v.x());
            maxY = Math.max(maxY, v.y());
        }
        return maxX >= page.minX() && minX <= page.maxX() && maxY >= page.minY() && minY <= page.maxY();
    }

    private static double extent(Primitive p) {
        if (p instanceof Primitive.Line l) {
            return Math.max(l.segment().a().length(), l.segment().b().length());
        }
        Primitive.Ring r = (Primitive.Ring) p;
        return r.circle().center().length() + r.circle().radius();
    }

    private static Primitive clip(Primitive p, Rect page) {
        if (p instanceof Primitive.Line l) {
            return Geometry.clipSegment(l.segment(), page).map(s -> (Primitive) new Primitive.Line(s, l.role())).orElse(null);
        }
        Primitive.Ring r = (Primitive.Ring) p;
        return page.intersectsCircle(r.circle()) ? r : null;
    }

    /** Schlüssel zum Entfernen doppelter Linien, z. B. gemeinsamer Kachelkanten. */
    private static String key(Primitive p) {
        if (p instanceof Primitive.Line l) {
            String s1 = point(l.segment().a()), s2 = point(l.segment().b());
            return "L" + l.role() + (s1.compareTo(s2) < 0 ? s1 + s2 : s2 + s1);
        }
        Primitive.Ring r = (Primitive.Ring) p;
        return "C" + r.role() + point(r.circle().center()) + Math.round(r.circle().radius() * 1000);
    }

    private static String point(Vec2 v) {
        return "(" + Math.round(v.x() * 1000) + "," + Math.round(v.y() * 1000) + ")";
    }
}
