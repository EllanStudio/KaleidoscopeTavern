package com.github.ysbbbbbb.kaleidoscopetavern.buildtools.migration.image;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Native Java implementation of legacy image and placed-drink-model migration.
 *
 * <p>{@code projectRoot} is the checkout root. {@code outputRoot} is the
 * namespace asset directory to populate (normally
 * {@code src/paper/pack/resourcepack/assets/kaleidoscope_tavern}). The class
 * never invokes an external interpreter and never changes archived source assets.</p>
 */
public final class LegacyImageAndPlacedDrinkStage {
    public static final String NAMESPACE = "kaleidoscope_tavern";
    public static final int SCULK_RIPPLE_ELEMENT_INDEX = 12;
    public static final String SCULK_RIPPLE_MODEL_PATH =
            "furniture/placed_drink/" + NAMESPACE + "/block/mixology/sculk_special_ripple";

    private static final Set<String> BOTTLE_AND_GLASS_ITEMS = Set.of(
            "empty_bottle", "empty_glassware", "signature_cocktail", "mystery_cocktail",
            "white_lady", "emerald", "brass_heart", "godfather", "grasshopper",
            "screwdriver", "mojito", "allium_garden", "depth_charge", "nether_special",
            "bloody_mary", "sculk_special", "molotov", "water_bottle", "honey_bottle",
            "dragon_breath_bottle", "potion_bottle", "xp_bottle", "wine", "champagne",
            "vodka", "brandy", "carignan", "sakura_wine", "plum_wine", "whiskey",
            "ice_wine", "polaris_sweet_white", "honey_wine", "red_queen", "miners_star",
            "rum", "riesling_dry_white", "sunset_glow", "madame_shexiang",
            "sweet_berry_wine", "sherry", "mother_snow", "luminous_bride",
            "glowflower_brew", "sauvignon_blanc_dry_white", "vinegar", "watermelon_juice");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final Path outputRoot;
    private final List<Path> sourceRoots;
    private final Map<String, Boolean> partialAlphaCache = new LinkedHashMap<>();

    public LegacyImageAndPlacedDrinkStage(Path projectRoot, Path outputRoot) {
        Path root = Objects.requireNonNull(projectRoot, "projectRoot").toAbsolutePath().normalize();
        this.outputRoot = Objects.requireNonNull(outputRoot, "outputRoot").toAbsolutePath().normalize();
        this.sourceRoots = List.of(root.resolve("src/main/resources"),
                root.resolve("src/generated/resources"));
    }

    /**
     * Create an ItemDisplay-safe private model copy and return an updated model tuple.
     * Non-drink ids and unresolved/non-namespaced models are returned unchanged.
     */
    public ModelReference migratePlacedDrinkModel(String blockId, ModelReference model) throws IOException {
        Objects.requireNonNull(blockId, "blockId");
        Objects.requireNonNull(model, "model");
        if (!BOTTLE_AND_GLASS_ITEMS.contains(blockId)) return model;
        int colon = model.resourceId().indexOf(':');
        if (colon < 0) return model;
        String namespace = model.resourceId().substring(0, colon);
        String resourcePath = model.resourceId().substring(colon + 1);
        Path source = findFile(Path.of("assets", namespace, "models", resourcePath + ".json"));
        if (source == null) return model;

        JsonObject copied = readJson(source).deepCopy();
        JsonArray elements = arrayOrNull(copied.get("elements"));
        if (elements != null) {
            for (JsonElement rawElement : elements) {
                if (!rawElement.isJsonObject()) continue;
                JsonObject element = rawElement.getAsJsonObject();
                JsonArray from = arrayOrNull(element.get("from"));
                JsonArray to = arrayOrNull(element.get("to"));
                if (from == null || to == null || from.size() != 3 || to.size() != 3) continue;
                for (int axis = 0; axis < 3; axis++) {
                    if (from.get(axis).getAsDouble() > to.get(axis).getAsDouble()) {
                        JsonElement oldFrom = from.get(axis).deepCopy();
                        from.set(axis, to.get(axis).deepCopy());
                        to.set(axis, oldFrom);
                    }
                }
            }
        }
        // Cutout glass and its decorations share the original sprite and animation.
        // Only authored translucent layers need a Paper sprite descriptor.
        if (copied.has("render_type")) migrateTranslucentModel(copied, model.resourceId());
        removeEmptyBottleZFighting(copied, blockId, model.resourceId());

        String privatePath = "furniture/placed_drink/" + namespace + "/" + resourcePath;
        if ("sculk_special".equals(blockId)) splitSculkRipple(copied);
        writeJson(outputRoot.resolve("models/" + privatePath + ".json"), copied);
        return model.withResourceId(NAMESPACE + ":" + privatePath);
    }

