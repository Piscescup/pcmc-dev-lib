package io.github.piscescup.fabricmc.store;

import io.github.piscescup.fabricmc.constants.MCLanguage;
import io.github.piscescup.fabricmc.store.lang.ReadableTranslationsHolder;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

final class MutableTranslationsHolder implements ReadableTranslationsHolder {
    private final Map<MCLanguage, MutableLangTranslations> translations = new EnumMap<>(MCLanguage.class);

    void add(MCLanguage language, String key, String translation) {
        translations(language).add(key, translation);
    }

    @Override
    public List<MCLanguage> languages() {
        return translations.entrySet().stream()
            .filter(entry -> !entry.getValue().translations().isEmpty())
            .map(Map.Entry::getKey).toList();
    }

    @Override
    public @NotNull MutableLangTranslations translations(@NotNull MCLanguage language) {
        return translations.computeIfAbsent(
            NullValidation.requireNonNull(language, "language"), _ -> new MutableLangTranslations()
        );
    }
}
