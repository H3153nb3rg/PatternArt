package patternart.core.io;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Lesen und Schreiben von Varianten als JSON. */
public final class VariantIO {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private VariantIO() {
    }

    public static String toJson(Variant v) {
        return GSON.toJson(v);
    }

    public static Variant fromJson(String json) {
        Variant v = GSON.fromJson(json, Variant.class);
        if (v.style == null) {
            v.style = new Variant().style;
        }
        return v;
    }

    public static Variant load(Path file) throws IOException {
        return fromJson(Files.readString(file, StandardCharsets.UTF_8));
    }

    public static void save(Variant v, Path file) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(file, toJson(v), StandardCharsets.UTF_8);
    }
}
