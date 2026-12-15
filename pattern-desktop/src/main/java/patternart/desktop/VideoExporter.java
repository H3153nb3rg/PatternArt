package patternart.desktop;

import patternart.core.io.Variant;
import patternart.core.io.VariantIO;
import patternart.core.model.Scene;
import patternart.core.render.SceneRenderer;
import patternart.core.video.DrawingTimeline;
import patternart.core.video.VideoSettings;
import patternart.core.video.Viewport;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Video vom Zeichenprozess: Einzelbilder in Java2D, kodiert mit ffmpeg als MP4 (H.264, ohne Ton).
 *
 * <p>ffmpeg wird über {@code -Dpatternart.ffmpeg=...}, die Umgebungsvariable {@code PATTERNART_FFMPEG} oder den
 * Suchpfad gefunden. Fehlt es, werden die Einzelbilder als PNG geschrieben.</p>
 */
public final class VideoExporter {

    private VideoExporter() {
    }

    /** Ergebnis: das Video oder der Ordner mit Einzelbildern, dazu die Varianten-JSON. */
    public record Result(Path output, Path json, boolean frames) {
    }

    /** Rendert ein Einzelbild; t zwischen 0 und 1 ist die Zeichenzeit, darüber Standbild. */
    public static final class FrameRenderer {
        private final VideoSettings settings;
        private final DrawingTimeline timeline;
        private final BufferedImage finalImage;

        public FrameRenderer(Variant v) {
            this.settings = v.video;
            Scene scene = v.scene();
            Viewport view = Viewport.of(scene.widthMm(), scene.heightMm(), settings.widthPx, settings.heightPx, settings.zoom);
            this.timeline = new DrawingTimeline(scene, v.style, view);
            this.finalImage = newImage();
            Graphics2D g = finalImage.createGraphics();
            try {
                SceneRenderer.render(scene, v.appearance(), canvas(g), view.pxPerMm(), view.offsetX(), view.offsetY(), 1.0);
            } finally {
                g.dispose();
            }
        }

        public int frameCount() {
            return settings.totalFrames();
        }

        public DrawingTimeline timeline() {
            return timeline;
        }

