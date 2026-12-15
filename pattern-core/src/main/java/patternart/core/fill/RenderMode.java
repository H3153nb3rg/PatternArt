package patternart.core.fill;

/** Darstellungsart einer Grafik. */
public enum RenderMode {
    /** Nur Linien, Farbe je Linienrolle. */
    LINIEN("Linien"),
    /** Gefärbte Felder, darüber feine Musterlinien in Konturfarbe. */
    FLAECHE("Fläche"),
    /** Gefärbte Felder mit flachen Bändern und Kontur, wie bei Zellij. */
    MISCHUNG("Fläche mit Bändern");

    private final String label;

    RenderMode(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
