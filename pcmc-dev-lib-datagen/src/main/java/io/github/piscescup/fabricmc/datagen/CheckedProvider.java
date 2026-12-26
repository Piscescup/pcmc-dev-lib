package io.github.piscescup.fabricmc.datagen;

import com.google.common.hash.HashCode;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Stage one provider's writes so checks see the current native outputs, including
 * callbacks and unchanged files, before committing them to Minecraft's hash cache.
 */
record CheckedProvider(DataProvider delegate, Path root, Consumer<Map<String, JsonObject>> check)
    implements DataProvider {
    private record File(byte[] bytes, HashCode hash) {}

    @Override
    public String getName() {
        return delegate.getName();
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        Map<Path, File> pending = new ConcurrentHashMap<>();
        return delegate.run((path, bytes, hash) -> {
            if (pending.putIfAbsent(path, new File(bytes, hash)) != null) {
                throw new IllegalStateException("Duplicate output " + path);
            }
        }).thenRun(() -> {
            Map<String, JsonObject> files = new TreeMap<>();
            pending.forEach((path, file) -> {
                String name = root.relativize(path).toString().replace('\\', '/');
                var json = JsonParser.parseString(new String(file.bytes(), StandardCharsets.UTF_8));
                files.put(name, json.getAsJsonObject());
            });
            check.accept(files);
            pending.forEach((path, file) -> {
                try {
                    cache.writeIfNeeded(path, file.bytes(), file.hash());
                } catch (IOException e) {
                    throw new UncheckedIOException("Failed to write " + path, e);
                }
            });
        });
    }
}
