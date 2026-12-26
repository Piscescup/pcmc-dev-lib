package io.github.piscescup.fabricmc.api.model;

import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Client-independent item appearance. Instances can be shared across registrations.
 */
public sealed interface ItemModelSpec {
    enum Template {
        GENERATED,
        HANDHELD,
        HANDHELD_ROD
    }

    /**
     * A single sprite, defaulting to item/&lt;item path&gt;.
     */
    record Flat(Template template, Optional<ModelTexture> texture) implements ItemModelSpec {
        public Flat {
            Objects.requireNonNull(template, "template");
            Objects.requireNonNull(texture, "texture");
        }

        public Flat texture(String path) {
            return new Flat(template, Optional.of(new ModelTexture(path)));
        }

        public Flat texture(Identifier id) {
            return texture(id.toString());
        }
    }

    /**
     * Sprites ordered from layer0 to the top overlay.
     */
    record Layered(List<ModelTexture> layers) implements ItemModelSpec {
        public Layered {
            layers = List.copyOf(layers);
            if (layers.size() < 2 || layers.size() > 3) {
                throw new IllegalArgumentException("Expected two or three item layers, got " + layers.size());
            }
        }
    }

    /**
     * Generates only the client item definition. The referenced model is supplied separately.
     */
    record Existing(Identifier modelId) implements ItemModelSpec {
        public Existing {
            Objects.requireNonNull(modelId, "modelId");
        }
    }
}
