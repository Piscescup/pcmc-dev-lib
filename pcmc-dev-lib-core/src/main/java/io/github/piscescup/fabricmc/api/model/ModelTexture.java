package io.github.piscescup.fabricmc.api.model;

import net.minecraft.resources.Identifier;

import java.util.Objects;

/**
 * A sprite, without the textures/ directory or .png extension. Unqualified paths
 * are relative to the entry's item/ or block/ folder. Namespaced IDs are exact.
 */
public record ModelTexture(String path) {
    public ModelTexture {
        Objects.requireNonNull(path, "path");
        var id = Identifier.tryParse(path);
        if (id == null || path.startsWith(":") || path.endsWith(".png")) {
            throw new IllegalArgumentException("Invalid sprite path '" + path + "'");
        }
        for (String part : id.getPath().split("/", -1)) {
            if (part.isEmpty() || part.equals(".") || part.equals("..")) {
                throw new IllegalArgumentException("Invalid sprite path '" + path + "'");
            }
        }
    }

    public ModelTexture(Identifier id) {
        this(id.toString());
    }

    public Identifier resolve(Identifier entry, String folder) {
        return path.indexOf(':') >= 0 ? Identifier.parse(path) : entry.withPath(folder + "/" + path);
    }
}
