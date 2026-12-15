package patternart.core.fill;

/** Bänder entlang der Musterlinien: flach oder als Flechtband mit Über-Unter und Schattenwurf. */
public class BandSettings {

    /** Breite des Bandes in mm. */
    public double widthMm = 3;

    /** Breite der Kontur je Seite in mm; 0 = ohne Kontur. */
    public double contourMm = 0.35;

    /** Flechtband: an jeder Kreuzung liegt abwechselnd das eine oder das andere Band oben. */
    public boolean interlace = false;

    /** Schattenwurf, nur bei Flechtband: Licht von oben links. */
    public boolean shadow = true;

    /** Versatz des Schattens nach rechts unten in mm. */
    public double shadowMm = 0.5;

    /** Weichheit des Schattens in mm. */
    public double shadowBlurMm = 0.8;

    /** Deckkraft des Schattens, 0 bis 1; dezent um 0,3. */
    public double shadowOpacity = 0.3;
}
