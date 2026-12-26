package io.github.piscescup.fabricmc.api.tag;

import io.github.piscescup.fabricmc.constants.MCLanguage;
import io.github.piscescup.fabricmc.store.RegistrationContext;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import org.jetbrains.annotations.NotNull;

final class TagKeyRegister<T> implements TagKeyPreRegistrable<T>, TagKeyPostRegistrable<T> {
    private final RegistrationContext context;
    private final TagKey<T> tagKey;

    TagKeyRegister(RegistrationContext context, TagKey<T> tagKey) {
        this.context = context;
        this.tagKey = tagKey;
    }

    @Override
    public TagKeyPreRegistrable<T> add(@NotNull Identifier id) {
        return addRegistryKey(ResourceKey.create(tagKey.registry(), NullValidation.requireNonNull(id, "id")));
    }

    @Override
    public TagKeyPreRegistrable<T> addEntry(@NotNull T entry) {
        context.addTagEntry(tagKey, entry);
        return this;
    }

    @Override
    public TagKeyPreRegistrable<T> addTag(@NotNull TagKey<T> included) {
        context.includeTag(tagKey, included);
        return this;
    }

    @Override
    public TagKeyPreRegistrable<T> addRegistryKey(@NotNull ResourceKey<T> key) {
        context.addTagKey(tagKey, key);
        return this;
    }

    @Override
    public @NotNull TagKeyPostRegistrable<T> register() {
        return this;
    }

    @Override
    public @NotNull TagKey<T> get() {
        return tagKey;
    }

    @Override
    public @NotNull TagKeyPostRegistrable<T> translate(@NotNull MCLanguage lang, @NotNull String translation) {
        context.addTranslation(lang, tagKey.getTranslationKey(), translation);
        return this;
    }
}
