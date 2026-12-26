package io.github.piscescup.fabricmc.datagen;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.DataProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** Validation state belongs to a single pack, even if multiple packs use the same declarations. */
final class DataGenerationValidator {
    private final ValidationMode mode;
    private final Set<String> externalResources;
    private String firstLanguage;
    private Set<String> firstKeys;

    DataGenerationValidator(ValidationMode mode, Set<String> externalResources) {
        this.mode = mode;
        this.externalResources = Set.copyOf(externalResources);
    }

    private DataProvider check(FabricPackOutput output, DataProvider provider, Consumer<Map<String, JsonObject>> check) {
        return mode == ValidationMode.NONE ? provider : new CheckedProvider(provider, output.getOutputFolder(), check);
    }

    DataProvider language(FabricPackOutput output, DataProvider provider, String language) {
        return check(output, provider, files ->
            files.values().forEach(json -> compareLanguage(language, json.keySet())));
    }

    private synchronized void compareLanguage(String language, Set<String> keys) {
        if (firstKeys == null) {
            firstLanguage = language;
            firstKeys = Set.copyOf(keys);
            return;
        }
        List<String> problems = new ArrayList<>();
        for (String key : firstKeys) {
            if (!keys.contains(key)) problems.add("Missing translation " + key + " in " + language);
        }
        for (String key : keys) {
            if (!firstKeys.contains(key)) problems.add("Missing translation " + key + " in " + firstLanguage);
        }
        mode.report(problems);
    }

    DataProvider tags(FabricPackOutput output, DataProvider provider, ResourceKey<? extends Registry<?>> registry) {
        return check(output, provider, files -> {
            Map<Identifier, List<Identifier>> graph = new LinkedHashMap<>();
            String directory = Registries.tagsDirPath(registry) + "/";
            files.forEach((path, json) -> {
                String[] parts = path.split("/", 3);
                if (parts.length != 3 || !parts[2].startsWith(directory)) return;
                String name = parts[2].substring(directory.length(), parts[2].length() - ".json".length());
                List<Identifier> nested = new ArrayList<>();
                for (var value : json.getAsJsonArray("values")) {
                    var id = value.isJsonObject() ? value.getAsJsonObject().get("id") : value;
                    String entry = id.getAsString();
                    if (entry.startsWith("#")) nested.add(Identifier.parse(entry.substring(1)));
                }
                graph.put(Identifier.fromNamespaceAndPath(parts[1], name), nested);
            });
            List<String> problems = new ArrayList<>();
            Set<Identifier> visited = new HashSet<>();
            Set<Identifier> path = new LinkedHashSet<>();
            for (var tag : graph.keySet()) {
                visit(tag, graph, visited, path, cycle -> problems.add("Tag cycle in " + registry.identifier() + " " + cycle));
            }
            mode.report(problems);
        });
    }

    private static void visit(Identifier tag, Map<Identifier, List<Identifier>> graph, Set<Identifier> visited,
                              Set<Identifier> path, Consumer<String> onCycle) {
        if (path.contains(tag)) {
            var cycle = path.stream().dropWhile(id -> !id.equals(tag)).map(Identifier::toString).toList();
            onCycle.accept(String.join(" -> ", cycle) + " -> " + tag);
        } else if (visited.add(tag)) {
            path.add(tag);
            for (var child : graph.getOrDefault(tag, List.of())) visit(child, graph, visited, path, onCycle);
            path.remove(tag);
        }
    }

    DataProvider models(FabricPackOutput output, DataProvider provider) {
        return check(output, provider, files ->
            mode.report(new ResourceChecks(output, files, externalResources).checkModels()));
    }

    DataProvider loot(FabricPackOutput output, DataProvider provider) {
        return check(output, provider, files ->
            mode.report(new ResourceChecks(output, files, externalResources).checkLoot()));
    }
}
