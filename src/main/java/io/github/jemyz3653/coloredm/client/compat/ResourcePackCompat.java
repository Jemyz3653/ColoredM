package io.github.jemyz3653.coloredm.client.compat;

import com.google.gson.*;
import io.github.jemyz3653.coloredm.client.dye.Mask;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.fabricmc.fabric.api.resource.v1.pack.ModPackResources;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.*;
import net.minecraft.world.item.DyeColor;
import org.slf4j.LoggerFactory;

/** A reload-scoped view of active models. No resource-pack artwork is copied to disk. */
public final class ResourcePackCompat {
    public interface Access { ResourcePackCompat coloredm$compat(); }
    private final ResourceManager manager;
    private final Map<Identifier, Resource> generated = new LinkedHashMap<>();
    private final Map<Identifier, Mask> masks = new LinkedHashMap<>();
    private final Map<Identifier, Mask> extraTextures = new LinkedHashMap<>();
    private final Map<Identifier, JsonObject> parsed = new HashMap<>();
    private final Set<Identifier> visited = new HashSet<>();
    private final Resource owner;
    private static final List<DyeColor> COLORS = Arrays.stream(DyeColor.values())
        .sorted(Comparator.comparingInt((DyeColor c) -> c.getName().length()).reversed()).toList();

    public ResourcePackCompat(ResourceManager manager) {
        this.manager = manager;
        owner = manager.getResource(id("coloredm:lang/en_us.json")).orElse(null);
        if (owner == null) return;
        for (String atlas : List.of("blocks", "items")) {
            for (Resource resource : manager.getResourceStack(id("minecraft:atlases/" + atlas + ".json"))) {
                JsonObject json = read(resource);
                if (json == null || !json.has("sources")) continue;
                for (JsonElement entry : json.getAsJsonArray("sources")) {
                    JsonObject source = entry.getAsJsonObject();
                    if (!source.has("type") || !source.get("type").getAsString().equals("coloredm:dyed") || !source.has("textures")) continue;
                    source.getAsJsonObject("textures").entrySet().forEach(e -> {
                        for (Mask mask : Mask.values()) if (mask.getSerializedName().equals(e.getValue().getAsString())) masks.put(id(e.getKey()), mask);
                    });
                }
            }
        }
        // Model files are discovered before baking, including parents and numbered pack-specific slots.
        manager.listResources("models", loc -> loc.getNamespace().equals("coloredm") && loc.getPath().endsWith(".json"))
            .forEach(this::replaceModel);
        manager.listResources("blockstates", loc -> loc.getNamespace().equals("coloredm") && loc.getPath().endsWith(".json"))
            .forEach(this::replaceState);
    }

