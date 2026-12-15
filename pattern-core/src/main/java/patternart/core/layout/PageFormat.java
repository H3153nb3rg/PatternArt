package patternart.core.layout;

/** DIN-Formate im Hochformat, in Millimetern. */
public enum PageFormat {
    A4(210, 297),
    A3(297, 420),
    A2(420, 594),
    A1(594, 841);

    public final double widthMm;
    public final double heightMm;

    PageFormat(double widthMm, double heightMm) {
        this.widthMm = widthMm;
        this.heightMm = heightMm;
    }
}
