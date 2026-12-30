package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class SculptTest {
    /** The makers in art/pixel polish a whole quad at once. When its corners differ, the file has its lists in the wrong order. */
    @Test
    void pixelPiecesShineEvenly() throws IOException {
        List<String> names;
        try (Stream<Path> files = Files.list(Path.of("src/main/resources/vista/sculpts"))) {
            names = files.map(f -> f.getFileName().toString()).filter(n -> n.startsWith("px-")).map(n -> n.replace(".gz", "")).toList();
        }
        int polished = 0;
        for (String name : names) {
            Mould mould = Sculpt.of(name, new Dye(true, 0), new Paper()).mould;
            if (mould.metal == null) {
                continue;
            }
            polished++;
            for (int q = 0; q < mould.metal.length; q++) {
                for (int corner = 1; corner < 4; corner++) {
                    assertEquals(mould.polished(q, 0), mould.polished(q, corner), name + ", quad " + q);
                }
            }
        }
        assertTrue(polished > 30, "only " + polished + " polished models");
    }
}
