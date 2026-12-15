package patternart.desktop;

import patternart.core.io.Variant;
import patternart.core.io.VariantIO;
import patternart.core.plot.SvgPlot;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Schreibt die einfarbige SVG für den Stiftplotter und die Varianten-JSON daneben. */
public final class PlotExporter {

    /** Strichbreite in der SVG; für den Plotter ohne Bedeutung, nur für die Ansicht am Bildschirm. */
    public static final double DEFAULT_PEN_MM = 0.3;

    /** Ergebnis: Datei und Kennzahlen für den Plotter. */
    public record Result(Path svg, SvgPlot.Plot plot) {

        public String summary() {
            return String.format(Locale.GERMAN, "%s: %d Linienzüge, %.1f m Zeichenweg, %.1f m Leerfahrt",
                    svg.getFileName(), plot.pathCount(), plot.drawMm() / 1000, plot.travelMm() / 1000);
        }
    }

    private PlotExporter() {
    }

    public static Result export(Variant v, Path outDir, double penMm) throws IOException {
        Files.createDirectories(outDir);
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        String base = RasterExporter.sanitize(v.name) + "-" + stamp;
        SvgPlot.Plot plot = SvgPlot.build(v.scene(), v.appearance());
        Path file = outDir.resolve(base + "-plotter.svg");
        try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            SvgPlot.write(plot, v.name == null ? "muster" : v.name, penMm, w);
        }
        VariantIO.save(v, outDir.resolve(base + ".json"));
        return new Result(file, plot);
    }
}
