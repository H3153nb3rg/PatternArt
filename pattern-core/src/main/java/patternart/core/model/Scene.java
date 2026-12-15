package patternart.core.model;

import java.util.List;

/** Fertig angeordnete Zeichnung in Millimetern, Ursprung oben links, y nach unten. */
public record Scene(List<Primitive> primitives, double widthMm, double heightMm) {
}
