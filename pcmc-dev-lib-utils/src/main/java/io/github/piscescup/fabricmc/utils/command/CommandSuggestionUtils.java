package io.github.piscescup.fabricmc.utils.command;

import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.concurrent.CompletableFuture;

/**
 *
 * @author REN YuanTong
 * @since 1.0.0
 * @see CmdSuggestionBuilder
 * @deprecated Use {@link CmdSuggestionBuilder} instead.
 */
@Deprecated
public final class CommandSuggestionUtils {
    private CommandSuggestionUtils() {}

    public static CompletableFuture<Suggestions> suggestionFrom(
        final @NotNull SuggestionsBuilder builder,
        final byte num
    ) {
        NullValidation.requireNonNull(builder, "builder");

        builder.suggest(String.valueOf(num));

        return builder.buildFuture();
    }

    public static CompletableFuture<Suggestions> suggestionFrom(
        final @NotNull SuggestionsBuilder builder,
        final short num
    ) {
        NullValidation.requireNonNull(builder, "builder");

        builder.suggest(String.valueOf(num));

        return builder.buildFuture();
    }

    public static CompletableFuture<Suggestions> suggestionFrom(
        final @NotNull SuggestionsBuilder builder,
        final int num
    ) {
        NullValidation.requireNonNull(builder, "builder");

        builder.suggest(String.valueOf(num));

        return builder.buildFuture();
    }

    public static CompletableFuture<Suggestions> suggestionFrom(
        final @NotNull SuggestionsBuilder builder,
        final long num
    ) {
        NullValidation.requireNonNull(builder, "builder");

        builder.suggest(String.valueOf(num));

        return builder.buildFuture();
    }

    public static CompletableFuture<Suggestions> suggestionFrom(
        final @NotNull SuggestionsBuilder builder,
        final char num
    ) {
        NullValidation.requireNonNull(builder, "builder");

        builder.suggest(String.valueOf(num));

        return builder.buildFuture();
    }

    public static CompletableFuture<Suggestions> suggestionFrom(
        final @NotNull SuggestionsBuilder builder,
        final float num
    ) {
        NullValidation.requireNonNull(builder, "builder");

        builder.suggest(String.valueOf(num));

        return builder.buildFuture();
    }

    public static CompletableFuture<Suggestions> suggestionFrom(
        final @NotNull SuggestionsBuilder builder,
        final double num
    ) {
        NullValidation.requireNonNull(builder, "builder");

        builder.suggest(String.valueOf(num));

        return builder.buildFuture();
    }

    public static CompletableFuture<Suggestions> suggestionFrom(
        final @NotNull SuggestionsBuilder builder,
        final boolean b
    ) {
        NullValidation.requireNonNull(builder, "builder");

        builder.suggest(String.valueOf(b));

        return builder.buildFuture();
    }

    public static <T> CompletableFuture<Suggestions> suggestionFrom(
        final @NotNull SuggestionsBuilder builder,
        final T b
    ) {
        NullValidation.requireNonNull(builder, "builder");

        builder.suggest(String.valueOf(b));

        return builder.buildFuture();
    }

    public static <T extends CommandSuggestible> CompletableFuture<Suggestions> customSuggestionFrom(
        final @NotNull SuggestionsBuilder builder,
        final T b
    ) {
        NullValidation.requireNonNull(builder, "builder");

        builder.suggest(b.toSuggestionString());

        return builder.buildFuture();
    }

    public static <E extends Enum<E>> CompletableFuture<Suggestions> suggestionFromEnum(
        final @NotNull SuggestionsBuilder builder,
        final @NotNull Class<E> clazz
    ) {
        NullValidation.requireNonNull(builder, "builder");
        NullValidation.requireNonNull(clazz, "clazz");

        Arrays.stream(clazz.getEnumConstants())
            .map(Enum::name)
            .map(String::toLowerCase)
            .forEach(builder::suggest);

        return builder.buildFuture();
    }

    public static <E extends Enum<E> & CommandSuggestible> CompletableFuture<Suggestions> customSuggestionFromEnumCustom(
        final @NotNull SuggestionsBuilder builder,
        final @NotNull Class<E> clazz
    ) {
        NullValidation.requireNonNull(builder, "builder");
        NullValidation.requireNonNull(clazz, "clazz");

        Arrays.stream(clazz.getEnumConstants())
            .map(CommandSuggestible::toSuggestionString)
            .forEach(builder::suggest);
        return builder.buildFuture();
    }

    public static <T> CompletableFuture<Suggestions> suggestionFromIterable(
        final @NotNull SuggestionsBuilder builder,
        final @NotNull Iterable<T> iterable
    ) {
        NullValidation.requireNonNull(builder, "builder");
        NullValidation.requireNonNull(iterable, "iterable");

        iterable.forEach(t -> builder.suggest(t.toString()));
        return builder.buildFuture();
    }

    public static <T extends CommandSuggestible> CompletableFuture<Suggestions> customSuggestionFromIterable(
        final @NotNull SuggestionsBuilder builder,
        final @NotNull Iterable<T> iterable
    ) {
        NullValidation.requireNonNull(builder, "builder");
        NullValidation.requireNonNull(iterable, "iterable");

        iterable.forEach(t -> builder.suggest(t.toSuggestionString()));
        return builder.buildFuture();
    }

    public static CompletableFuture<Suggestions> suggestionFromArray(
        final @NotNull SuggestionsBuilder builder,
        final byte @NotNull [] array
    ) {
        NullValidation.requireNonNull(builder, "builder");

        for (var b : array) {
            suggestionFrom(builder, b);
        }

        return builder.buildFuture();
    }

