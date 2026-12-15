package patternart.desktop;

import patternart.core.render.Canvas;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/** Zeichenfläche auf Java2D; dient dem Druckexport und der Vorschau. */
public final class Java2DCanvas implements Canvas {

    private final Graphics2D screen;
    private Graphics2D g;
    private final Rectangle2D area;
    private java.awt.image.BufferedImage mask;
    private int maskX, maskY;
    private final Line2D.Double line = new Line2D.Double();
    private final Ellipse2D.Double ellipse = new Ellipse2D.Double();

    /**
     * @param area Fläche, die {@link #clear(int)} füllt
     */
    public Java2DCanvas(Graphics2D g, Rectangle2D area) {
        this.screen = g;
        this.g = g;
        this.area = area;
        hints(g);
    }

    private static void hints(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_COLOR_RENDERING, RenderingHints.VALUE_COLOR_RENDER_QUALITY);
    }

    @Override
    public void clear(int argb) {
        g.setColor(new Color(argb, true));
        g.fill(area);
    }

    @Override
    public void stroke(int argb, double widthPx, double[] dashPx, boolean sharp) {
        g.setColor(mask != null ? Color.WHITE : new Color(argb, true));
        float w = (float) widthPx;
        if (sharp) {
            g.setStroke(new BasicStroke(w, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 4f));
        } else if (dashPx == null) {
            g.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        } else {
            float[] dash = new float[dashPx.length];
            for (int i = 0; i < dash.length; i++) {
                dash[i] = (float) dashPx[i];
            }
            g.setStroke(new BasicStroke(w, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10f, dash, 0f));
        }
    }

    @Override
    public void line(double x1, double y1, double x2, double y2) {
        line.setLine(x1, y1, x2, y2);
        g.draw(line);
    }

    @Override
    public void polyline(double[] xy, boolean closed) {
        g.draw(path(xy, closed));
    }

    @Override
    public void fillPolygon(double[] xy, int argb) {
        Path2D.Double p = path(xy, true);
        Color c = new Color(argb, true);
        g.setColor(c);
        g.fill(p);
        // Haarlinie in Feldfarbe gegen helle Fugen zwischen Nachbarfeldern durch Kantenglättung
        java.awt.Stroke old = g.getStroke();
        g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 4f));
        g.draw(p);
        g.setStroke(old);
    }

    @Override
    public boolean supportsMask() {
        return true;
    }

    @Override
    public void beginMask() {
        java.awt.Rectangle r = area.getBounds();
        maskX = r.x;
        maskY = r.y;
        mask = new java.awt.image.BufferedImage(Math.max(1, r.width), Math.max(1, r.height),
                java.awt.image.BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D mg = mask.createGraphics();
        hints(mg);
        mg.translate(-maskX, -maskY);
        mg.setStroke(screen.getStroke());
        g = mg;
    }

    @Override
    public void endMask(int argb, double blurPx, double dxPx, double dyPx, java.util.List<double[]> clipLines,
                        java.util.List<double[]> eraseLines, double clipWidthPx) {
        if (mask == null) {
            return;
        }
        g.dispose();
        g = screen;
        java.awt.image.BufferedImage m = mask;
        mask = null;
        int w = m.getWidth(), h = m.getHeight();
        byte[] px = ((java.awt.image.DataBufferByte) m.getRaster().getDataBuffer()).getData();
        int radius = (int) Math.round(blurPx / 2);
        if (radius > 0) {
            Blur.box(px, w, h, radius, 3);
        }
        int ox = (int) Math.round(maskX + dxPx), oy = (int) Math.round(maskY + dyPx);
        byte[] clip = null;
        if (clipLines != null) {
            // Clip als zweite Maske statt als Area-Vereinigung: bei vielen Kreuzungen viel schneller
            java.awt.image.BufferedImage cm = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_BYTE_GRAY);
            Graphics2D cg = cm.createGraphics();
            hints(cg);
            cg.translate(-ox, -oy);
            cg.setColor(Color.WHITE);
            cg.setStroke(new BasicStroke((float) clipWidthPx, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 4f));
            for (double[] xy : clipLines) {
                cg.draw(path(xy, false));
            }
            if (eraseLines != null) {
                cg.setColor(Color.BLACK);
                for (double[] xy : eraseLines) {
                    cg.draw(path(xy, false));
                }
            }
            cg.dispose();
            clip = ((java.awt.image.DataBufferByte) cm.getRaster().getDataBuffer()).getData();
        }
        java.awt.image.BufferedImage tinted = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        int[] out = ((java.awt.image.DataBufferInt) tinted.getRaster().getDataBuffer()).getData();
        int alpha = (argb >>> 24) & 0xff, rgb = argb & 0xffffff;
        for (int i = 0; i < px.length; i++) {
            int a = (px[i] & 0xff) * alpha / 255;
            if (clip != null) {
                a = a * (clip[i] & 0xff) / 255;
            }
            out[i] = (a << 24) | rgb;
        }
        g.drawImage(tinted, ox, oy, null);
    }

    @Override
    public void rails(double[] xy, double outerPx, double innerPx, int argb) {
        Path2D.Double p = path(xy, false);
        java.awt.geom.Area a = new java.awt.geom.Area(
                new BasicStroke((float) outerPx, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 4f).createStrokedShape(p));
        a.subtract(new java.awt.geom.Area(
                new BasicStroke((float) innerPx, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 4f).createStrokedShape(p)));
        g.setColor(mask != null ? Color.WHITE : new Color(argb, true));
        g.fill(a);
    }

    private final java.util.ArrayDeque<java.awt.Shape> clips = new java.util.ArrayDeque<>();

    @Override
    public boolean pushClip(double[] xy, double widthPx) {
        java.awt.Shape old = g.getClip();
        clips.push(old == null ? NO_CLIP : old);
        BasicStroke st = new BasicStroke((float) widthPx, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 4f);
        g.clip(st.createStrokedShape(path(xy, false)));
        return true;
    }

    @Override
    public void popClip() {
        java.awt.Shape old = clips.pop();
        g.setClip(old == NO_CLIP ? null : old);
    }

    private static final java.awt.Shape NO_CLIP = new java.awt.Rectangle();

    private static Path2D.Double path(double[] xy, boolean closed) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) {
            p.lineTo(xy[i], xy[i + 1]);
        }
        if (closed) {
            p.closePath();
        }
        return p;
    }

    @Override
    public void circle(double cx, double cy, double r) {
        ellipse.setFrame(cx - r, cy - r, 2 * r, 2 * r);
        g.draw(ellipse);
    }
}
