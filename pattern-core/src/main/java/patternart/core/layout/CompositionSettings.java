package patternart.core.layout;

/**
 * Zentralkomposition: eine große Rosette in der Seitenmitte als Medaillon, mit Rahmen und Eckmedaillons,
 * wie auf mamlukischen Koran-Frontispizen. Aus = das Muster füllt die ganze Seite.
 */
public class CompositionSettings {

    /** true = Zentralkomposition. */
    public boolean central = false;

    /** Form des Medaillons: "kreis" oder "vieleck" (die Form der Mittelrosette, vergrößert). */
    public String shape = "kreis";

    /** Radius des Medaillons im Verhältnis zur halben kürzeren Seite innerhalb des Rahmens. */
    public double radius = 0.8;

    /** Eckmedaillons: Radius im Verhältnis zum Medaillon, 0 = keine. */
    public double corner = 0.45;

    /** Abstand des Rahmens vom Rand des Endformats in mm, 0 = kein Rahmen. */
    public double frameMm = 15;

    /** Zweiter, innerer Rahmen im Abstand in mm, 0 = keiner. */
    public double innerFrameMm = 6;

    /** true = die Musterbänder laufen auch im Grund weiter (ohne Feldfarben), Medaillon und Ecken liegen darüber. */
    public boolean background = false;
}