    public static CompletableFuture<Suggestions> suggestionFromArray(
        final @NotNull SuggestionsBuilder builder,
        final short @NotNull [] array
    ) {
        NullValidation.requireNonNull(builder, "builder");

        for (var b : array) {
            suggestionFrom(builder, b);
        }

        return builder.buildFuture();
    }

    public static CompletableFuture<Suggestions> suggestionFromArray(
        final @NotNull SuggestionsBuilder builder,
        final int @NotNull [] array
    ) {
        NullValidation.requireNonNull(builder, "builder");

        for (var b : array) {
            suggestionFrom(builder, b);
        }

        return builder.buildFuture();
    }

    public static CompletableFuture<Suggestions> suggestionFromArray(
        final @NotNull SuggestionsBuilder builder,
        final long @NotNull [] array
    ) {
        NullValidation.requireNonNull(builder, "builder");

        for (var b : array) {
            suggestionFrom(builder, b);
        }

        return builder.buildFuture();
    }

    public static CompletableFuture<Suggestions> suggestionFromArray(
        final @NotNull SuggestionsBuilder builder,
        final char @NotNull [] array
    ) {
        NullValidation.requireNonNull(builder, "builder");

        for (var b : array) {
            suggestionFrom(builder, b);
        }

        return builder.buildFuture();
    }

    public static CompletableFuture<Suggestions> suggestionFromArray(
        final @NotNull SuggestionsBuilder builder,
        final float @NotNull [] array
    ) {
        NullValidation.requireNonNull(builder, "builder");

        for (var b : array) {
            suggestionFrom(builder, b);
        }

        return builder.buildFuture();
    }

    public static CompletableFuture<Suggestions> suggestionFromArray(
        final @NotNull SuggestionsBuilder builder,
        final double @NotNull [] array
    ) {
        NullValidation.requireNonNull(builder, "builder");

        for (var b : array) {
            suggestionFrom(builder, b);
        }

        return builder.buildFuture();
    }

    public static <T> CompletableFuture<Suggestions> suggestionFromArray(
        final @NotNull SuggestionsBuilder builder,
        final @NotNull T[] array
    ) {
        NullValidation.requireNonNull(builder, "builder");
        NullValidation.requireAllNonNull(array, "array");

        Arrays.stream(array)
            .map(Object::toString)
            .forEach(builder::suggest);

        return builder.buildFuture();
    }

    public static <T extends CommandSuggestible> CompletableFuture<Suggestions> customSuggestionFromArray(
        final @NotNull SuggestionsBuilder builder,
        final @NotNull T[] array
    ) {
        NullValidation.requireNonNull(builder, "builder");
        NullValidation.requireAllNonNull(array, "array");

        Arrays.stream(array)
            .map(CommandSuggestible::toSuggestionString)
            .forEach(builder::suggest);

        return builder.buildFuture();
    }

    public static CompletableFuture<Suggestions> suggestionFrom(
        final @NotNull SuggestionsBuilder builder,
        final byte... nums
    ) {
        NullValidation.requireNonNull(builder, "builder");
        NullValidation.requireNonNull(nums, "nums");
        return suggestionFromArray(builder, nums);
    }

    public static CompletableFuture<Suggestions> suggestionFrom(
        final @NotNull SuggestionsBuilder builder,
        final short ... nums
    ) {
        NullValidation.requireNonNull(builder, "builder");
        NullValidation.requireNonNull(nums, "nums");
        return suggestionFromArray(builder, nums);
    }

    public static CompletableFuture<Suggestions> suggestionFrom(
        final @NotNull SuggestionsBuilder builder,
        final int ... nums
    ) {
        NullValidation.requireNonNull(builder, "builder");
        NullValidation.requireNonNull(nums, "nums");
        return suggestionFromArray(builder, nums);
    }

    public static CompletableFuture<Suggestions> suggestionFrom(
        final @NotNull SuggestionsBuilder builder,
        final long ... nums
    ) {
        NullValidation.requireNonNull(builder, "builder");
        NullValidation.requireNonNull(nums, "nums");
        return suggestionFromArray(builder, nums);
    }

    public static CompletableFuture<Suggestions> suggestionFrom(
        final @NotNull SuggestionsBuilder builder,
        final char ... nums
    ) {
        NullValidation.requireNonNull(builder, "builder");
        NullValidation.requireNonNull(nums, "nums");
        return suggestionFromArray(builder, nums);
    }

    public static CompletableFuture<Suggestions> suggestionFrom(
        final @NotNull SuggestionsBuilder builder,
        final float ... nums
    ) {
        NullValidation.requireNonNull(builder, "builder");
        NullValidation.requireNonNull(nums, "nums");
        return suggestionFromArray(builder, nums);
    }

    public static CompletableFuture<Suggestions> suggestionFrom(
        final @NotNull SuggestionsBuilder builder,
        final double ... nums
    ) {
        NullValidation.requireNonNull(builder, "builder");
        NullValidation.requireNonNull(nums, "nums");
        return suggestionFromArray(builder, nums);
    }

    @SafeVarargs
    public static <T> CompletableFuture<Suggestions> suggestionFrom(
        final @NotNull SuggestionsBuilder builder,
        final T ... nums
    ) {
        NullValidation.requireNonNull(builder, "builder");
        NullValidation.requireNonNull(nums, "nums");
        return suggestionFromArray(builder, nums);
    }

    @SafeVarargs
    public static <T extends CommandSuggestible> CompletableFuture<Suggestions> customSuggestionFrom(
        final @NotNull SuggestionsBuilder builder,
        final T ... nums
    ) {
        NullValidation.requireNonNull(builder, "builder");
        NullValidation.requireNonNull(nums, "nums");
        return customSuggestionFromArray(builder, nums);
    }
    
}
