# PatternArt

Werkzeug zur Erstellung islamischer und persischer geometrischer Muster für den Druck (A2, 360 dpi), als Linien- oder Flächengrafik, mit Export als PNG, TIFF und SVG sowie dem Zeichenprozess als Video.

Konzept und Entscheidungen stehen im Projektdokument; dieser Stand ist **Phase 1: Grundgerüst**.

## Aufbau

| Modul | Inhalt |
| --- | --- |
| `pattern-core` | Reines Java ohne Processing und ohne `java.awt`: Geometrie, Konstruktionen, Seitenlayout, Stile, Varianten-JSON. Kann später von der Android-App genutzt werden. |
| `pattern-desktop` | Processing-Vorschau mit Tastatursteuerung, Druckexport als PNG und TIFF über Java2D. |

## Voraussetzungen

- Java 17 oder neuer (getestet mit 21)
- Sonst nichts: Gradle und Processing werden über den Wrapper geladen.

## Starten (Windows)

```bat
gradlew.bat run
gradlew.bat run --args="variants\achter-stern-gold.json"
```

Unter Linux und macOS `./gradlew` statt `gradlew.bat`.

### Tasten in der Vorschau

| Taste | Wirkung |
| --- | --- |
| `k` | Stern {8/2} oder {8/3} |
| `+` / `-` | Rapporte über die Breite mehr / weniger |
| `1` bis `4` | Stil: Konstruktion, Muster, Gold, Türkis |
| `g` `c` `h` `m` | Ebenen ein/aus: Gitter, Kreise, Hilfslinien, Musterlinien |
| `[` / `]` | Musterlinie dünner / dicker (0,1 mm) |
| `q` | Hoch- oder Querformat |
| `s` | Variante als JSON speichern (`output/`) |
| `o` | Variante öffnen |
| `p` / `t` / `e` | Export PNG / TIFF / beides (`output/`) |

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
