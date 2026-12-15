package patternart.core.layout;

import patternart.core.geom.Affine;
import patternart.core.geom.Geometry;
import patternart.core.geom.Rect;
import patternart.core.geom.Vec2;
import patternart.core.model.ConstructionStep;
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
        double tile = trimWidthMm / columns;
        double scale = tile / motif.latticeA().length();
        Rect page = new Rect(0, 0, totalWidthMm(), totalHeightMm());

        // Ein Kachelmittelpunkt in der Seitenmitte, Spalten symmetrisch zur Mitte.
        Vec2 a = motif.latticeA().mul(scale);
        Vec2 b = motif.latticeB().mul(scale);
        double shiftX = (Math.round(columns) % 2 == 0) ? tile / 2 : 0;
        Vec2 origin = new Vec2(totalWidthMm() / 2 + shiftX, totalHeightMm() / 2);

        double reach = motif.primitives().stream().mapToDouble(PageLayout::extent).max().orElse(1) * scale;
        Rect expanded = new Rect(-reach, -reach, page.maxX() + reach, page.maxY() + reach);
        int range = (int) Math.ceil(Math.max(totalWidthMm(), totalHeightMm()) / Math.min(a.length(), b.length())) + 2;

        List<Affine> placements = new ArrayList<>();
        for (int j = -range; j <= range; j++) {
            for (int i = -range; i <= range; i++) {
                Vec2 c = origin.add(a.mul(i)).add(b.mul(j));
                if (expanded.contains(c, 0)) {
                    placements.add(Affine.scale(scale).then(Affine.translate(c.x(), c.y())));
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
        return new Scene(out, totalWidthMm(), totalHeightMm());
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
