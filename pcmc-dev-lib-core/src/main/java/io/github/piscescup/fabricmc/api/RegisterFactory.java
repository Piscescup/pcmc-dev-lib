package io.github.piscescup.fabricmc.api;

import io.github.piscescup.fabricmc.store.RegistrationContext;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.jetbrains.annotations.NotNull;

/**
 * Creates declarations for one registry and one owning mod.
 *
 * @param <R> the value type of the target registry
 * @author REN YuanTong
 * @since 1.0.0
 */
public abstract class RegisterFactory<R> {
    private final ResourceKey<? extends Registry<R>> registryKey;
    protected final RegistrationContext context;

    protected RegisterFactory(ResourceKey<? extends Registry<R>> registryKey, String namespace) {
        this.registryKey = NullValidation.requireNonNull(registryKey, "registryKey");
        this.context = RegistrationContext.of(namespace);
    }

    /** @return the target registry key */
    public final @NotNull ResourceKey<? extends Registry<R>> registryKey() {
        return registryKey;
    }

    /** @return the owning mod's namespace, including when extending a foreign tag */
    public final @NotNull String namespace() {
        return context.modId();
    }

    /** Resolves a path in this factory's namespace. */
    protected final @NotNull Identifier id(@NotNull String path) {
        return Identifier.fromNamespaceAndPath(namespace(), NullValidation.requireNonNull(path, "path"));
    }
}
