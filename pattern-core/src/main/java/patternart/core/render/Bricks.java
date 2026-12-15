package patternart.core.render;

import patternart.core.color.Palette;
import patternart.core.fill.BrickSettings;
import patternart.core.fill.RenderMode;
import patternart.core.geom.SpatialGrid;
import patternart.core.geom.Vec2;
import patternart.core.model.Face;
import patternart.core.model.LineRole;
import patternart.core.model.Primitive;
import patternart.core.model.Scene;

import java.util.ArrayList;
import java.util.List;

/** Mauerwerk: Lage der Ziegel und ihre Farben. */
public final class Bricks {

    /**
     * Ein Ziegel ohne Fuge, in mm.
     *
     * @param row Lage, von oben gezählt
     * @param col Ziegel in der Lage
     */
    public record Brick(double x0, double y0, double x1, double y1, int row, int col) {

        public Vec2 center() {
            return new Vec2((x0 + x1) / 2, (y0 + y1) / 2);
        }
    }

    private Bricks() {
    }

    /** Versatz der Lage {@code row} im gewählten Verband. */
    public static double offset(BrickSettings bs, int row) {
        return switch (bs.bond == null ? "laeufer" : bs.bond) {
            case "stapel" -> 0;
            case "drittel" -> Math.floorMod(row, 3) * bs.lengthMm / 3;
            default -> Math.floorMod(row, 2) * bs.lengthMm / 2;
        };
    }

    /** Alle Ziegel auf der Seite, an den Seitenrändern angeschnitten. */
    public static List<Brick> layout(double widthMm, double heightMm, BrickSettings bs) {
        double l = Math.max(1, bs.lengthMm), h = Math.max(0.5, bs.heightMm);
        double j = Math.max(0, Math.min(bs.jointMm, Math.min(l, h) * 0.45)) / 2;
        List<Brick> out = new ArrayList<>();
        int rows = (int) Math.ceil(heightMm / h);
        for (int r = 0; r < rows; r++) {
            double y0 = r * h + j, y1 = Math.min(heightMm, (r + 1) * h - j);
            double off = offset(bs, r) % l;
            int c = 0;
            for (double x = off > 1e-9 ? off - l : 0; x < widthMm; x += l, c++) {
                double x0 = Math.max(0, x + j), x1 = Math.min(widthMm, x + l - j);
                if (x1 - x0 > 1e-6 && y1 - y0 > 1e-6) {
                    out.add(new Brick(x0, y0, x1, y1, r, c));
                }
            }
        }
        return out;
    }

    /** Ordnet jedem Ziegel eine Farbe zu: Feld, Band, Steinlage oder Ziegelton, mit leichter Schwankung. */
    public static final class Colorer {
        private final Scene scene;
        private final Appearance look;
        private final BrickSettings bs;
        private final boolean filled;
        private final SpatialGrid faceGrid;
        private final List<Face> faces;
        private final SpatialGrid lineGrid;
        private final List<Primitive> pattern = new ArrayList<>();
        private final double bandHalf;
        private final int brick, light, dark, bandColor;

