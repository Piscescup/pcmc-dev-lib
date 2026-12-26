package io.github.piscescup.fabricmc.datagen.tag;

import io.github.piscescup.fabricmc.store.tag.ReadableTagKeysHolder;
import io.github.piscescup.fabricmc.store.tag.TagKeyCollector;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.data.tags.TagAppender;
import net.minecraft.resources.ResourceKey;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * Combines collected declarations and callbacks in one Fabric provider per registry.
 *
 * @param <T> the registry's entry type
 * @author REN YuanTong
 * @since 1.0.0
 */
public class TagGenerator<T> extends FabricTagsProvider<T> {
    private final List<TagKeyCollector<T>> collectors;
    private final List<Consumer<TagGenerationContext<T>>> contributors;

    public TagGenerator(
        FabricPackOutput output,
        ResourceKey<? extends Registry<T>> registry,
        CompletableFuture<HolderLookup.Provider> registries,
        ReadableTagKeysHolder tags
    ) {
        this(output, registry, registries, tags, List.of());
    }

    public TagGenerator(
        FabricPackOutput output,
        ResourceKey<? extends Registry<T>> registry,
        CompletableFuture<HolderLookup.Provider> registries,
        ReadableTagKeysHolder tags,
        List<Consumer<TagGenerationContext<T>>> contributors
    ) {
        super(output, registry, registries);
        this.collectors = tags.getTagCollectors(registry);
        this.contributors = List.copyOf(contributors);
    }

    @Override
    protected void addTags(HolderLookup.@NotNull Provider registries) {
        TagGenerationContext<T> context = new TagGenerationContext<>(registries, registryKey, this::builder);
        for (TagKeyCollector<T> collector : collectors) {
            TagAppender<T> tag = context.tag(collector.tagKey());
            collector.includeResourceKeys().forEach(tag::addOptional);
            collector.includedTags().forEach(tag::addOptionalTag);
            collector.includeEntries().forEach(value -> tag.add(context.key(value)));
        }
        contributors.forEach(contributor -> contributor.accept(context));
    }
}
