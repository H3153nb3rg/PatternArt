package patternart.desktop;

import patternart.core.render.Canvas;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;

/** Zeichenfläche auf Java2D; dient dem Druckexport und der Vorschau. */
public final class Java2DCanvas implements Canvas {

    private final Graphics2D g;
    private final Rectangle2D area;
    private final Line2D.Double line = new Line2D.Double();
    private final Ellipse2D.Double ellipse = new Ellipse2D.Double();

    /**
     * @param area Fläche, die {@link #clear(int)} füllt
     */
    public Java2DCanvas(Graphics2D g, Rectangle2D area) {
        this.g = g;
        this.area = area;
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
    public void stroke(int argb, double widthPx, double[] dashPx) {
        g.setColor(new Color(argb, true));
        float w = (float) widthPx;
        if (dashPx == null) {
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
    public void circle(double cx, double cy, double r) {
        ellipse.setFrame(cx - r, cy - r, 2 * r, 2 * r);
        g.draw(ellipse);
    }
}
