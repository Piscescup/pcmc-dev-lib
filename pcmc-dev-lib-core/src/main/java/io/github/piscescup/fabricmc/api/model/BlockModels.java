package io.github.piscescup.fabricmc.api.model;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import java.util.Optional;

/** Factories for use with {@code register().model(BlockModels.cubeAll()).get()}. */
public final class BlockModels {
    private BlockModels() {}

    public static BlockModelSpec.CubeAll cubeAll() {
        return new BlockModelSpec.CubeAll(Optional.empty());
    }

    /**
     * Uses the base's collected {@link #cubeAll()} sprite, including overrides.
     * An undeclared base or an existing model uses the base's default block sprite.
     * @param base registered block that supplies the sprite and full slab model
     * @return a model declaration for a slab, stairs or wall
     */
    public static BlockModelSpec.FamilyMember familyMember(Block base) {
        return new BlockModelSpec.FamilyMember(base);
    }

    public static BlockModelSpec.CubeBottomTop cubeBottomTop() {
        return new BlockModelSpec.CubeBottomTop(Optional.empty(), Optional.empty(), Optional.empty());
    }

    public static BlockModelSpec.Column column() {
        return new BlockModelSpec.Column(false, Optional.empty(), Optional.empty());
    }

    public static BlockModelSpec.Column rotatedPillar() {
        return new BlockModelSpec.Column(true, Optional.empty(), Optional.empty());
    }

    public static BlockModelSpec.Cross cross() {
        return new BlockModelSpec.Cross(Optional.empty());
    }

    public static BlockModelSpec.BooleanCube booleanCube(BooleanProperty property, String trueSuffix) {
        return new BlockModelSpec.BooleanCube(property, trueSuffix);
    }

    public static BlockModelSpec.Existing existing(Identifier modelId) {
        return new BlockModelSpec.Existing(modelId);
    }
}
