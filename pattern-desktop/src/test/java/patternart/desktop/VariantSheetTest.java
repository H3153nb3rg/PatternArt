package patternart.desktop;

import org.junit.jupiter.api.Test;
import patternart.core.io.Variant;

import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VariantSheetTest {

    @Test
    void sheetVariesAngleAcrossColumnsAndOffsetAcrossRows() {
        Variant base = new Variant();
        base.generator = "hankin";
        base.tiling = "girih";
        List<List<Variant>> grid = VariantSheet.variants(base, 4, 3);
        assertEquals(3, grid.size());
        assertEquals(40, grid.get(0).get(0).contactAngle, 1e-9);
        assertEquals(80, grid.get(0).get(3).contactAngle, 1e-9);
        assertEquals(0.2, grid.get(2).get(0).contactOffset, 1e-9);
    }

    @Test
    void sheetRenders() {
        Variant base = new Variant();
        base.generator = "hankin";
        base.tiling = "achteck";
        BufferedImage img = VariantSheet.render(base, 2, 2);
        assertTrue(img.getWidth() > 1000);
    }
}
