package patternart.core.model;

/** Bedeutung einer Linie in der Konstruktion; jede Rolle hat ihren eigenen Stil. */
public enum LineRole {
    /** Grundgitter: Rand der Kachel bzw. des Rapports. */
    GRID("Grundgitter"),
    /** Konstruktionskreise (Zirkel). */
    CONSTRUCTION_CIRCLE("Konstruktionskreis"),
    /** Hilfslinien: Kreisteilung, Verbindungen, Hilfspolygone. */
    AUXILIARY("Hilfslinie"),
    /** Die eigentlichen Musterlinien. */
    PATTERN("Musterlinie");

    private final String label;

    LineRole(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