    public boolean spriteHasPartialAlpha(String sprite) throws IOException {
        Boolean cached = partialAlphaCache.get(sprite);
        if (cached != null) return cached;
        BufferedImage image = readImage(sourceTexturePath(sprite, sprite));
        boolean found = false;
        outer: for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int alpha = image.getRGB(x, y) >>> 24;
                if (alpha > 0 && alpha < 255) { found = true; break outer; }
            }
        }
        partialAlphaCache.put(sprite, found);
        return found;
    }

    public static JsonObject translucentTexture(String sprite) {
        JsonObject descriptor = new JsonObject();
        descriptor.addProperty("sprite", sprite);
        descriptor.addProperty("force_translucent", true);
        return descriptor;
    }

    public void migrateTranslucentModel(JsonObject model, String owner) throws IOException {
        JsonElement rawRenderType = model.remove("render_type");
        String renderType = rawRenderType != null && rawRenderType.isJsonPrimitive()
                ? rawRenderType.getAsString() : null;
        Set<String> allowed = Set.of("cutout", "minecraft:cutout", "translucent", "minecraft:translucent");
        require(allowed.contains(renderType), owner + ": expected Forge cutout/translucent render_type, found " + renderType);
        JsonObject textures = objectOrNull(model.get("textures"));
        require(textures != null, owner + ": missing model textures");
        Set<String> renderedSlots = new LinkedHashSet<>();
        JsonArray elements = arrayOrNull(model.get("elements"));
        if (elements != null) for (JsonElement rawElement : elements) {
            JsonObject element = objectOrNull(rawElement);
            JsonObject faces = element == null ? null : objectOrNull(element.get("faces"));
            if (faces == null) continue;
            for (JsonElement rawFace : faces.asMap().values()) {
                JsonObject face = objectOrNull(rawFace);
                JsonElement texture = face == null ? null : face.get("texture");
                if (texture != null && texture.isJsonPrimitive()) {
                    String value = texture.getAsString();
                    if (value.startsWith("#")) renderedSlots.add(value.substring(1));
                }
            }
        }
        require(!renderedSlots.isEmpty(), owner + ": translucent model has no rendered texture slots");
        boolean explicit = renderType.endsWith("translucent");
        var sortedSlots = new ArrayList<>(renderedSlots);
        sortedSlots.sort(String::compareTo);
        for (String slot : sortedSlots) {
            JsonElement rawSprite = textures.get(slot);
            require(rawSprite != null && rawSprite.isJsonPrimitive(),
                    owner + ": translucent texture slot '" + slot + "' must resolve directly");
            String sprite = rawSprite.getAsString();
            require(!sprite.startsWith("#"), owner + ": translucent texture slot '" + slot + "' must resolve directly");
            if (explicit || spriteHasPartialAlpha(sprite)) textures.add(slot, translucentTexture(sprite));
        }
    }

    private static void removeEmptyBottleZFighting(JsonObject model, String blockId, String owner) {
        if (!"empty_bottle".equals(blockId)) return;
        JsonArray elements = arrayOrNull(model.get("elements"));
        require(elements != null, owner + ": bottle model has no elements");
        require(elements.size() == 4, owner + ": expected four empty-bottle elements, found " + elements.size());
        JsonObject body = elements.get(2).getAsJsonObject();
        JsonObject band = elements.get(3).getAsJsonObject();
        require(arrayEquals(body.getAsJsonArray("from"), 6, 1, 6)
                        && arrayEquals(body.getAsJsonArray("to"), 10, 10, 10)
                        && arrayEquals(band.getAsJsonArray("from"), 6, 9, 6)
                        && arrayEquals(band.getAsJsonArray("to"), 10, 10, 10),
                owner + ": empty-bottle body/shoulder geometry drifted");
        JsonObject bodyFaces = objectOrNull(body.get("faces"));
        JsonObject bandFaces = objectOrNull(band.get("faces"));
        require(bodyFaces != null && bandFaces != null, owner + ": empty-bottle faces are missing");
        for (String side : List.of("north", "east", "south", "west")) {
            JsonObject face = objectOrNull(bodyFaces.get(side));
            JsonObject bandFace = objectOrNull(bandFaces.get(side));
            require(face != null && arrayEquals(face.getAsJsonArray("uv"), 9, 6, 13, 15),
                    owner + ": empty-bottle body UV " + side + " drifted");
            require(bandFace != null && arrayEquals(bandFace.getAsJsonArray("uv"), 9, 14, 13, 15),
                    owner + ": empty-bottle shoulder UV " + side + " drifted");
            face.add("uv", numericArray(9, 7, 13, 15));
        }
        JsonElement top = bodyFaces.remove("up");
        require(top != null && top.isJsonObject() && arrayEquals(top.getAsJsonObject().getAsJsonArray("uv"), 0, 0, 4, 4)
                        && !bandFaces.has("up"), owner + ": empty-bottle top face drifted");
        body.getAsJsonArray("to").set(1, new JsonPrimitive(9));
        bandFaces.add("up", top);
    }

    private void splitSculkRipple(JsonObject copied) throws IOException {
        JsonArray elements = arrayOrNull(copied.get("elements"));
        require(elements != null && elements.size() > SCULK_RIPPLE_ELEMENT_INDEX,
                "sculk_special: missing the full-block ripple model element");
        JsonObject ripple = copied.deepCopy();
        JsonArray rippleElements = new JsonArray();
        rippleElements.add(elements.get(SCULK_RIPPLE_ELEMENT_INDEX).deepCopy());
        ripple.add("elements", rippleElements);
        JsonArray remaining = new JsonArray();
        for (int i = 0; i < elements.size(); i++) if (i != SCULK_RIPPLE_ELEMENT_INDEX) remaining.add(elements.get(i));
        copied.add("elements", remaining);
        writeJson(outputRoot.resolve("models/" + SCULK_RIPPLE_MODEL_PATH + ".json"), ripple);
    }

    private Path sourceTexturePath(String sprite, String owner) throws IOException {
        int colon = sprite.indexOf(':');
        require(colon >= 0, owner + ": texture sprite must be namespaced");
        Path found = findFile(Path.of("assets", sprite.substring(0, colon), "textures",
                sprite.substring(colon + 1) + ".png"));
        if (found == null) throw new IOException(owner + ": missing source texture " + sprite);
        return found;
    }

    private Path findFile(Path relative) {
        for (Path root : sourceRoots) {
            Path candidate = root.resolve(relative);
            if (Files.isRegularFile(candidate)) return candidate;
        }
        return null;
    }

    private static JsonObject readJson(Path path) throws IOException {
        String text = Files.readString(path, StandardCharsets.UTF_8);
        if (!text.isEmpty() && text.charAt(0) == '\uFEFF') text = text.substring(1);
        return JsonParser.parseString(text).getAsJsonObject();
    }

    private static void writeJson(Path path, JsonElement value) throws IOException {
        Files.createDirectories(path.getParent());
        try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            GSON.toJson(value, writer);
            writer.write('\n');
        }
    }

    private static BufferedImage readImage(Path path) throws IOException {
        BufferedImage image = ImageIO.read(path.toFile());
        if (image == null) throw new IOException("Unsupported or invalid image: " + path);
        return image;
    }

    private static JsonObject objectOrNull(JsonElement value) {
        return value != null && value.isJsonObject() ? value.getAsJsonObject() : null;
    }

    private static JsonArray arrayOrNull(JsonElement value) {
        return value != null && value.isJsonArray() ? value.getAsJsonArray() : null;
    }

    private static boolean arrayEquals(JsonArray array, int... expected) {
        if (array == null || array.size() != expected.length) return false;
        for (int i = 0; i < expected.length; i++) if (array.get(i).getAsDouble() != expected[i]) return false;
        return true;
    }

    private static JsonArray numericArray(int... values) {
        JsonArray result = new JsonArray();
        for (int value : values) result.add(value);
        return result;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }

    /** Immutable five-field migrated model reference. */
    public record ModelReference(String resourceId, int xRotation, int yRotation, int uvLock, boolean emissive) {
        public ModelReference {
            Objects.requireNonNull(resourceId, "resourceId");
        }
        public ModelReference withResourceId(String replacement) {
            return new ModelReference(replacement, xRotation, yRotation, uvLock, emissive);
        }
    }
}
