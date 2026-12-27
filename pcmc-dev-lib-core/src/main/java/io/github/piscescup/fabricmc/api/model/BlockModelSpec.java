package io.github.piscescup.fabricmc.api.model;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import java.util.Objects;
import java.util.Optional;

/**
 * A blockstate and its models. Each texture override returns a new declaration.
 */
public sealed interface BlockModelSpec {
    record CubeAll(Optional<ModelTexture> texture) implements BlockModelSpec {
        public CubeAll {
            Objects.requireNonNull(texture, "texture");
        }

        public CubeAll texture(String path) {
            return new CubeAll(Optional.of(new ModelTexture(path)));
        }

        public CubeAll texture(Identifier id) {
            return texture(id.toString());
        }
    }

    /**
     * A slab, stairs or wall sharing a base block's single sprite. A double slab
     * references the base model. This declaration never generates the base itself.
     * @param base registered source block
     */
    record FamilyMember(Block base) implements BlockModelSpec {
        /**
         * Creates a variant model declaration.
         * @param base registered source block
         */
        public FamilyMember {
            Objects.requireNonNull(base, "base");
        }
    }

    record CubeBottomTop(
        Optional<ModelTexture> bottom, Optional<ModelTexture> top, Optional<ModelTexture> side
    ) implements BlockModelSpec {
        public CubeBottomTop {
            Objects.requireNonNull(bottom, "bottom");
            Objects.requireNonNull(top, "top");
            Objects.requireNonNull(side, "side");
        }

        public CubeBottomTop bottom(String path) {
            return new CubeBottomTop(Optional.of(new ModelTexture(path)), top, side);
        }

        public CubeBottomTop bottom(Identifier id) {
            return bottom(id.toString());
        }

        public CubeBottomTop top(String path) {
            return new CubeBottomTop(bottom, Optional.of(new ModelTexture(path)), side);
        }

        public CubeBottomTop top(Identifier id) {
            return top(id.toString());
        }

        public CubeBottomTop side(String path) {
            return new CubeBottomTop(bottom, top, Optional.of(new ModelTexture(path)));
        }

        public CubeBottomTop side(Identifier id) {
            return side(id.toString());
        }
    }

    /**
     * A column using _side and _top textures, optionally rotated by the block's AXIS property.
     */
    record Column(boolean rotated, Optional<ModelTexture> side, Optional<ModelTexture> end) implements BlockModelSpec {
        public Column {
            Objects.requireNonNull(side, "side");
            Objects.requireNonNull(end, "end");
        }

        public Column side(String path) {
            return new Column(rotated, Optional.of(new ModelTexture(path)), end);
        }

        public Column side(Identifier id) {
            return side(id.toString());
        }

        public Column end(String path) {
            return new Column(rotated, side, Optional.of(new ModelTexture(path)));
        }

        public Column end(Identifier id) {
            return end(id.toString());
        }
    }

    /**
     * Untinted plant with a flat inventory model using the same sprite.
     */
    record Cross(Optional<ModelTexture> texture) implements BlockModelSpec {
        public Cross {
            Objects.requireNonNull(texture, "texture");
        }

        public Cross texture(String path) {
            return new Cross(Optional.of(new ModelTexture(path)));
        }

        public Cross texture(Identifier id) {
            return texture(id.toString());
        }
    }

    /**
     * The false state uses the base model. The true state appends the suffix to model and sprite.
     */
    record BooleanCube(BooleanProperty property, String trueSuffix) implements BlockModelSpec {
        public BooleanCube {
            Objects.requireNonNull(property, "property");
            if (trueSuffix.isEmpty() || !Identifier.isValidPath(trueSuffix) || trueSuffix.contains("/")) {
                throw new IllegalArgumentException("Invalid model suffix '" + trueSuffix + "'");
            }
        }
    }

    /**
     * Reference a model without generating geometry for it.
     */
    record Existing(Identifier modelId) implements BlockModelSpec {
        public Existing {
            Objects.requireNonNull(modelId, "modelId");
        }
    }
}
