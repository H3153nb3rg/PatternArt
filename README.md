# PatternArt

Werkzeug zur Erstellung islamischer und persischer geometrischer Muster für den Druck (A2, 360 dpi), als Linien- oder Flächengrafik, mit Export als PNG, TIFF und SVG sowie dem Zeichenprozess als Video.

Konzept und Entscheidungen stehen im Projektdokument; dieser Stand umfasst **Phase 1 (Grundgerüst)** und **Phase 2 (Variantenvielfalt)**.

## Aufbau

| Modul | Inhalt |
| --- | --- |
| `pattern-core` | Reines Java ohne Processing und ohne `java.awt`: Geometrie, planarer Graph, Kachelungen, Konstruktionen, Seitenlayout, Stile, Varianten-JSON, Zufallsvarianten. Kann später von der Android-App genutzt werden. |
| `pattern-desktop` | Processing-Vorschau mit Reglern und Tasten, Druckexport als PNG und TIFF über Java2D, Variantenblatt. |

## Voraussetzungen

- Java 17 oder neuer (getestet mit 21)
- Sonst nichts: Gradle und Processing werden über den Wrapper geladen.

## Starten (Windows)

```bat
gradlew.bat run
gradlew.bat run --args="variants\achter-stern-gold.json"
```

Unter Linux und macOS `./gradlew` statt `gradlew.bat`.

## Mustertypen

| Typ | Methode | Typisches Ergebnis |
| --- | --- | --- |
| Achter-Stern | Zirkel und Lineal, Sternpolygon {8/2} oder {8/3} | Stern-und-Kreuz-Muster |
| Quadrate | Hankin | einfache 4er-Muster |
| Achtecke und Quadrate | Hankin | klassische 8er-Sterne |
| Sechsecke | Hankin | 6er-Sterne |
| Zwölfecke und Dreiecke | Hankin | 12er-Sterne |
| Girih: Zehnecke und Fliegen | Hankin | persische 10er-Sterne |
| 16-Ecke und Achtecke | Hankin | 16er-Sterne mit 8er-Sternen, maurischer Stil |

Bei der Hankin-Methode starten an jeder Kantenmitte zwei Strahlen unter dem **Kontaktwinkel** zur Kante; wo sie sich treffen, entsteht die Musterlinie. Der **Kontaktabstand** teilt den Startpunkt in zwei Punkte. Die Zwischenfelder jeder Kachelung (Quadrate, Dreiecke, Fliegen, ...) werden automatisch berechnet.

## Bedienung der Vorschau

Rechts sind Knöpfe und Regler: Mustertyp, Kontaktwinkel, Kontaktabstand, Rapporte, Strichstärke, Stil, Ebenen, Format, Zufall, Variantenblatt, Speichern, Öffnen, Export.

| Taste | Wirkung |
| --- | --- |
| `n` | nächster Mustertyp |
| Pfeil links / rechts | Kontaktwinkel −/+ 0,5° |
| `k` | Achter-Stern: {8/2} oder {8/3} |
| `+` / `-` | Rapporte über die Breite mehr / weniger |
| `1` bis `4` | Stil: Konstruktion, Muster, Gold, Türkis |
| `g` `c` `h` `m` | Ebenen ein/aus: Gitter, Kreise, Hilfslinien, Musterlinien |
| `q` | Hoch- oder Querformat |
| `r` / `R` | Zufallsvariante: gleicher Typ / alles |
| `v` | Variantenblatt (4 × 4) |
| `s` / `o` | Variante speichern / öffnen |
| `p` / `t` / `e` | Export PNG / TIFF / beides |

Zufallsvarianten wählen nur Werte, die zum Mustertyp passen. Der Startwert steht in der JSON, so lässt sich jede Zufallsvariante wieder erzeugen.

## Variantenblatt

```bat
gradlew.bat sheet --args="variants\girih.json 4 4"
```

Ein Raster kleiner Vorschauen: Spalten über den Kontaktwinkel, Zeilen über den Kontaktabstand, mit den Werten unter jedem Bild.

## Export ohne Oberfläche

```bat
gradlew.bat export --args="variants\achter-stern-gold.json"
gradlew.bat export --args="variants\achter-stern-gold.json --tiff --dpi 360 --out D:\Druck"
```

Jeder Export schreibt neben PNG und TIFF die zugehörige Varianten-JSON, damit die Grafik später exakt wieder erzeugt werden kann.

- A2 hoch bei 360 dpi: 5953 × 8419 px, RGB 8 bit
- PNG mit dpi im pHYs-Block, TIFF LZW-komprimiert mit 360 dpi im Header
- Strichstärken sind in Millimetern angegeben und werden beim Export umgerechnet
- Ein Export dauert wenige Sekunden und braucht rund 200 MB Arbeitsspeicher (eingestellt: `-Xmx4g`)

## Linienrollen

| Rolle | Bedeutung |
| --- | --- |
| Grundgitter | Rand der Kachel |
| Konstruktionskreis | Zirkelkreise |
| Hilfslinie | Kreisteilung, Sehnen, Hilfspolygone |
| Musterlinie | das eigentliche Muster |

Jede Rolle hat Farbe, Strichstärke, Deckkraft, Strichelung und Sichtbarkeit; alles steht in der Varianten-JSON.

## Tests

```bat
gradlew.bat test
```
