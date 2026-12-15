package patternart.core.video;

/** Einstellungen für das Video vom Zeichenprozess (HD, ohne Ton). */
public class VideoSettings {

    /** Dauer des Zeichnens in Sekunden, ohne Standbild am Ende. */
    public double seconds = 20;

    /** Standbild der fertigen Grafik am Ende in Sekunden. */
    public double holdSeconds = 3;

    public int fps = 30;

    public int widthPx = 1920;

    public int heightPx = 1080;

    /**
     * Vergrößerung: 1 zeigt den größten 16:9-Ausschnitt der Seite, 2 die halbe Breite davon usw.
     * Der Ausschnitt liegt immer in der Seitenmitte.
     */
    public double zoom = 1;

    public int drawFrames() {
        return (int) Math.round(seconds * fps);
    }

    public int holdFrames() {
        return (int) Math.round(holdSeconds * fps);
    }

    public int totalFrames() {
        return drawFrames() + holdFrames();
    }
}
