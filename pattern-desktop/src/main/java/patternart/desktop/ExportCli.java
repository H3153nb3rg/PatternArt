package patternart.desktop;

import patternart.core.io.Variant;
import patternart.core.io.VariantIO;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Export ohne Oberfläche.
 *
 * <pre>gradlew export --args="variants/achter-stern.json [--png] [--tiff] [--svg] [--pen 0.3] [--dpi 360] [--out output]"</pre>
 * Ohne Formatangabe werden PNG und TIFF geschrieben. {@code --svg} schreibt die einfarbige SVG für den Stiftplotter,
 * {@code --pen} legt deren Strichbreite in mm fest.
 */
public final class ExportCli {

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.err.println("Aufruf: ExportCli <variante.json> [--png] [--tiff] [--svg] [--pen mm] [--dpi N] [--out ordner]");
            System.exit(2);
        }
        Variant v = VariantIO.load(Path.of(args[0]));
        Path out = Path.of("output");
        List<RasterExporter.Format> formats = new ArrayList<>();
        boolean svg = false;
        double pen = PlotExporter.DEFAULT_PEN_MM;
        for (int i = 1; i < args.length; i++) {
            switch (args[i]) {
                case "--png" -> formats.add(RasterExporter.Format.PNG);
                case "--tiff" -> formats.add(RasterExporter.Format.TIFF);
                case "--svg" -> svg = true;
                case "--pen" -> pen = Double.parseDouble(args[++i]);
                case "--dpi" -> v.dpi = Integer.parseInt(args[++i]);
                case "--out" -> out = Path.of(args[++i]);
                default -> throw new IllegalArgumentException("Unbekannte Option: " + args[i]);
            }
        }
        if (formats.isEmpty() && !svg) {
            formats = List.of(RasterExporter.Format.PNG, RasterExporter.Format.TIFF);
        }
        long t0 = System.currentTimeMillis();
        List<Path> files = new ArrayList<>();
        if (!formats.isEmpty()) {
            files.addAll(RasterExporter.export(v, out, formats.toArray(RasterExporter.Format[]::new)));
        }
        if (svg) {
            PlotExporter.Result r = PlotExporter.export(v, out, pen);
            System.out.println(r.summary());
            files.add(r.svg());
        }
        System.out.printf("Fertig in %.1f s:%n", (System.currentTimeMillis() - t0) / 1000.0);
        files.forEach(f -> System.out.println("  " + f));
    }
}
