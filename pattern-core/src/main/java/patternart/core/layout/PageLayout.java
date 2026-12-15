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
 */
public record PageLayout(double trimWidthMm, double trimHeightMm, double bleedMm, double columns) {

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
        double tile = trimWidthMm / columns;
        double scale = tile / motif.latticeA().length();
        Rect page = new Rect(0, 0, totalWidthMm(), totalHeightMm());

        // Ein Kachelmittelpunkt in der Seitenmitte, Spalten symmetrisch zur Mitte.
        Vec2 a = motif.latticeA().mul(scale);
        Vec2 b = motif.latticeB().mul(scale);
        double shiftX = (Math.round(columns) % 2 == 0) ? tile / 2 : 0;
        Vec2 origin = anchor == null
                ? new Vec2(totalWidthMm() / 2 + shiftX, totalHeightMm() / 2)
                : new Vec2(totalWidthMm() / 2, totalHeightMm() / 2).sub(anchor.mul(scale));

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
        return new Scene(out, totalWidthMm(), totalHeightMm(), placedFaces, zoneCenters, zoneRadius);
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
