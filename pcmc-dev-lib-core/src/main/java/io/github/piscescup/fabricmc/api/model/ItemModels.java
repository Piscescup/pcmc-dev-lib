package io.github.piscescup.fabricmc.api.model;

import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Optional;

/** Factories for use with {@code register().model(ItemModels.generated()).get()}. */
public final class ItemModels {
    private ItemModels() {}

    public static ItemModelSpec.Flat generated() {
        return new ItemModelSpec.Flat(ItemModelSpec.Template.GENERATED, Optional.empty());
    }

    public static ItemModelSpec.Flat handheld() {
        return new ItemModelSpec.Flat(ItemModelSpec.Template.HANDHELD, Optional.empty());
    }

    public static ItemModelSpec.Flat handheldRod() {
        return new ItemModelSpec.Flat(ItemModelSpec.Template.HANDHELD_ROD, Optional.empty());
    }

    /** Two or three sprites. Bare paths use the item's namespace and item/ folder. */
    public static ItemModelSpec.Layered layered(String... textures) {
        return new ItemModelSpec.Layered(Arrays.stream(textures).map(ModelTexture::new).toList());
    }

    /** Two or three exact sprite IDs. */
    public static ItemModelSpec.Layered layered(Identifier first, Identifier second, Identifier... overlays) {
        var layers = new ArrayList<ModelTexture>();
        layers.add(new ModelTexture(first));
        layers.add(new ModelTexture(second));
        for (Identifier overlay : overlays) layers.add(new ModelTexture(overlay));
        return new ItemModelSpec.Layered(layers);
    }

    public static ItemModelSpec.Existing existing(Identifier modelId) {
        return new ItemModelSpec.Existing(modelId);
    }
}
