package io.github.piscescup.fabricmc.datagen.lang;

import io.github.piscescup.fabricmc.constants.MCLanguage;
import io.github.piscescup.fabricmc.store.lang.LangTranslations;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.core.HolderLookup;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/**
 * Writes the registered names and all extra translations for a single language.
 * Each contributor receives the same Fabric translation builder.
 *
 * @author REN YuanTong
 * @since 1.0.0
 */
public class LanguageGenerator extends FabricLanguageProvider {
    private final LangTranslations translations;
    private final List<BiConsumer<HolderLookup.Provider, TranslationBuilder>> contributors;

    public LanguageGenerator(
        FabricPackOutput output,
        CompletableFuture<HolderLookup.Provider> registries,
        MCLanguage language,
        LangTranslations translations
    ) {
        this(output, registries, language, translations, List.of());
    }

    public LanguageGenerator(
        FabricPackOutput output,
        CompletableFuture<HolderLookup.Provider> registries,
        MCLanguage language,
        LangTranslations translations,
        List<BiConsumer<HolderLookup.Provider, TranslationBuilder>> contributors
    ) {
        super(output, language.getCode(), registries);
        this.translations = NullValidation.requireNonNull(translations, "translations");
        this.contributors = List.copyOf(contributors);
    }

    @Override
    public void generateTranslations(HolderLookup.@NotNull Provider registries, TranslationBuilder builder) {
        translations.translations().forEach(builder::add);
        contributors.forEach(contributor -> contributor.accept(registries, builder));
    }
}
