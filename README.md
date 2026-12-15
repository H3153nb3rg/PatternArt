# PatternArt

Werkzeug zur Erstellung islamischer und persischer geometrischer Muster für den Druck (A2, 360 dpi), als Linien- oder Flächengrafik, mit Export als PNG, TIFF und SVG sowie dem Zeichenprozess als Video.

Konzept und Entscheidungen stehen im Projektdokument; dieser Stand umfasst **Phase 1 (Grundgerüst)**, **Phase 2 (Variantenvielfalt)** und **Phase 3 (Flächengrafik und Bänder)**.

## Aufbau

| Modul | Inhalt |
| --- | --- |
| `pattern-core` | Reines Java ohne Processing und ohne `java.awt`: Geometrie, planarer Graph, Kachelungen, Konstruktionen, Seitenlayout, Stile, Varianten-JSON, Zufallsvarianten. Kann später von der Android-App genutzt werden. |
| `pattern-desktop` | Processing-Vorschau mit Reglern und Tasten, Druckexport als PNG und TIFF über Java2D, SVG für den Stiftplotter, Variantenblatt. |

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
- **Schwung:** Die Musterlinien werden zu Kurven. Jede Linie verlässt die Kante um bis zu 45° gedreht und läuft in ihrer alten Richtung in die Spitze; über die Kante hinweg ergibt das eine S-Kurve ohne Knick. Negative Werte schwingen in die andere Richtung.
- **Schleifen:** An den Sternspitzen laufen die beiden Linien über die Spitze hinaus und sind durch einen Bogen verbunden, die Spitze wird zur Schleife mit rundem Kopf. Die Schleife bleibt im Feld, bei engen Feldern wird sie kleiner. Mit Flechtband legt sich die Linie in der Spitze über oder unter sich selbst.
- **Kreise:** Um jede Feldmitte ein Kreis, Radius im Verhältnis zum Umkreis des Feldes. Über 1 überlappen sich die Kreise benachbarter Felder; mit Flechtband werden sie verflochten. Der Knopf darunter schaltet zwischen „mit Sternlinien“ und „nur Kreise“.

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
| Banding Mashhad | breite Flechtbänder um 16er-Rosetten, über/unter mit dezentem Schatten |
| Grid pattern (Tony Lee) | Zwölfeckraster mit sichtbaren Konstruktionslinien |
| Dekagonales Raster, Yazd | 10er-Rosetten nach Lee |
| Mausoleum Moulay Ismail | 24er-Rosetten nach Lee mit 12er-Sternen, Zellij-Farben |
| Maurische 16er-Rosette | 16er-Rosetten nach Lee mit 8er-Sternen, Zellij-Farben |
| Extended Yazd mit Schwüngen und Schleifen | Zehnecke und Sechsecke, 54°, Schwung 0,25, Schleifen 0,4, Flechtband |
| Umayyaden-Moschee | Sechsersterne mit überlappenden Kreisen, geflochten, Gold auf Lapis |
| Große Moschee von Kairouan | nur Kreise auf dem Quadratraster, geflochten, Sandstein |
| Mamlukischer Koran, Frontispiz | Zentralkomposition: 16er-Rosette im Medaillon, Viertelrosetten in den Ecken, Bänder im Grund, Gold auf Lapis |
| Chellah (Sebka-Netz) | Rautennetz aus geschwungenen Linien; Annäherung, echte Vielpassbögen gibt es noch nicht |
| Osttürme von Kharraqan | Ziegelrelief: Achtersterne aus hellen geschnittenen Ziegeln auf Läuferverband |
| Mustansiriya, Bagdad | geschnittener Ziegel: 12er-Sterne als Flechtband aus Ziegelstücken |
| Freitagsmoschee Herat (Banna'i) | Muster ganz aus quadratischen Ziegelköpfen, Bänder türkis, Sterne kobalt |
| Grab der Bibi Jawindi | blau-weiß glasierte Ziegel in den Sternfeldern, Läuferverband |
| Darwish-Pascha-Moschee (Ablaq) | Steinlagen in Ocker und Schwarz, darüber ein weißes Flechtband |

In der Vorschau wählt der Knopf **Stilvorlage** die nächste Vorlage. Als Dateien liegen sie unter `variants\stile\`. Das Stilblatt mit allen Vorlagen:

```bat
gradlew.bat stilblatt
```

schreibt `output\stilblatt.png` und erzeugt die JSON-Dateien neu.

## Darstellung

| Darstellung | Inhalt |
| --- | --- |
| Linien | Linien mit Farbe je Rolle (Gitter, Kreise, Hilfslinien, Muster) |
| Fläche | Felder gefärbt nach Formklasse, darüber feine Musterlinien |
| Fläche mit Bändern | Felder plus flache Bänder mit Kontur, wie bei Zellij |

**Flechtband:** In der Darstellung „Fläche mit Bändern“ schaltet der Knopf „Flechtband“ (Taste `i`) die Über-unter-Flechtung ein. An jeder Kreuzung liegt abwechselnd das eine oder das andere Band oben, entlang jedes Bandes also immer über, unter, über. Dazu kommt ein dezenter Schattenwurf (Licht von oben links): die Bänder werfen einen weichen Schatten auf die Felder, und das obere Band an jeder Kreuzung auf das untere. Der Regler „Schatten“ stellt die Deckkraft ein, 0 schaltet ihn ab. Den Schatten gibt es nur beim Flechtband. In der JSON stehen die Werte unter `band`: `interlace`, `shadow`, `shadowMm` (Versatz), `shadowBlurMm` (Weichheit), `shadowOpacity`.

Die Felder werden aus den Musterlinien berechnet. Felder gleicher Form bekommen dieselbe Farbe, benachbarte Formklassen möglichst verschiedene.

**Paletten:** `zellij` (Kobalt, Smaragd, Ocker, Orange, Türkis, Schwarz, weiße Bänder), `isfahan` (Kobalt, Türkis, Ocker, Weiß), `erde` (Oliv, Ocker, Braun, Sand, Lavendel als Zonenfarbe), `sandstein` (roter Sandstein, weißer Marmor), `timuriden` (Türkis, Kobalt, Weiß auf Ziegel), `iznik` (Kobalt, Türkis, Tomatenrot, Grün auf Weiß), `gitter` (Holzstege, dunkle Durchbrüche, für Fläche mit Bändern), `blau-weiss` (Thatta), `marmor` (Pietra dura, Itimad-ud-Daula), `gold-lapis` (mamlukische Koran-Illumination) sowie `harmonisch`: aus einem Grundton im Farbraum OKLCH mit den Schemata analog, komplementär, triadisch oder Ton-in-Ton.

**Farbzone:** Felder um jede 2., 3. oder 4. Rosette bekommen die Zonenfarben der Palette, mit weichem Übergang nach außen.

## Ziegeldarstellung

Der Knopf **Ziegel** setzt die Grafik als Mauerwerk. Er funktioniert mit jeder Darstellung und jeder Vorlage.

| Ziegel | Wirkung |
| --- | --- |
| Mauerverband | Ziegel mit Fugen als Grund. Felder werden zu glasierten Ziegeln in ihrer Feldfarbe (bei „Fläche“), Bänder liegen als geschnittene Ziegel mit Querfugen darüber, Linien bleiben Linien. |
| Banna'i | Das Muster wird ganz aus Ziegeln gesetzt: jeder Ziegel bekommt die Farbe der Stelle, an der seine Mitte liegt. Musterlinien werden in Bandbreite zu Reihen glasierter Ziegel; der Regler **Bandbreite** gilt hier in jeder Darstellung. Mit kleinen, quadratischen Ziegeln im Stapelverband am typischsten. |
| Ablaq | Steinlagen in zwei wechselnden Farben als Grund, darüber Bänder oder Linien. Felder bleiben ungefärbt. |

- **Verband:** Läufer (halber Versatz), Drittelversatz oder Stapel (Fugen übereinander)
- **Ziegellänge**, **Lagenhöhe** und **Fuge** in mm, gemessen auf dem Blatt
- In der JSON unter `brick`: `kind` (`aus`, `ziegel`, `bannai`, `ablaq`), `bond`, `lengthMm`, `heightMm`, `jointMm`, `variation` (Farbschwankung von Ziegel zu Ziegel), `brickColor`, `jointColor`, `stoneLight`, `stoneDark`, `ablaqCourses` (Lagen je Farbe), `bandJoints` (Querfugen auf Bändern)
- Neue Paletten: `ziegel` (gebrannter Ton in Ton, Bänder heller) und `bannai` (Ziegel mit Türkis und Kobalt)
- **Plotter-SVG:** Mauerverband und Ablaq bekommen eine Ebene „Mauerwerk“ mit allen Fugen, die unter Bändern ausgespart sind; Banna'i eine Ebene „Glasierte Ziegel“ mit dem Umriss jedes glasierten Ziegels statt der Musterlinien
- Schatten gibt es weiterhin nur beim Flechtband

## Zentralkomposition

Statt die ganze Seite mit Rapporten zu füllen, setzt **Komposition: Medaillon mit Rahmen** eine große Rosette in die Seitenmitte, wie auf mamlukischen Koran-Frontispizen. Die größte regelmäßige Fläche der Kachelung (etwa das 16-Eck) liegt dann genau in der Mitte; **Rapporte** bestimmt, wie groß sie wird.

- **Medaillon:** Kreis oder Vieleck in der Form der Mittelrosette. Der Regler gibt den Radius im Verhältnis zur halben kürzeren Seite im Rahmen an.
- **Eckmedaillons:** Viertelkreise in den Rahmenecken, Radius im Verhältnis zum Medaillon, 0 = keine.
- **Rahmen:** doppelter Rahmen im Abstand vom Rand in mm, 0 = keiner.
- **Fond:** leer oder mit Muster. Mit Muster laufen die Bänder auch im Grund weiter, farbige Felder gibt es nur in Medaillon und Ecken. Der Knopf „Medaillon“ wechselt reihum Kreis, Vieleck, Kreis mit Fond, Vieleck mit Fond.

Umrisse und Rahmen werden als Musterlinien gezeichnet, also als Bänder, geflochten und im Video. In der JSON stehen die Werte unter `composition`.

## Bedienung der Vorschau

Rechts sind Knöpfe und Regler: Stilvorlage, Mustertyp, Kontaktwinkel, Kontaktabstand, Drehung, Rosette, Schwung, Schleifen, Kreise, Komposition, Medaillon, Eckmedaillons, Rahmen, Rapporte, Strichstärke, Darstellung, Palette, Farbschema, Grundton, Bandbreite, Bandkontur, Flechtband, Schatten, Farbzone, Zonenradius, Ziegel, Verband, Ziegellänge, Lagenhöhe, Fuge, Stil, Ebenen, Format, Zufall, Variantenblatt, Speichern, Öffnen, Export, Export SVG (Plotter). Es werden nur die Regler gezeigt, die zur gewählten Darstellung passen. Passt nicht alles auf den Bildschirm, lässt sich die Leiste mit dem Mausrad verschieben.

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
| `i` | Flechtband ein/aus (bei Fläche mit Bändern) |
| `r` / `R` | Zufallsvariante: gleicher Typ / alles |
| `v` | Variantenblatt (4 × 4) |
| `s` / `o` | Variante speichern / öffnen |
| `p` / `t` / `e` | Export PNG / TIFF / beides |
| `x` | Export SVG für den Stiftplotter |
| `w` | Video vom Zeichenprozess |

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

## SVG für den Stiftplotter

```bat
gradlew.bat export --args="variants\stile\mamluk-koran.json --svg"
gradlew.bat export --args="variants\stile\mamluk-koran.json --svg --pen 0.5 --out D:\Plotter"
```

In der Vorschau: Knopf **Export SVG (Plotter)** oder Taste `x`. Geschrieben wird `<name>-<zeit>-plotter.svg` mit der Varianten-JSON daneben.

- Einfarbig schwarz, in Millimetern (`width="420mm"` usw.), Seite wie beim Druck
- Jede sichtbare Linienrolle ist eine eigene Ebene (Inkscape-Ebenen: Grundgitter, Konstruktionskreis, Hilfslinie, Musterlinie bzw. Bänder). So lässt sich jede Ebene mit einem anderen Stift oder gar nicht plotten.
- **Bänder** werden als Umrisslinien ausgegeben. Flache Bänder verschmelzen an Kreuzungen; beim Flechtband laufen die Ränder des oberen Bandes durch, die des unteren enden an ihm. Felder, Farben und Schatten gibt es im Plot nicht.
- Bei **Fläche** ohne Bänder werden die Musterlinien (die Feldgrenzen) geplottet, auch wenn sie in der Vorschau ausgeblendet sind
- Gestrichelte Hilfslinien werden in echte Striche zerlegt, Kreise in feine Vielecke (höchstens 0,01 mm Abweichung)
- Für kurze Plotzeiten: doppelte und überlappende Linien (z. B. Kachelkanten) werden nur einmal gezeichnet, Strecken zu Linienzügen verkettet und die Züge so geordnet, dass der Stift wenig leer fährt. Linien auf dem Blattrand entfallen.
- `--pen` setzt nur die Strichbreite der Ansicht am Bildschirm (Standard 0,3 mm); der Plotter zeichnet mit dem eingelegten Stift
- Nach dem Export stehen Zahl der Linienzüge, Zeichenweg und Leerfahrt in der Statuszeile bzw. Konsole, z. B. Mamluk-Koran A2: 228 Züge, 28,6 m Zeichenweg, 3,2 m Leerfahrt

## Video vom Zeichenprozess

```bat
gradlew.bat video --args="variants\stile\tan-david.json"
gradlew.bat video --args="variants\stile\samarkand.json --sekunden 30 --zoom 2"
```

Das Video zeigt, wie die Grafik entsteht: erst das Gitter, dann die Inkreise, die Hilfsstrahlen und zuletzt die Musterlinien, jeweils von der Bildmitte nach außen. Am Ende wird die fertige Grafik (mit Feldern und Bändern) übergeblendet und bleibt einige Sekunden stehen.

- Full HD 1920 × 1080, 30 Bilder je Sekunde, H.264 als MP4, ohne Ton
- Einstellungen stehen in der Varianten-JSON unter `video`: Dauer (`seconds`, Standard 20), Standbild am Ende (`holdSeconds`, 3), `fps`, Größe und `zoom` (1 = größter 16:9-Ausschnitt der Seite, 2 = halbe Breite usw., immer mittig)
- In der Vorschau: Regler **Videodauer** und **Videoausschnitt**, Knopf **Video** oder Taste `w`
- `--bilder` schreibt statt des Videos die Einzelbilder als PNG
- Braucht **ffmpeg**: unter Windows `winget install ffmpeg`. Liegt ffmpeg nicht im Suchpfad, den Pfad in der Umgebungsvariable `PATTERNART_FFMPEG` angeben. Ohne ffmpeg schreibt das Programm Einzelbilder.
- 20 Sekunden Video brauchen etwa 10 bis 15 Sekunden Rechenzeit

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