        public Colorer(Scene scene, Appearance look) {
            this.scene = scene;
            this.look = look;
            this.bs = look.brick();
            Palette pal = look.palette();
            this.filled = look.mode() != RenderMode.LINIEN && pal != null;
            this.faces = filled ? scene.faces() : List.of();
            this.faceGrid = new SpatialGrid(10);
            for (int i = 0; i < faces.size(); i++) {
                double x0 = Double.MAX_VALUE, y0 = Double.MAX_VALUE, x1 = -Double.MAX_VALUE, y1 = -Double.MAX_VALUE;
                for (Vec2 v : faces.get(i).polygon().vertices()) {
                    x0 = Math.min(x0, v.x());
                    y0 = Math.min(y0, v.y());
                    x1 = Math.max(x1, v.x());
                    y1 = Math.max(y1, v.y());
                }
                faceGrid.addBox(i, x0, y0, x1, y1);
            }
            this.bandHalf = look.band() != null ? Math.max(0.1, look.band().widthMm / 2) : 1;
            this.lineGrid = new SpatialGrid(Math.max(4, bandHalf * 4));
            if (bs.is("bannai")) {
                for (Primitive p : scene.primitives()) {
                    if (p.role() != LineRole.PATTERN) {
                        continue;
                    }
                    int id = pattern.size();
                    pattern.add(p);
                    if (p instanceof Primitive.Line l) {
                        lineGrid.addBox(id, Math.min(l.segment().a().x(), l.segment().b().x()) - bandHalf,
                                Math.min(l.segment().a().y(), l.segment().b().y()) - bandHalf,
                                Math.max(l.segment().a().x(), l.segment().b().x()) + bandHalf,
                                Math.max(l.segment().a().y(), l.segment().b().y()) + bandHalf);
                    } else if (p instanceof Primitive.Ring r) {
                        double rr = r.circle().radius() + bandHalf;
                        lineGrid.addBox(id, r.circle().center().x() - rr, r.circle().center().y() - rr,
                                r.circle().center().x() + rr, r.circle().center().y() + rr);
                    }
                }
            }
            this.brick = Colors.parse(bs.brickColor);
            this.light = Colors.parse(bs.stoneLight);
            this.dark = Colors.parse(bs.stoneDark);
            String bandHex = filled ? pal.band() : look.style().role(LineRole.PATTERN).color();
            this.bandColor = Colors.parse(bandHex);
        }

        public int color(Brick b) {
            return jitter(baseColor(b), b.row(), b.col());
        }

        /** Glasiert, also anders als der gewöhnliche Ziegel oder Stein? */
        public boolean glazed(Brick b) {
            int base = baseColor(b);
            return base != brick && base != light && base != dark;
        }

        /** Farbe ohne Schwankung. */
        public int baseColor(Brick b) {
            Vec2 c = b.center();
            int base;
            if (bs.is("bannai") && onPattern(c)) {
                base = bandColor;
            } else if (bs.is("ablaq")) {
                // Ablaq: die Steinlagen bilden den Grund, Felder bleiben ungefärbt
                base = Math.floorMod(b.row() / Math.max(1, bs.ablaqCourses), 2) == 0 ? light : dark;
            } else {
                Face f = faceAt(c);
                base = f != null ? SceneRenderer.faceColor(f, scene, look.palette()) : brick;
            }
            return base;
        }

        /** Liegt die Stelle auf einem Band (bei Banna'i: auf einer Musterlinie in Bandbreite)? */
        public boolean onPattern(Vec2 c) {
            for (int id : lineGrid.at(c)) {
                Primitive p = pattern.get(id);
                double d = p instanceof Primitive.Line l ? distance(c, l.segment().a(), l.segment().b())
                        : p instanceof Primitive.Ring r ? Math.abs(c.distance(r.circle().center()) - r.circle().radius())
                        : Double.MAX_VALUE;
                if (d <= bandHalf) {
                    return true;
                }
            }
            return false;
        }

        private Face faceAt(Vec2 c) {
            for (int id : faceGrid.at(c)) {
                if (faces.get(id).polygon().contains(c, 0)) {
                    return faces.get(id);
                }
            }
            return null;
        }

        private int jitter(int argb, int row, int col) {
            double v = Math.max(0, Math.min(0.3, bs.variation));
            if (v == 0) {
                return argb;
            }
            long h = row * 73856093L ^ col * 19349663L ^ 0x9E3779B97F4A7C15L;
            h ^= h >>> 33;
            h *= 0xff51afd7ed558ccdL;
            h ^= h >>> 33;
            double t = ((h >>> 11) / (double) (1L << 53)) * 2 - 1;
            double f = 1 + v * t;
            int r = clamp(((argb >> 16) & 0xff) * f), g = clamp(((argb >> 8) & 0xff) * f), b = clamp((argb & 0xff) * f);
            return (argb & 0xff000000) | (r << 16) | (g << 8) | b;
        }

        private static int clamp(double x) {
            return (int) Math.max(0, Math.min(255, Math.round(x)));
        }

        private static double distance(Vec2 p, Vec2 a, Vec2 b) {
            Vec2 ab = b.sub(a);
            double l2 = ab.dot(ab);
            double t = l2 < 1e-18 ? 0 : Math.max(0, Math.min(1, p.sub(a).dot(ab) / l2));
            return a.lerp(b, t).distance(p);
        }
    }
}
