package patternart.core.fill;

/** Farbzone: Felder um ausgewählte Rosetten bekommen die Zonenfarben, mit weichem Übergang. */
public class ZoneSettings {

    public boolean enabled = false;

    /** Jede wievielte Rosette in beide Richtungen eine Zone bekommt. */
    public int every = 3;

    /** Radius der Zone in Rapporten. */
    public double radius = 1.0;
}
