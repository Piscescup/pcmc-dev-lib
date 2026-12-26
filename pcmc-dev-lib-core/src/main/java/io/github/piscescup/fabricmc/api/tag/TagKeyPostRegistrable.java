package io.github.piscescup.fabricmc.api.tag;

import io.github.piscescup.fabricmc.constants.MCLanguage;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;

/**
 * A tag declaration identifies a group of entries in a registry.
 *
 * @param <T> the type of the entries in the tag
 * @author REN YuanTong
 * @since 1.0.0
 * @see TagKeyPreRegistrable
 */
public interface TagKeyPostRegistrable<T> {
    /** @return the declared tag */
    @NotNull TagKey<T> get();

    /** @return the tag's identifier */
    default @NotNull Identifier identifier() {
        return get().location();
    }

    /** @return the registry whose entries the tag groups */
    default @NotNull ResourceKey<? extends Registry<T>> tagResourceKey() {
        return get().registry();
    }

    /** Records a localized name for this tag. */
    @NotNull TagKeyPostRegistrable<T> translate(@NotNull MCLanguage lang, @NotNull String translation);

    /** Adds this tag key to a collection and returns this stage. */
    default @NotNull TagKeyPostRegistrable<T> collectsTo(@NotNull Collection<? super TagKey<T>> collection) {
        collection.add(get());
        return this;
    }
}
