package io.github.piscescup.fabricmc.store;

import io.github.piscescup.fabricmc.store.tag.ReadableTagKeysHolder;
import io.github.piscescup.fabricmc.store.tag.TagKeyCollector;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Groups declarations first by registry, then by tag, retaining insertion order. */
final class MutableTagKeysHolder implements ReadableTagKeysHolder {
    private final Map<ResourceKey<? extends Registry<?>>, Map<TagKey<?>, MutableTagKeyCollector<?>>> registryMap =
        new LinkedHashMap<>();

    synchronized <T> void addEntry(TagKey<T> tag, ResourceKey<T> key) {
        update(tag, collector -> collector.addResourceKey(key));
    }

    synchronized <T> void addEntry(TagKey<T> tag, T entry) {
        update(tag, collector -> collector.addEntry(entry));
    }

    synchronized <T> void addTag(TagKey<T> tag, TagKey<T> included) {
        update(tag, collector -> collector.addTag(included));
    }

    @Override
    public synchronized List<ResourceKey<? extends Registry<?>>> registries() {
        return registryMap.entrySet().stream()
            .filter(entry -> !entry.getValue().isEmpty())
            .map(Map.Entry::getKey).toList();
    }

    @Override
    @SuppressWarnings("unchecked")
    public synchronized <T> @NotNull List<TagKeyCollector<T>> getTagCollectors(
        @NotNull ResourceKey<? extends Registry<T>> registry
    ) {
        var collectors = registryMap.get(registry);
        if (collectors == null) {
            return List.of();
        }
        List<TagKeyCollector<T>> result = new ArrayList<>(collectors.size());
        // Only update inserts into this map, always under tag.registry().
        collectors.values().forEach(collector -> result.add((TagKeyCollector<T>) collector));
        return List.copyOf(result);
    }

    @SuppressWarnings("unchecked")
    private <T> void update(TagKey<T> tag, Consumer<MutableTagKeyCollector<T>> addMember) {
        var collectors = registryMap.computeIfAbsent(tag.registry(), _ -> new LinkedHashMap<>());
        // A rejected first member must not leave an empty tag in the generated pack.
        collectors.compute(tag, (_, current) -> {
            var collector = current == null ? new MutableTagKeyCollector<>(tag) : (MutableTagKeyCollector<T>) current;
            addMember.accept(collector);
            return collector;
        });
    }
}
