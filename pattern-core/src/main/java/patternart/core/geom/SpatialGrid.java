package patternart.core.geom;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Einfaches Raster zum schnellen Finden benachbarter Elemente. */
public final class SpatialGrid {
    private final double cell;
    private final Map<Long, List<Integer>> cells = new HashMap<>();

    public SpatialGrid(double cell) {
        this.cell = cell;
    }

    public void add(int id, Vec2 a, Vec2 b) {
        addBox(id, Math.min(a.x(), b.x()), Math.min(a.y(), b.y()), Math.max(a.x(), b.x()), Math.max(a.y(), b.y()));
    }

    public void addBox(int id, double x0, double y0, double x1, double y1) {
        for (long y = idx(y0); y <= idx(y1); y++) {
            for (long x = idx(x0); x <= idx(x1); x++) {
                cells.computeIfAbsent(key(x, y), k -> new ArrayList<>()).add(id);
            }
        }
    }

    /** Alle Elemente in den Zellen, die das Rechteck um a und b berührt. */
    public Set<Integer> near(Vec2 a, Vec2 b) {
        Set<Integer> out = new LinkedHashSet<>();
        for (long y = idx(Math.min(a.y(), b.y())); y <= idx(Math.max(a.y(), b.y())); y++) {
            for (long x = idx(Math.min(a.x(), b.x())); x <= idx(Math.max(a.x(), b.x())); x++) {
                List<Integer> l = cells.get(key(x, y));
                if (l != null) {
                    out.addAll(l);
                }
            }
        }
        return out;
    }

    public List<Integer> at(Vec2 p) {
        List<Integer> l = cells.get(key(idx(p.x()), idx(p.y())));
        return l != null ? l : List.of();
    }

    private long idx(double v) {
        return (long) Math.floor(v / cell);
    }

    private static long key(long x, long y) {
        return (x << 32) ^ (y & 0xffffffffL);
    }
}
