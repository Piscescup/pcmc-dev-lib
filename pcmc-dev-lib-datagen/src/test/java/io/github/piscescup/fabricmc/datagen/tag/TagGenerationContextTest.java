package io.github.piscescup.fabricmc.datagen.tag;

import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.data.tags.TagAppender;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagBuilder;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagKey;
import org.junit.jupiter.api.Test;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class TagGenerationContextTest {
    @Test
    void appendersReuseTheNativeBuilderAndValidateRegistryIdentity() {
        ResourceKey<Registry<String>> registry = ResourceKey.createRegistryKey(Identifier.parse("example:strings"));
        ResourceKey<Registry<String>> other = ResourceKey.createRegistryKey(Identifier.parse("example:other"));
        var lookup = HolderLookup.Provider.create(Stream.empty());
        var builder = TagBuilder.create();
        var tags = new TagGenerationContext<>(lookup, registry, key -> TagAppender.forBuilder(builder));
        var group = TagKey.create(registry, Identifier.parse("example:group"));
        var first = ResourceKey.create(registry, Identifier.parse("example:first"));
        var second = ResourceKey.create(registry, Identifier.parse("example:second"));
        tags.tag(group).add(first);
        tags.tag(group).addOptional(second);

        assertSame(lookup, tags.registryLookup());
        var entries = TagEntry.CODEC.listOf().encodeStart(JsonOps.INSTANCE, builder.build()).getOrThrow().getAsJsonArray();
        assertEquals(2, entries.size());
        assertEquals("example:first", entries.get(0).getAsString());
        assertEquals("example:second", entries.get(1).getAsJsonObject().get("id").getAsString());
        assertFalse(entries.get(1).getAsJsonObject().get("required").getAsBoolean());
        assertThrows(IllegalArgumentException.class, () -> tags.tag(TagKey.create(other, group.location())));
    }
}
