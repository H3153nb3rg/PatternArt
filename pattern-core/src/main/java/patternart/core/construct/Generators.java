package patternart.core.construct;

import java.util.List;

/** Verzeichnis aller Mustergeneratoren. */
public final class Generators {

    private static final List<PatternGenerator> ALL = List.of(new EightFoldStarConstruction(), new HankinConstruction());

    private Generators() {
    }

    public static List<PatternGenerator> all() {
        return ALL;
    }

    public static PatternGenerator byId(String id) {
        return ALL.stream().filter(g -> g.id().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unbekannter Generator: " + id));
    }
}
