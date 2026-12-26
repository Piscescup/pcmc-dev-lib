package io.github.piscescup.fabricmc.datagen.tag;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.data.tags.TagAppender;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Provides access to a single registry's tag builders during generation.
 *
 * @param <T> the registry's entry type
 */
public final class TagGenerationContext<T> {
    private final HolderLookup.Provider registryLookup;
    private final ResourceKey<? extends Registry<T>> registry;
    private final Function<TagKey<T>, TagAppender<T>> builder;
    private Map<T, ResourceKey<T>> keysByValue;

    TagGenerationContext(
        HolderLookup.Provider registryLookup,
        ResourceKey<? extends Registry<T>> registry,
        Function<TagKey<T>, TagAppender<T>> builder
    ) {
        this.registryLookup = registryLookup;
        this.registry = registry;
        this.builder = builder;
    }

    public HolderLookup.Provider registryLookup() {
        return registryLookup;
    }

    /** Appends to the same tag used by declarations and earlier callbacks. */
    public TagAppender<T> tag(TagKey<T> tag) {
        if (!tag.isFor(registry)) {
            throw new IllegalArgumentException("Tag " + tag.location() + " does not belong to " + registry.identifier());
        }
        return builder.apply(tag);
    }

    /** Resolves a registered instance. Key-only declarations never scan the registry. */
    public ResourceKey<T> key(T value) {
        if (keysByValue == null) {
            keysByValue = new IdentityHashMap<>();
            registryLookup.lookupOrThrow(registry).listElements()
                .forEach(ref -> keysByValue.put(ref.value(), ref.key()));
        }
        ResourceKey<T> key = keysByValue.get(value);
        if (key == null) {
            throw new IllegalArgumentException("Unregistered value in " + registry.identifier() + ": " + value);
        }
        return key;
    }
}