        /** Zeichnet Bild Nummer {@code frame} in {@code img} (gleiches Format wie {@link #newImage()}). */
        public void render(int frame, BufferedImage img) {
            Graphics2D g = img.createGraphics();
            try {
                int n = settings.drawFrames();
                if (frame >= n) {
                    g.drawImage(finalImage, 0, 0, null);
                    return;
                }
                double t = n <= 1 ? 1 : (double) frame / (n - 1);
                timeline.draw(t, canvas(g));
                double a = timeline.finishAlpha(t);
                if (a > 0) {
                    g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) a));
                    g.drawImage(finalImage, 0, 0, null);
                }
            } finally {
                g.dispose();
            }
        }

        public BufferedImage newImage() {
            return new BufferedImage(settings.widthPx, settings.heightPx, BufferedImage.TYPE_3BYTE_BGR);
        }

        private Java2DCanvas canvas(Graphics2D g) {
            return new Java2DCanvas(g, new Rectangle2D.Double(0, 0, settings.widthPx, settings.heightPx));
        }
    }

    /** Pfad zu ffmpeg oder {@code null}, wenn keines gefunden wird. */
    public static String findFfmpeg() {
        List<String> candidates = new ArrayList<>();
        String prop = System.getProperty("patternart.ffmpeg");
        if (prop != null) {
            candidates.add(prop);
        }
        String env = System.getenv("PATTERNART_FFMPEG");
        if (env != null) {
            candidates.add(env);
        }
        candidates.add("ffmpeg");
        for (String c : candidates) {
            try {
                Process p = new ProcessBuilder(c, "-version").redirectErrorStream(true).start();
                p.getInputStream().readAllBytes();
                if (p.waitFor() == 0) {
                    return c;
                }
            } catch (IOException e) {
                // nicht vorhanden, nächster Kandidat
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            }
        }
        return null;
    }

    /**
     * Schreibt das Video nach {@code outDir}.
     *
     * @param forceFrames immer Einzelbilder statt MP4
     * @param progress    erhält die Nummer des fertigen Bildes, darf {@code null} sein
     */
    public static Result export(Variant v, Path outDir, boolean forceFrames, IntConsumer progress)
            throws IOException, InterruptedException {
        Files.createDirectories(outDir);
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        String base = v.name + "-video-" + stamp;
        Path json = outDir.resolve(base + ".json");
        VariantIO.save(v, json);
        FrameRenderer fr = new FrameRenderer(v);
        BufferedImage img = fr.newImage();
        String ffmpeg = forceFrames ? null : findFfmpeg();
        if (ffmpeg == null) {
            Path dir = outDir.resolve(base);
            Files.createDirectories(dir);
            for (int i = 0; i < fr.frameCount(); i++) {
                fr.render(i, img);
                ImageIO.write(img, "png", dir.resolve(String.format("bild-%05d.png", i)).toFile());
                if (progress != null) {
                    progress.accept(i + 1);
                }
            }
            return new Result(dir, json, true);
        }
        Path mp4 = outDir.resolve(base + ".mp4");
        VideoSettings s = v.video;
        Path log = Files.createTempFile("patternart-ffmpeg", ".log");
        Process p = new ProcessBuilder(ffmpeg, "-y", "-loglevel", "error",
                "-f", "rawvideo", "-pix_fmt", "bgr24", "-s", s.widthPx + "x" + s.heightPx, "-r", String.valueOf(s.fps),
                "-i", "-", "-an", "-c:v", "libx264", "-preset", "medium", "-crf", "18", "-pix_fmt", "yuv420p",
                "-movflags", "+faststart", mp4.toString())
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try (OutputStream out = p.getOutputStream()) {
            byte[] data = ((DataBufferByte) img.getRaster().getDataBuffer()).getData();
            for (int i = 0; i < fr.frameCount(); i++) {
                fr.render(i, img);
                out.write(data);
                if (progress != null) {
                    progress.accept(i + 1);
                }
            }
        } catch (IOException e) {
            p.destroy();
            throw new IOException("ffmpeg abgebrochen: " + Files.readString(log), e);
        }
        int code = p.waitFor();
        if (code != 0) {
            throw new IOException("ffmpeg meldet Fehler " + code + ": " + Files.readString(log));
        }
        Files.deleteIfExists(log);
        return new Result(mp4, json, false);
    }

    /** {@code gradlew video --args="variants/stile/tan-david.json [--sekunden 20] [--zoom 1.5] [--bilder] [--out dir]"} */
    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.err.println("Aufruf: VideoExporter <variante.json> [--sekunden N] [--zoom Z] [--bilder] [--out ordner]");
            System.exit(2);
        }
        Variant v = VariantIO.load(Path.of(args[0]));
        Path out = Path.of("output");
        boolean frames = false;
        for (int i = 1; i < args.length; i++) {
            switch (args[i]) {
                case "--sekunden" -> v.video.seconds = Double.parseDouble(args[++i]);
                case "--zoom" -> v.video.zoom = Double.parseDouble(args[++i]);
                case "--bilder" -> frames = true;
                case "--out" -> out = Path.of(args[++i]);
                default -> throw new IllegalArgumentException("Unbekannte Option: " + args[i]);
            }
        }
        long t0 = System.currentTimeMillis();
        int total = v.video.totalFrames();
        Result r = export(v, out, frames, i -> {
            if (i % v.video.fps == 0 || i == total) {
                System.out.printf("\rBild %d von %d", i, total);
            }
        });
        System.out.printf("%nFertig in %.1f s: %s%n", (System.currentTimeMillis() - t0) / 1000.0, r.output());
        if (r.frames() && !frames) {
            System.out.println("ffmpeg wurde nicht gefunden, daher Einzelbilder. Installation unter Windows: winget install ffmpeg");
        }
    }
}
