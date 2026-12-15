package patternart.core.construct;

import patternart.core.geom.Polygon;
import patternart.core.geom.Segment;
import patternart.core.geom.Vec2;

import java.util.ArrayList;
import java.util.List;

/**
 * Kurven, Schleifen und Kreise für die Musterlinien eines Feldes (Phase 6).
 *
 * <p><b>Schwung:</b> Jede Linie startet an der Kante mit einer um den Schwungwinkel nach links gedrehten Richtung
 * und läuft als kubische Kurve in ihrer alten Richtung in die Spitze. Die Fortsetzung im Nachbarfeld startet am selben
 * Kontaktpunkt und ist ebenfalls nach links gedreht; vom Punkt aus gesehen sind beide Stücke punktsymmetrisch, die
 * Linie läuft also ohne Knick als S-Kurve über die Kante. Die Spitzen bleiben spitz.</p>
 *
 * <p><b>Schleife:</b> An einer Spitze laufen beide Linien über den Treffpunkt hinaus und werden durch einen Bogen
 * verbunden. Die Linien kreuzen sich dann in der Spitze; das Flechtband legt dort über/unter fest.</p>
 */
public final class Curves {

    /** Stützpunkte je Kurvenstück. */
    static final int SAMPLES = 14;
    /** Stützpunkte je Vollkreis. */
    static final int CIRCLE_SAMPLES = 96;

    private Curves() {
    }

    /**
     * Formt die Linien eines Feldes um.
     *
     * @param lines   Linien aus {@code starLines}: je zwei aufeinanderfolgende Strecken treffen sich in b
     * @param paired  true, wenn die Linien paarweise wie bei {@code starLines} angeordnet sind (Schleifen möglich)
     * @param swirl   Schwung −1..1, 1 = 45° nach links
     * @param loop    Schleifengröße 0..1, 0 = keine Schleife
     */
    static List<Segment> shape(Polygon face, List<Segment> lines, boolean paired, double swirl, double loop) {
        if (swirl == 0 && (loop <= 0 || !paired)) {
            return lines;
        }
        Polygon f = face.ccw();
        double phi = Math.toRadians(45 * Math.max(-1, Math.min(1, swirl)));
        List<Segment> out = new ArrayList<>();
        if (!paired || loop <= 0) {
            for (Segment s : lines) {
                addPath(out, curve(s, phi));
            }
            return out;
        }
        for (int k = 0; k + 1 < lines.size(); k += 2) {
            Segment s1 = lines.get(k), s2 = lines.get(k + 1);
            List<Vec2> c1 = curve(s1, phi), c2 = curve(s2, phi);
            List<Vec2> loopPts = loopAt(f, s1, s2, loop);
            if (loopPts == null) {
                addPath(out, c1);
                addPath(out, c2);
                continue;
            }
            // Linie 1 bis kurz vor die Spitze, dann gerade durch die Spitze zum Schleifenanfang
            List<Vec2> path = new ArrayList<>(c1.subList(0, c1.size() - 1));
            path.addAll(loopPts);
            List<Vec2> back = new ArrayList<>(c2.subList(0, c2.size() - 1));
            java.util.Collections.reverse(back);
            path.addAll(back);
            addPath(out, path);
        }
        if (lines.size() % 2 == 1) {
            addPath(out, curve(lines.get(lines.size() - 1), phi));
        }
        return out;
    }

    /** Kubische Kurve von a nach b: Start um phi gedreht, Ende in der alten Richtung. */
    static List<Vec2> curve(Segment s, double phi) {
        Vec2 a = s.a(), b = s.b();
        List<Vec2> pts = new ArrayList<>();
        if (Math.abs(phi) < 1e-9) {
            pts.add(a);
            pts.add(b);
            return pts;
        }
        Vec2 d = b.sub(a).mul(1.0 / 3);
        Vec2 p1 = a.add(rotate(d, phi)), p2 = b.sub(d);
        for (int i = 0; i <= SAMPLES; i++) {
            pts.add(bezier(a, p1, p2, b, (double) i / SAMPLES));
        }
        return pts;
    }

