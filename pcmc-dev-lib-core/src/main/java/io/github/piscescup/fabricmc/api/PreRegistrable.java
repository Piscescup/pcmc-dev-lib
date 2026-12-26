package io.github.piscescup.fabricmc.api;

import org.jetbrains.annotations.NotNull;

/**
 * Completes a declaration and returns its specific post-registration API.
 * The result can describe a registry entry, a tag, or another declaration.
 *
 * @param <POST> the result returned by {@link #register()}
 * @author REN YuanTong
 * @since 1.0.0
 */
@FunctionalInterface
public interface PreRegistrable<POST> {
    /** @return the completed declaration */
    @NotNull
    POST register();
}
