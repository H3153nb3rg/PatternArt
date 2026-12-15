package patternart.core.io;

import patternart.core.construct.HankinConstruction;
import patternart.core.fill.RenderMode;
import patternart.core.render.Style;

import java.util.List;
import java.util.function.Consumer;

/**
 * Startvarianten für historische Stile. Sie sind Ausgangspunkte zum Weiterregeln, keine Nachbildungen
 * bestimmter Bauwerke: Kachelung, Kontaktwinkel, Rosette, Drehung und Palette treffen den Charakter des Stils.
 */
public final class StylePresets {

    private StylePresets() {
    }

    /**
     * Eine Stilvorlage.
     *
     * @param id    Kennung, auch Dateiname unter {@code variants/stile/}
     * @param label Anzeigename
     * @param note  woran sich die Vorlage orientiert
     */
    public record Preset(String id, String label, String note, Consumer<Variant> setup) {

        /** Neue, vollständig aufgelöste Variante dieses Stils. */
        public Variant load() {
            Variant v = new Variant();
            v.name = "stil-" + id;
            v.generator = HankinConstruction.ID;
            v.contactOffset = 0;
            v.landscape = true;
            v.style = Style.pattern();
            setup.accept(v);
            v.fill.resolve();
            return v;
        }
    }

    public static List<Preset> all() {
        return List.of(
                new Preset("tan-david", "Tan David / Rustem Pasa",
                        "10er-Muster auf Zehnecken und langen Sechsecken, Doppellinien mit kleinen Rauten an jeder Kreuzung",
                        v -> {
                            v.tiling = "zehneck-sechseck";
                            v.contactAngle = 54;
                            v.contactOffset = -0.2;
                            v.columns = 3;
                            v.mode = RenderMode.MISCHUNG;
                            v.fill.paletteName = "iznik";
                            v.band.widthMm = 1.6;
                            v.band.contourMm = 0.25;
                        }),
                new Preset("kukeldash", "Kukeldash-Madrasa, Buchara",
                        "Girih aus Zehnecken und Fliegen, glasierte Fliesen auf Ziegel",
                        v -> {
                            v.tiling = "girih";
                            v.contactAngle = 72;
                            v.columns = 4;
                            v.mode = RenderMode.MISCHUNG;
                            v.fill.paletteName = "timuriden";
                            v.band.widthMm = 2.5;
                        }),
                new Preset("nodir-devon-begi", "Nodir-Devon-Begi-Madrasa, Buchara",
                        "10er-Sterne auf Zehnecken und Sechsecken mit hervorgehobenen Rosetten",
                        v -> {
                            v.tiling = "zehneck-sechseck";
                            v.contactAngle = 72;
                            v.columns = 3;
                            v.mode = RenderMode.MISCHUNG;
                            v.fill.paletteName = "timuriden";
                            v.band.widthMm = 3;
                            v.zone.enabled = true;
                            v.zone.every = 2;
                        }),
                new Preset("pandschara", "Dekagonale Pandschara",
                        "Holzgitter: 10er-Girih als Stege, Felder durchbrochen",
                        v -> {
                            v.tiling = "girih";
                            v.contactAngle = 54;
                            v.columns = 5;
                            v.mode = RenderMode.MISCHUNG;
                            v.fill.paletteName = "gitter";
                            v.band.widthMm = 3.5;
                            v.band.contourMm = 0.2;
                        }),
                new Preset("sikandra", "Sikandra, Akbar-Grab",
                        "8er-Sterne als weiße Marmorbänder auf rotem Sandstein",
                        v -> {
                            v.tiling = "achteck";
                            v.contactAngle = 67.5;
                            v.columns = 4;
                            v.mode = RenderMode.MISCHUNG;
                            v.fill.paletteName = "sandstein";
                            v.band.widthMm = 4;
                            v.band.contourMm = 0.3;
                        }),
                new Preset("mashhad-twist", "Plus Mashhad twist",
                        "8er-Sterne und Kreuze mit gedrehten Spitzen (Drehung 10°)",
                        v -> {
                            v.tiling = "achteck";
                            v.contactAngle = 67.5;
                            v.twist = 10;
                            v.columns = 4;
                            v.mode = RenderMode.MISCHUNG;
                            v.fill.paletteName = "isfahan";
                            v.band.widthMm = 2.5;
                        }),
                new Preset("samarkand", "Samarkand",
                        "12er-Rosetten nach Lee, timuridische Farben",
                        v -> {
                            v.tiling = "zwoelfeck";
                            v.contactAngle = 50;
                            v.rosette = 1;
                            v.columns = 3;
                            v.mode = RenderMode.MISCHUNG;
                            v.fill.paletteName = "timuriden";
                            v.band.widthMm = 2;
                        }),
                new Preset("mashhad-band", "Banding Mashhad",
                        "breite Flechtbänder um 16er-Rosetten, über/unter mit dezentem Schatten",
                        v -> {
                            v.tiling = "sechzehn";
                            v.contactAngle = 72;
                            v.columns = 3;
                            v.mode = RenderMode.MISCHUNG;
                            v.fill.paletteName = "isfahan";
                            v.band.widthMm = 3;
                            v.band.contourMm = 0.4;
                            v.band.interlace = true;
                        }),
                new Preset("tony-lee", "Grid pattern (Tony Lee)",
                        "Muster aus dem Polygonraster, Raster und Hilfslinien sichtbar",
                        v -> {
                            v.tiling = "zwoelfeck";
                            v.contactAngle = 60;
                            v.columns = 3;
                            v.mode = RenderMode.LINIEN;
                            v.style = Style.construction();
                        }),
                new Preset("yazd", "Dekagonales Raster, Yazd",
                        "10er-Rosetten nach Lee auf Zehnecken und Sechsecken",
                        v -> {
                            v.tiling = "zehneck-sechseck";
                            v.contactAngle = 54;
                            v.rosette = 1;
                            v.columns = 3;
                            v.mode = RenderMode.MISCHUNG;
                            v.fill.paletteName = "isfahan";
                            v.band.widthMm = 2;
                        }),
                new Preset("moulay-ismail", "Mausoleum Moulay Ismail, Meknès",
                        "24er-Rosetten nach Lee mit 12er-Sternen, Zellij-Farben",
                        v -> {
                            v.tiling = "vierundzwanzig-zwoelf";
                            v.contactAngle = 60;
                            v.rosette = 1;
                            v.columns = 2;
                            v.mode = RenderMode.MISCHUNG;
                            v.fill.paletteName = "zellij";
                            v.band.widthMm = 2;
                        }),
                new Preset("maurisch-16", "Maurische 16er-Rosette",
                        "16er-Rosetten nach Lee mit 8er-Sternen, Zellij-Farben",
                        v -> {
                            v.tiling = "sechzehn";
                            v.contactAngle = 60;
                            v.rosette = 0.9;
                            v.columns = 3;
                            v.mode = RenderMode.MISCHUNG;
                            v.fill.paletteName = "zellij";
                            v.band.widthMm = 2.5;
                        }),
                new Preset("yazd-schleifen", "Extended Yazd mit Schwüngen und Schleifen",
                        "10er-Muster auf Zehnecken und langen Sechsecken, geschwungene Flechtbänder mit Schleifen an den Spitzen",
                        v -> {
                            v.tiling = "zehneck-sechseck";
                            v.contactAngle = 54;
                            v.swirl = 0.25;
                            v.loop = 0.4;
                            v.columns = 2.5;
                            v.mode = RenderMode.MISCHUNG;
                            v.fill.paletteName = "iznik";
                            v.band.widthMm = 2.5;
                            v.band.interlace = true;
                        }),
                new Preset("umayyad", "Umayyaden-Moschee, Damaskus",
                        "Sechsersterne mit überlappenden Kreisen, geflochten, Gold auf Lapis",
                        v -> {
                            v.tiling = "sechseck";
                            v.contactAngle = 60;
                            v.circle = 0.8;
                            v.columns = 4;
                            v.mode = RenderMode.MISCHUNG;
                            v.fill.paletteName = "gold-lapis";
                            v.band.widthMm = 2.5;
                            v.band.interlace = true;
                        }),
                new Preset("kairouan", "Große Moschee von Kairouan",
                        "überlappende Kreise auf dem Quadratraster, geflochten",
                        v -> {
                            v.tiling = "quadrat";
                            v.contactAngle = 45;
                            v.circle = 1.38;
                            v.circleOnly = true;
                            v.columns = 5;
                            v.mode = RenderMode.MISCHUNG;
                            v.fill.paletteName = "sandstein";
                            v.band.widthMm = 2.5;
                            v.band.interlace = true;
                        }),
                new Preset("kharraqan", "Osttürme von Kharraqan",
                        "Ziegelrelief: Achtersterne aus hellen geschnittenen Ziegeln auf Läuferverband, alles in gebranntem Ton",
                        v -> {
                            v.tiling = "achteck";
                            v.contactAngle = 67.5;
                            v.columns = 4;
                            v.mode = RenderMode.MISCHUNG;
                            v.fill.paletteName = "ziegel";
                            v.band.widthMm = 4;
                            v.band.contourMm = 0;
                            v.brick.kind = "ziegel";
                            v.brick.lengthMm = 24;
                            v.brick.heightMm = 6;
                        }),
                new Preset("mustansiriya", "Mustansiriya, Bagdad",
                        "geschnittener Ziegel: 12er-Sterne als Flechtband aus Ziegelstücken über Läuferverband",
                        v -> {
                            v.tiling = "zwoelfeck";
                            v.contactAngle = 70;
                            v.columns = 3;
                            v.mode = RenderMode.MISCHUNG;
                            v.fill.paletteName = "ziegel";
                            v.band.widthMm = 5;
                            v.band.contourMm = 0.3;
                            v.band.interlace = true;
                            v.brick.kind = "ziegel";
                            v.brick.lengthMm = 20;
                            v.brick.heightMm = 5;
                        }),
                new Preset("herat-bannai", "Freitagsmoschee Herat (Banna'i)",
                        "Banna'i: das Muster ganz aus quadratischen Ziegelköpfen gesetzt, Bänder türkis glasiert, Felder Kobalt und Ton",
                        v -> {
                            v.tiling = "achteck";
                            v.contactAngle = 67.5;
                            v.columns = 4;
                            v.mode = RenderMode.MISCHUNG;
                            v.fill.paletteName = "bannai";
                            v.band.widthMm = 5;
                            v.brick.kind = "bannai";
                            v.brick.bond = "stapel";
                            v.brick.lengthMm = 4.5;
                            v.brick.heightMm = 4.5;
                            v.brick.jointMm = 0.8;
                        }),
                new Preset("bibi-jawindi", "Grab der Bibi Jawindi, Uch Sharif",
                        "Ziegelbau mit blau-weiß glasierten Ziegeln: Sternfelder im Läuferverband, feine Musterlinien",
                        v -> {
                            v.tiling = "achteck";
                            v.contactAngle = 60;
                            v.columns = 3;
                            v.mode = RenderMode.FLAECHE;
                            v.fill.paletteName = "blau-weiss";
                            v.brick.kind = "ziegel";
                            v.brick.lengthMm = 18;
                            v.brick.heightMm = 6;
                            v.brick.jointColor = "#E9E4D8";
                        }),
                new Preset("darwish-ablaq", "Darwish-Pascha-Moschee, Damaskus (Ablaq)",
                        "Ablaq: Steinlagen in Ocker und Schwarz, darüber ein weißes Flechtband aus 8er-Sternen",
                        v -> {
                            v.tiling = "achteck";
                            v.contactAngle = 72;
                            v.columns = 3;
                            v.mode = RenderMode.MISCHUNG;
                            v.fill.paletteName = "blau-weiss";
                            v.band.widthMm = 4;
                            v.band.contourMm = 0.4;
                            v.band.interlace = true;
                            v.brick.kind = "ablaq";
                            v.brick.lengthMm = 48;
                            v.brick.heightMm = 14;
                            v.brick.ablaqCourses = 1;
                            v.brick.stoneLight = "#D7B46E";
                            v.brick.stoneDark = "#2B2826";
                            v.brick.jointColor = "#C8BFA8";
                            v.brick.variation = 0.05;
                        }),
                new Preset("mamluk-koran", "Mamlukischer Koran, Frontispiz",
                        "Zentralkomposition: 16er-Rosette im Medaillon, Viertelrosetten in den Ecken, Flechtbänder im Grund, doppelter Rahmen, Gold auf Lapis",
                        v -> {
                            v.tiling = "sechzehn";
                            v.contactAngle = 60;
                            v.rosette = 0.9;
                            v.columns = 1.5;
                            v.landscape = false;
                            v.mode = RenderMode.MISCHUNG;
                            v.fill.paletteName = "gold-lapis";
                            v.band.widthMm = 3;
                            v.band.interlace = true;
                            v.composition.central = true;
                            v.composition.shape = "kreis";
                            v.composition.radius = 0.8;
                            v.composition.corner = 0.45;
                            v.composition.frameMm = 18;
                            v.composition.innerFrameMm = 7;
                            v.composition.background = true;
                        }),
                new Preset("chellah-sebka", "Chellah, Rabat (Sebka-Netz)",
                        "Rautennetz aus geschwungenen Linien, angenähert an die Sebka; echte Vielpassbögen folgen nicht",
                        v -> {
                            v.tiling = "quadrat";
                            v.contactAngle = 45;
                            v.swirl = 0.5;
                            v.columns = 6;
                            v.mode = RenderMode.MISCHUNG;
                            v.fill.paletteName = "sandstein";
                            v.band.widthMm = 2.5;
                            v.band.interlace = true;
                        }));
    }

    public static Preset byId(String id) {
        return all().stream().filter(p -> p.id().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unbekannte Stilvorlage: " + id));
    }
}
