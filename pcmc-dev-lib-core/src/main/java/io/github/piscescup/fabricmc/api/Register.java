package io.github.piscescup.fabricmc.api;

import io.github.piscescup.fabricmc.constants.MCLanguage;
import io.github.piscescup.fabricmc.store.RegistrationContext;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;

/** Shared lifecycle for actual registry entries. */
@ApiStatus.Internal
public abstract class Register<V, T extends V, POST extends PostRegistrable<V, T, POST>>
    implements PreRegistrable<POST>, PostRegistrable<V, T, POST>
{
    protected final Registry<V> registry;
    protected final Identifier id;
    protected final ResourceKey<V> resourceKey;
    protected final RegistrationContext context;
    private RegistrationMetadata<V, T> metadata;

    protected Register(Registry<V> registry, Identifier id, RegistrationContext context) {
        this.registry = registry;
        this.id = id;
        this.resourceKey = ResourceKey.create(registry.key(), id);
        this.context = context;
    }

    protected abstract T registerEntry();

    protected abstract POST self();

    protected abstract String translateKey();

    @Override
    public final @NotNull POST register() {
        if (metadata != null) {
            throw new IllegalStateException("Already registered " + resourceKey);
        }
        metadata = new RegistrationMetadata<>(resourceKey, registerEntry());
        return self();
    }

    @Override
    public final @NotNull RegistrationMetadata<V, T> registrationMetadata() {
        if (metadata == null) {
            throw new IllegalStateException("Not yet registered " + resourceKey);
        }
        return metadata;
    }

    @Override
    public final @NotNull POST translate(@NotNull MCLanguage lang, @NotNull String translation) {
        context.addTranslation(lang, translateKey(), translation);
        return self();
    }

    @Override
    public final @NotNull POST collectsTo(@NotNull Collection<? super T> collection) {
        collection.add(get());
        return self();
    }
}
