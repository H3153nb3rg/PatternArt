package patternart.core.color;

import java.util.List;

/**
 * Farben einer Flächengrafik.
 *
 * @param name    Name
 * @param ground  Grundfarbe für Flächen, die kein geschlossenes Feld bilden
 * @param band    Farbe der Bänder
 * @param contour Konturfarbe der Bänder und Linien
 * @param fields  Feldfarben, zugeteilt nach Formklasse
 * @param zone    Feldfarben in einer Farbzone (gleiche Reihenfolge wie {@code fields})
 */
public record Palette(String name, String ground, String band, String contour, List<String> fields, List<String> zone) {

    public Palette {
        fields = List.copyOf(fields);
        zone = List.copyOf(zone);
    }

    public String field(int i) {
        return fields.get(Math.floorMod(i, fields.size()));
    }

    public String zoneField(int i) {
        return zone.isEmpty() ? field(i) : zone.get(Math.floorMod(i, zone.size()));
    }
}