    /**
     * Schleife an der gemeinsamen Spitze b von s1 und s2: beide Linien laufen gerade über die Spitze hinaus bis zu
     * einem Kreis, der beide berührt, und sind über dessen äußeren Bogen verbunden (Schleife mit rundem Kopf).
     * Wird kleiner gemacht, bis sie im Feld liegt; {@code null}, wenn keine sinnvolle Schleife passt.
     */
    static List<Vec2> loopAt(Polygon f, Segment s1, Segment s2, double loop) {
        Vec2 v = s1.b();
        if (!v.approx(s2.b(), 1e-7)) {
            return null;
        }
        Vec2 u1 = v.sub(s1.a()).normalize(), u2 = v.sub(s2.a()).normalize();
        Vec2 bis = u1.add(u2);
        if (bis.length() < 0.1 || u1.dot(u2) > 0.995) {
            return null; // gegenläufig auf einer Geraden oder fast parallel: keine Spitze
        }
        bis = bis.normalize();
        double sinA = Math.abs(u1.cross(bis)), cosA = u1.dot(bis);
        double len = Math.min(s1.length(), s2.length());
        for (double d = 0.9 * loop * len; d > 0.05 * len; d *= 0.85) {
            double rho = d * sinA;
            Vec2 c = v.add(bis.mul(d));
            Vec2 t1 = v.add(u1.mul(d * cosA)), t2 = v.add(u2.mul(d * cosA));
            double a1 = Math.atan2(t1.y() - c.y(), t1.x() - c.x()), a2 = Math.atan2(t2.y() - c.y(), t2.x() - c.x());
            Vec2 r1 = t1.sub(c);
            boolean ccw = new Vec2(-r1.y(), r1.x()).dot(u1) > 0;
            double sweep = a2 - a1;
            if (ccw) {
                while (sweep <= 0) {
                    sweep += 2 * Math.PI;
                }
            } else {
                while (sweep >= 0) {
                    sweep -= 2 * Math.PI;
                }
            }
            int n = Math.max(8, (int) Math.ceil(Math.abs(sweep) / (2 * Math.PI) * CIRCLE_SAMPLES / 2));
            List<Vec2> pts = new ArrayList<>();
            boolean inside = true;
            for (int i = 0; i <= n && inside; i++) {
                double a = a1 + sweep * i / n;
                Vec2 p = c.add(new Vec2(rho * Math.cos(a), rho * Math.sin(a)));
                inside = f.contains(p, -1e-6 * len);
                pts.add(p);
            }
            if (inside) {
                return pts;
            }
        }
        return null;
    }

    /** Vollkreis als Linienzug. */
    static List<Segment> circle(Vec2 c, double r) {
        List<Segment> out = new ArrayList<>();
        // um einen halben Schritt versetzt, damit Stützpunkte nicht auf Ecken oder Nachbarmitten fallen
        double a0 = Math.PI / CIRCLE_SAMPLES;
        Vec2 first = c.add(new Vec2(r * Math.cos(a0), r * Math.sin(a0)));
        Vec2 prev = first;
        for (int i = 1; i <= CIRCLE_SAMPLES; i++) {
            double a = a0 + 2 * Math.PI * i / CIRCLE_SAMPLES;
            Vec2 p = i == CIRCLE_SAMPLES ? first : c.add(new Vec2(r * Math.cos(a), r * Math.sin(a)));
            out.add(new Segment(prev, p));
            prev = p;
        }
        return out;
    }

    private static void addPath(List<Segment> out, List<Vec2> pts) {
        for (int i = 0; i + 1 < pts.size(); i++) {
            if (pts.get(i).distance(pts.get(i + 1)) > 1e-12) {
                out.add(new Segment(pts.get(i), pts.get(i + 1)));
            }
        }
    }

    private static Vec2 bezier(Vec2 p0, Vec2 p1, Vec2 p2, Vec2 p3, double t) {
        double u = 1 - t;
        return p0.mul(u * u * u).add(p1.mul(3 * u * u * t)).add(p2.mul(3 * u * t * t)).add(p3.mul(t * t * t));
    }

    private static Vec2 rotate(Vec2 v, double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return new Vec2(v.x() * c - v.y() * s, v.x() * s + v.y() * c);
    }
}
