package patternart.desktop;

import patternart.core.io.Variant;
import patternart.core.io.VariantIO;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Export ohne Oberfläche.
 *
 * <pre>gradlew export --args="variants/achter-stern.json [--png] [--tiff] [--dpi 360] [--out output]"</pre>
 * Ohne Formatangabe werden PNG und TIFF geschrieben.
 */
public final class ExportCli {

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.err.println("Aufruf: ExportCli <variante.json> [--png] [--tiff] [--dpi N] [--out ordner]");
            System.exit(2);
        }
        Variant v = VariantIO.load(Path.of(args[0]));
        Path out = Path.of("output");
        List<RasterExporter.Format> formats = new ArrayList<>();
        for (int i = 1; i < args.length; i++) {
            switch (args[i]) {
                case "--png" -> formats.add(RasterExporter.Format.PNG);
                case "--tiff" -> formats.add(RasterExporter.Format.TIFF);
                case "--dpi" -> v.dpi = Integer.parseInt(args[++i]);
                case "--out" -> out = Path.of(args[++i]);
                default -> throw new IllegalArgumentException("Unbekannte Option: " + args[i]);
            }
        }
        if (formats.isEmpty()) {
            formats = List.of(RasterExporter.Format.PNG, RasterExporter.Format.TIFF);
        }
        long t0 = System.currentTimeMillis();
        List<Path> files = RasterExporter.export(v, out, formats.toArray(RasterExporter.Format[]::new));
        System.out.printf("Fertig in %.1f s:%n", (System.currentTimeMillis() - t0) / 1000.0);
        files.forEach(f -> System.out.println("  " + f));
    }
}
