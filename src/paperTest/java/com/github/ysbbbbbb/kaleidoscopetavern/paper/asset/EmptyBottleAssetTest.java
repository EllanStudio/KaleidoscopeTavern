package com.github.ysbbbbbb.kaleidoscopetavern.paper.asset;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmptyBottleAssetTest {
    private static final Path ROOT = Path.of("").toAbsolutePath();
    private static final Path SOURCE_ASSETS = ROOT.resolve(
            "src/main/resources/assets/kaleidoscope_tavern");
    private static final Path PACK_ASSETS = ROOT.resolve(
            "src/paper/pack/resourcepack/assets/kaleidoscope_tavern");
    private static final Pattern UV = Pattern.compile(
            "\\\"uv\\\"\\s*:\\s*\\[(.*?)]", Pattern.DOTALL);

    @Test
    void bothBottleViewsUseTheOriginalCutoutArtwork() throws IOException {
        for (String relative : List.of("block/brew/empty_bottle.png", "item/empty_bottle.png")) {
            BufferedImage image = ImageIO.read(
                    SOURCE_ASSETS.resolve("textures").resolve(relative).toFile());
            assertFalse(Files.exists(PACK_ASSETS.resolve("textures").resolve(relative)));
            int visible = 0;
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int alpha = image.getRGB(x, y) >>> 24;
                    if (alpha == 0) continue;
                    assertEquals(255, alpha, relative);
                    visible++;
                }
            }
            assertEquals(relative.startsWith("block/") ? 76 : 48, visible);
        }
        assertFalse(Files.exists(PACK_ASSETS.resolve("models/item/empty_bottle.json")));
        String itemModel = Files.readString(ROOT.resolve(
                "src/generated/resources/assets/kaleidoscope_tavern/models/item/empty_bottle.json"));
        assertTrue(itemModel.contains("kaleidoscope_tavern:item/empty_bottle"));
        assertFalse(itemModel.contains("force_translucent"));
    }

    @Test
    void placedBottlePartitionsShoulderWithoutChangingArtwork() throws IOException {
        String source = Files.readString(SOURCE_ASSETS.resolve(
                "models/block/brew/empty_bottle.json"));
        String migrated = Files.readString(PACK_ASSETS.resolve(
                "models/furniture/placed_drink/kaleidoscope_tavern/block/brew/empty_bottle.json"));
        List<String> sourceUvs = uvs(source);
        List<String> migratedUvs = uvs(migrated);

        assertEquals(21, sourceUvs.size());
        List<String> expectedUvs = new ArrayList<>(sourceUvs);
        for (int index = 12; index <= 15; index++) {
            expectedUvs.set(index, "9,7,13,15");
        }
        String topUv = expectedUvs.remove(16);
        expectedUvs.add(topUv);
        assertEquals(expectedUvs, migratedUvs,
                "CE furniture must partition the shoulder while preserving its authored UVs");
        assertTrue(Pattern.compile("\"to\":\\s*\\[\\s*10,\\s*9,\\s*10\\s*]")
                        .matcher(migrated).find(),
                "The empty-bottle body must stop below the shoulder band");
        assertFalse(migrated.contains("force_translucent"));
        assertTrue(migrated.contains("kaleidoscope_tavern:block/brew/empty_bottle"));
    }

    private static List<String> uvs(String json) {
        Matcher matcher = UV.matcher(json);
        List<String> result = new ArrayList<>();
        while (matcher.find()) {
            result.add(matcher.group(1).replaceAll("\\s+", ""));
        }
        return result;
    }
}
