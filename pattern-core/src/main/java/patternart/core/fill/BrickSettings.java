package patternart.core.fill;

/**
 * Ziegeldarstellung: die Grafik als Mauerwerk.
 * <ul>
 *   <li>{@code ziegel}: Mauerverband mit Fugen; Felder werden zu glasierten Ziegeln in ihrer Farbe, Bänder liegen
 *       als geschnittene Ziegel darüber (Kharraqan, Mustansiriya, Bibi Jawindi)</li>
 *   <li>{@code bannai}: das Muster wird ganz aus Ziegeln gesetzt; jeder Ziegel bekommt die Farbe der Stelle, an der
 *       er liegt, Bänder werden zu Reihen glasierter Ziegel (Herat, Samarkand)</li>
 *   <li>{@code ablaq}: Steinlagen in wechselnden Farben als Grund (Damaskus, Kairo)</li>
 * </ul>
 */
public class BrickSettings {

    public static final String[] KINDS = {"aus", "ziegel", "bannai", "ablaq"};
    public static final String[] BONDS = {"laeufer", "drittel", "stapel"};

    /** aus, ziegel, bannai oder ablaq. */
    public String kind = "aus";

    /** Verband: laeufer (halber Versatz), drittel (Drittelversatz), stapel (Fugen übereinander). */
    public String bond = "laeufer";

    /** Länge eines Ziegels in mm, mit Fuge. */
    public double lengthMm = 24;

    /** Höhe einer Lage in mm, mit Fuge. */
    public double heightMm = 6;

    /** Fugenbreite in mm. */
    public double jointMm = 1.2;

    /** Farbschwankung von Ziegel zu Ziegel, 0 bis 0,3. */
    public double variation = 0.08;

    /** Farbe des unglasierten Ziegels. */
    public String brickColor = "#B8714A";

    /** Farbe der Fugen. */
    public String jointColor = "#DCCFB4";

    /** Ablaq: helle Lage. */
    public String stoneLight = "#E8DFCA";

    /** Ablaq: dunkle Lage. */
    public String stoneDark = "#2F2B28";

    /** Ablaq: Lagen je Farbe. */
    public int ablaqCourses = 2;

    /** Bänder bei {@code ziegel} als geschnittene Ziegel mit Querfugen. */
    public boolean bandJoints = true;

    public boolean active() {
        return kind != null && !"aus".equals(kind);
    }

    public boolean is(String k) {
        return k.equals(kind);
    }
}