    private static Identifier id(String name) { return Identifier.parse(name); }
    private static boolean ours(Resource resource) {
        return resource.source() instanceof ModPackResources mod && mod.getFabricModMetadata().getId().equals("coloredm")
            || resource.sourcePackId().equals("coloredm");
    }
    private static JsonObject read(Resource resource) {
        try (Reader reader = resource.openAsReader()) { return JsonParser.parseReader(reader).getAsJsonObject(); }
        catch (IOException | JsonParseException | IllegalStateException e) {
            LoggerFactory.getLogger("ColoredM").warn("Cannot read a resource-pack model from {}", resource.sourcePackId(), e);
            return null;
        }
    }
    private JsonObject json(Identifier file) {
        if (parsed.containsKey(file)) return parsed.get(file);
        JsonObject result = manager.getResource(file).map(ResourcePackCompat::read).orElse(null);
        parsed.put(file, result);
        return result;
    }
    private static DyeColor color(String filename) {
        for (DyeColor color : COLORS) if (filename.startsWith(color.getName() + "_")) return color;
        return null;
    }
    private static String base(String name) {
        if (name.equals("door") || name.startsWith("door_") || name.equals("trapdoor") || name.startsWith("trapdoor_")) return "oak_" + name;
        return name;
    }
    private static Identifier file(Identifier model) { return model.withPrefix("models/").withSuffix(".json"); }
    private static Identifier virtual(Identifier model, DyeColor color) {
        return id("coloredm:compat/" + color.getName() + "/" + model.getNamespace() + "/" + model.getPath());
    }
    public static Identifier dyed(Identifier texture, DyeColor color) {
        String path = texture.getPath();
        int slash = path.lastIndexOf('/');
        String directory = slash < 0 ? "" : path.substring(0, slash + 1);
        String filename = slash < 0 ? path : path.substring(slash + 1);
        // Reuse the existing sprites instead of duplicating every dyed texture in the atlas.
        String namespace = texture.getNamespace().equals("minecraft") ? "" : "compat/" + texture.getNamespace() + "/";
        return id("coloredm:" + directory + namespace + color.getName() + "_" + filename);
    }
    private void put(Identifier file, JsonObject content, Resource original) {
        byte[] bytes = content.toString().getBytes(StandardCharsets.UTF_8);
        generated.put(file, new Resource(original.source(), () -> new ByteArrayInputStream(bytes)));
    }
    private void replaceModel(Identifier location, Resource original) {
        if (!ours(original)) return; // An explicit ColoredM add-on always wins.
        String path = location.getPath();
        String name = path.substring(path.lastIndexOf('/') + 1, path.length() - 5);
        DyeColor color = color(name);
        if (color == null) return;
        JsonObject definition = read(original);
        if (definition == null || !definition.has("parent")) return;
        Identifier parent = id(definition.get("parent").getAsString());
        Identifier source = parent;
        String category = path.startsWith("models/item/") ? "item/" : "block/";
        Identifier namedModel = id("minecraft:" + category + base(name.substring(color.getName().length() + 1)));
        if (json(file(namedModel)) != null) source = namedModel;
        if (source.getNamespace().equals("coloredm") || source.getPath().startsWith("builtin/")
            || source.getPath().equals("item/generated") || source.getPath().equals("item/handheld")) return;
        Identifier replacement = cloneModel(source, color, new HashSet<>());
        if (replacement == null) return;
        JsonObject result = new JsonObject();
        result.addProperty("parent", replacement.toString());
        put(location, result, original);
    }
    private void replaceState(Identifier location, Resource original) {
        if (!ours(original)) return;
        JsonObject ownDefinition = read(original);
        if (ownDefinition == null || hasModelOverride(ownDefinition, new HashSet<>())) return;
        String name = location.getPath().substring("blockstates/".length(), location.getPath().length() - 5);
        DyeColor color = color(name);
        if (color != null) {
            JsonObject source = json(id("minecraft:blockstates/" + base(name.substring(color.getName().length() + 1)) + ".json"));
            if (source != null) {
                JsonObject result = source.deepCopy();
                rewriteModels(result, color);
                put(location, result, original);
            }
        } else if (name.startsWith("potted_")) {
            JsonObject source = json(id("minecraft:blockstates/" + name + ".json"));
            if (source == null) return;
            JsonArray multipart = new JsonArray();
            for (DyeColor potColor : COLORS) {
                JsonObject copy = source.deepCopy(); rewriteModels(copy, potColor);
                if (copy.has("variants")) {
                    JsonObject variants = new JsonObject();
                    for (var entry : copy.getAsJsonObject("variants").entrySet()) {
                        String condition = "color=" + potColor.getName() + (entry.getKey().isEmpty() ? "" : "," + entry.getKey());
                        variants.add(condition, entry.getValue());
                    }
                    // Vanilla potted blocks have no properties other than ColoredM's color.
                    for (var entry : variants.entrySet()) {
                        JsonObject part = new JsonObject();
                        JsonObject when = new JsonObject(); when.addProperty("color", potColor.getName());
                        part.add("when", when); part.add("apply", entry.getValue()); multipart.add(part);
                    }
                } else if (copy.has("multipart")) {
                    for (JsonElement entry : copy.getAsJsonArray("multipart")) {
                        JsonObject part = entry.getAsJsonObject();
                        JsonObject condition = new JsonObject(); condition.addProperty("color", potColor.getName());
                        if (part.has("when")) {
                            JsonArray and = new JsonArray(); and.add(condition); and.add(part.get("when"));
                            condition = new JsonObject(); condition.add("AND", and);
                        }
                        part.add("when", condition); multipart.add(part);
                    }
                }
            }
            JsonObject result = new JsonObject(); result.add("multipart", multipart); put(location, result, original);
        }
    }
    private boolean hasModelOverride(JsonElement element, Set<Identifier> checked) {
        if (element.isJsonArray()) return element.getAsJsonArray().asList().stream().anyMatch(e -> hasModelOverride(e, checked));
        if (!element.isJsonObject()) return false;
        JsonObject object = element.getAsJsonObject();
        for (String key : List.of("model", "parent")) {
            if (!object.has(key) || !object.get(key).isJsonPrimitive()) continue;
            Identifier model = id(object.get(key).getAsString());
            if (!model.getNamespace().equals("coloredm") || !checked.add(model)) continue;
            Resource resource = manager.getResource(file(model)).orElse(null);
            if (resource != null && !ours(resource)) return true;
            JsonObject parent = json(file(model));
            if (parent != null && hasModelOverride(parent, checked)) return true;
        }
        for (var entry : object.entrySet()) if (!entry.getKey().equals("model") && !entry.getKey().equals("parent") && hasModelOverride(entry.getValue(), checked)) return true;
        return false;
    }

