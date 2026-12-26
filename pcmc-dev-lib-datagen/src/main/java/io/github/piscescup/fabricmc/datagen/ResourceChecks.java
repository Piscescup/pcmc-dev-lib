package io.github.piscescup.fabricmc.datagen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Check only the owner namespace. Other mods and resource packs can supply their own assets. */
final class ResourceChecks {
    private final String namespace;
    private final Map<String, JsonObject> files;
    private final Set<String> external;
    private final List<Path> roots;
    private final List<String> problems = new ArrayList<>();

    ResourceChecks(FabricPackOutput output, Map<String, JsonObject> files, Set<String> external) {
        this.namespace = output.getModId();
        this.files = files;
        this.external = external;
        Path generated = output.getOutputFolder().toAbsolutePath().normalize();
        // Loom can include a previous run's generated directory on the mod's classpath.
        roots = output.getModContainer().getRootPaths().stream().map(path -> path.toAbsolutePath().normalize())
            .filter(root -> !root.startsWith(generated)).toList();
    }

    List<String> checkModels() {
        for (var id : BuiltInRegistries.ITEM.keySet()) {
            if (owns(id)) require(asset("items", id, ".json"), id.toString());
        }
        for (var id : BuiltInRegistries.BLOCK.keySet()) {
            if (owns(id)) require(asset("blockstates", id, ".json"), id.toString());
        }
        for (var id : BuiltInRegistries.VILLAGER_PROFESSION.keySet()) {
            if (owns(id)) require(asset("textures/entity/villager/profession", id, ".png"), id.toString());
        }
        files.forEach((path, json) -> {
            if (path.startsWith("assets/" + namespace + "/models/")) {
                checkReference(json.get("parent"), "models", ".json", path);
                if (json.has("textures")) {
                    json.getAsJsonObject("textures").entrySet().forEach(entry -> {
                        var texture = entry.getValue();
                        if (texture.isJsonObject()) texture = texture.getAsJsonObject().get("sprite");
                        checkReference(texture, "textures", ".png", path);
                    });
                }
            } else {
                checkModelReferences(json, path);
            }
        });
        return problems;
    }

    // Variants, multipart states, conditional items and composite items all nest model references.
    private void checkModelReferences(JsonElement element, String source) {
        if (element.isJsonArray()) {
            element.getAsJsonArray().forEach(child -> checkModelReferences(child, source));
        } else if (element.isJsonObject()) {
            element.getAsJsonObject().entrySet().forEach(entry -> {
                if (entry.getKey().equals("model") || entry.getKey().equals("base")) {
                    checkReference(entry.getValue(), "models", ".json", source);
                }
                checkModelReferences(entry.getValue(), source);
            });
        }
    }

    private void checkReference(JsonElement value, String folder, String extension, String source) {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) return;
        String text = value.getAsString();
        if (text.startsWith("#")) return;
        Identifier id = Identifier.tryParse(text);
        if (id != null && owns(id)) require(asset(folder, id, extension), source);
    }

    List<String> checkLoot() {
        for (var id : BuiltInRegistries.BLOCK.keySet()) {
            if (!owns(id)) continue;
            BuiltInRegistries.BLOCK.getValue(id).getLootTable().ifPresent(key -> {
                if (owns(key.identifier())) {
                    String folder = Registries.elementsDirPath(Registries.LOOT_TABLE);
                    require("data/" + namespace + "/" + folder + "/" + key.identifier().getPath() + ".json", id.toString());
                }
            });
        }
        return problems;
    }

    private boolean owns(Identifier id) {
        return id.getNamespace().equals(namespace);
    }

    private String asset(String folder, Identifier id, String extension) {
        return "assets/" + namespace + "/" + folder + "/" + id.getPath() + extension;
    }

    private void require(String path, String source) {
        if (files.containsKey(path) || external.contains(path)) return;
        for (Path root : roots) {
            Path candidate = root.resolve(path).normalize();
            if (candidate.startsWith(root) && Files.isRegularFile(candidate)) return;
        }
        problems.add("Missing " + path + " referenced by " + source);
    }
}
