package io.github.piscescup.fabricmc.datagen.model;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/** Adds native callbacks to the same blockstate, item and model outputs as the declarations. */
@Environment(EnvType.CLIENT)
public final class ModelGenerationContext {
    final List<Consumer<BlockModelGenerators>> blocks = new ArrayList<>();
    final List<Consumer<ItemModelGenerators>> items = new ArrayList<>();

    ModelGenerationContext() {}

    /** Append block models and states after the registered blocks. */
    public ModelGenerationContext blocks(Consumer<BlockModelGenerators> callback) {
        blocks.add(Objects.requireNonNull(callback, "callback"));
        return this;
    }

    /** Append item models after the registered items. */
    public ModelGenerationContext items(Consumer<ItemModelGenerators> callback) {
        items.add(Objects.requireNonNull(callback, "callback"));
        return this;
    }
}