    private void rewriteModels(JsonElement value, DyeColor color) {
        if (value.isJsonArray()) { value.getAsJsonArray().forEach(e -> rewriteModels(e, color)); return; }
        if (!value.isJsonObject()) return;
        JsonObject object = value.getAsJsonObject();
        if (object.has("model") && object.get("model").isJsonPrimitive()) {
            Identifier model = cloneModel(id(object.get("model").getAsString()), color, new HashSet<>());
            if (model != null) object.addProperty("model", model.toString());
        }
        for (var entry : object.entrySet()) if (!entry.getKey().equals("model")) rewriteModels(entry.getValue(), color);
    }
    private Identifier cloneModel(Identifier source, DyeColor color, Set<Identifier> chain) {
        if (source.getPath().startsWith("builtin/") || source.getNamespace().equals("coloredm")) return source;
        Identifier target = virtual(source, color), targetFile = file(target);
        if (visited.contains(targetFile)) return target;
        if (!chain.add(source)) return source; // Malformed packs must not recurse indefinitely.
        JsonObject definition = json(file(source));
        if (definition == null) return null;
        visited.add(targetFile);
        JsonObject result = definition.deepCopy();
        if (result.has("parent")) {
            Identifier parent = cloneModel(id(result.get("parent").getAsString()), color, chain);
            if (parent != null) result.addProperty("parent", parent.toString());
        }
        if (result.has("textures")) {
            JsonObject textures = result.getAsJsonObject("textures");
            for (var entry : textures.entrySet()) {
                JsonElement value = entry.getValue();
                // Modern material objects can also carry force_translucent alongside a sprite.
                JsonElement sprite = value.isJsonObject() ? value.getAsJsonObject().get("sprite") : value;
                if (sprite == null || !sprite.isJsonPrimitive() || !sprite.getAsJsonPrimitive().isString() || sprite.getAsString().startsWith("#")) continue;
                Identifier texture = id(sprite.getAsString()); Mask mask = mask(texture);
                if (mask == null) continue;
                extraTextures.put(texture, mask);
                if (value.isJsonObject()) value.getAsJsonObject().addProperty("sprite", dyed(texture, color).toString());
                else textures.addProperty(entry.getKey(), dyed(texture, color).toString());
            }
        }
        rewriteModels(result, color);
        chain.remove(source); visited.add(targetFile); put(targetFile, result, owner);
        return target;
    }
    private Mask mask(Identifier texture) {
        Mask direct = masks.get(texture); if (direct != null) return direct;
        // Additional material layers, e.g. Forager's ladder_1 and crafting_table_side_1.
        return masks.entrySet().stream().filter(e -> e.getKey().getNamespace().equals(texture.getNamespace())
            && texture.getPath().startsWith(e.getKey().getPath() + "_"))
            .max(Comparator.comparingInt(e -> e.getKey().getPath().length())).map(Map.Entry::getValue).orElse(null);
    }
    public Map<Identifier, Resource> resources() { return Collections.unmodifiableMap(generated); }
    public Map<Identifier, Mask> extraTextures() { return Collections.unmodifiableMap(extraTextures); }
}
