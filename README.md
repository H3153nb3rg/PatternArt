# PatternArt

Werkzeug zur Erstellung islamischer und persischer geometrischer Muster für den Druck (A2, 360 dpi), als Linien- oder Flächengrafik, mit Export als PNG, TIFF und SVG sowie dem Zeichenprozess als Video.

Konzept und Entscheidungen stehen im Projektdokument; dieser Stand umfasst **Phase 1 (Grundgerüst)**, **Phase 2 (Variantenvielfalt)** und **Phase 3 (Flächengrafik und Bänder)**.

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
| Girih: Zehnecke und Sechsecke | Hankin | 10er-Muster mit großen Zehnecken, Grundlage von Tan David / Rustem Pasa und Yazd |
| 16-Ecke und Achtecke | Hankin | 16er-Sterne mit 8er-Sternen, maurischer Stil |
| 24-Ecke und Dreiecksfelder | Hankin | 24er-Sterne und -Rosetten im Sechseckgitter |
| 24-Ecke und Zwölfecke | Hankin | 24er-Rosetten mit 12er-Sternen, marokkanische Zellij |

Bei der Hankin-Methode starten an jeder Kantenmitte zwei Strahlen unter dem **Kontaktwinkel** zur Kante; wo sie sich treffen, entsteht die Musterlinie. Der **Kontaktabstand** teilt den Startpunkt in zwei Punkte: positiv laufen die Linien an der Kante auseinander, negativ kreuzen sie sich kurz dahinter und bilden die kleinen Rauten, die viele osmanische und persische Muster haben. Die Zwischenfelder jeder Kachelung (Quadrate, Dreiecke, Fliegen, ...) werden automatisch berechnet; bei den 10er-Kachelungen werden sie in die fünf Girih-Kacheln zerlegt (Zehneck, Fünfeck, langes Sechseck, Fliege, Raute).

- **Drehung:** Die beiden Strahlen einer Kante bekommen Kontaktwinkel + Drehung und Kontaktwinkel − Drehung. Die Sterne werden dadurch windradartig gedreht (Mashhad twist).
- **Rosette:** In regelmäßigen Feldern ab dem Achteck entsteht eine Rosette nach A. J. Lee: ein Kranz sechseckiger Blätter um einen Innenstern. Der Wert ist die Länge der Blattseite im Verhältnis zum Strahl; 0 schaltet die Rosette aus. Rosetten brauchen kleinere Kontaktwinkel (beim Zehneck unter 72°), sonst bleibt der Stern.

## Stilvorlagen

Startvarianten für historische Stile, zum Weiterregeln. Sie treffen den Charakter eines Stils, sie sind keine Nachbildungen bestimmter Bauwerke.

| Vorlage | Grundlage |
| --- | --- |
| Tan David / Rustem Pasa | Zehnecke und Sechsecke, 54°, Kontaktabstand −0,20, Iznik-Farben |
| Kukeldash-Madrasa | Girih aus Zehnecken und Fliegen, timuridische Farben |
| Nodir-Devon-Begi-Madrasa | 10er-Sterne mit Farbzone um die Rosetten |
| Dekagonale Pandschara | Holzgitter: Bänder als Stege, Felder als Durchbrüche (Palette `gitter`) |
| Sikandra | 8er-Sterne, weiße Marmorbänder auf rotem Sandstein |
| Plus Mashhad twist | 8er-Sterne und Kreuze mit Drehung 10° |
| Samarkand | 12er-Rosetten nach Lee |
| Banding Mashhad | breite Bänder um 16er-Rosetten; Über-unter-Flechtung folgt in Phase 5 |
| Grid pattern (Tony Lee) | Zwölfeckraster mit sichtbaren Konstruktionslinien |
| Dekagonales Raster, Yazd | 10er-Rosetten nach Lee |
| Mausoleum Moulay Ismail | 24er-Rosetten nach Lee mit 12er-Sternen, Zellij-Farben |
| Maurische 16er-Rosette | 16er-Rosetten nach Lee mit 8er-Sternen, Zellij-Farben |

In der Vorschau wählt der Knopf **Stilvorlage** die nächste Vorlage. Als Dateien liegen sie unter `variants\stile\`. Das Stilblatt mit allen Vorlagen:

```bat
gradlew.bat stilblatt
```

schreibt `output\stilblatt.png` und erzeugt die JSON-Dateien neu. Extended Yazd mit Wirbeln und Schlaufen braucht gekrümmte Linien und kommt in Phase 6.

## Darstellung

| Darstellung | Inhalt |
| --- | --- |
| Linien | Linien mit Farbe je Rolle (Gitter, Kreise, Hilfslinien, Muster) |
| Fläche | Felder gefärbt nach Formklasse, darüber feine Musterlinien |
| Fläche mit Bändern | Felder plus flache Bänder mit Kontur, wie bei Zellij |

Die Felder werden aus den Musterlinien berechnet. Felder gleicher Form bekommen dieselbe Farbe, benachbarte Formklassen möglichst verschiedene.

**Paletten:** `zellij` (Kobalt, Smaragd, Ocker, Orange, Türkis, Schwarz, weiße Bänder), `isfahan` (Kobalt, Türkis, Ocker, Weiß), `erde` (Oliv, Ocker, Braun, Sand, Lavendel als Zonenfarbe), `sandstein` (roter Sandstein, weißer Marmor), `timuriden` (Türkis, Kobalt, Weiß auf Ziegel), `iznik` (Kobalt, Türkis, Tomatenrot, Grün auf Weiß), `gitter` (Holzstege, dunkle Durchbrüche, für Fläche mit Bändern), `blau-weiss` (Thatta), `marmor` (Pietra dura, Itimad-ud-Daula), `gold-lapis` (mamlukische Koran-Illumination) sowie `harmonisch`: aus einem Grundton im Farbraum OKLCH mit den Schemata analog, komplementär, triadisch oder Ton-in-Ton.

**Farbzone:** Felder um jede 2., 3. oder 4. Rosette bekommen die Zonenfarben der Palette, mit weichem Übergang nach außen.

## Bedienung der Vorschau

Rechts sind Knöpfe und Regler: Stilvorlage, Mustertyp, Kontaktwinkel, Kontaktabstand, Drehung, Rosette, Rapporte, Strichstärke, Darstellung, Palette, Farbschema, Grundton, Bandbreite, Bandkontur, Farbzone, Zonenradius, Stil, Ebenen, Format, Zufall, Variantenblatt, Speichern, Öffnen, Export. Es werden nur die Regler gezeigt, die zur gewählten Darstellung passen.

| Taste | Wirkung |
| --- | --- |
| `n` | nächster Mustertyp |
| Pfeil links / rechts | Kontaktwinkel −/+ 0,5° |
| `k` | Achter-Stern: {8/2} oder {8/3} |
| `+` / `-` | Rapporte über die Breite mehr / weniger |
| `1` bis `4` | Stil: Konstruktion, Muster, Gold, Türkis |
| `g` `c` `h` `m` | Ebenen ein/aus: Gitter, Kreise, Hilfslinien, Musterlinien |
| `q` | Hoch- oder Querformat |
| `f` | Darstellung: Linien, Fläche, Fläche mit Bändern |
| `l` | nächste Palette |
| `z` | Farbzone: aus, jede 2., 3., 4. Rosette |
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
