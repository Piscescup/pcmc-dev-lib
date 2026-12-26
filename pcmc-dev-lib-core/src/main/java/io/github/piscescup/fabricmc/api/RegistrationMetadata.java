package io.github.piscescup.fabricmc.api;

import io.github.piscescup.pcommon.lang.validation.NullValidation;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.jetbrains.annotations.NotNull;

/**
 * The identity and value of a registered entry.
 *
 * @param <R> the registry's base type
 * @param <T> the concrete entry type
 * @param resourceKey the registry key of the entry
 * @param entry the registered instance
 * @author REN YuanTong
 * @since 1.0.0
 */
public record RegistrationMetadata<R, T extends R>(@NotNull ResourceKey<R> resourceKey, @NotNull T entry) {
    public RegistrationMetadata {
        NullValidation.requireNonNull(resourceKey, "resourceKey");
        NullValidation.requireNonNull(entry, "entry");
    }

    /** @return the identifier carried by the resource key */
    public @NotNull Identifier identifier() {
        return resourceKey.identifier();
    }
}
