package org.lovetropics.translatador_mc.translation.model;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import org.jspecify.annotations.Nullable;
import org.lovetropics.translatador_mc.translation.LanguagePair;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.Objects;

public record ModelManifest(
        Map<LanguagePair, ModelConfig> models
) {
    public static final Codec<ModelManifest> CODEC = Codec.unboundedMap(LanguagePair.CODEC, ModelConfig.CODEC).xmap(ModelManifest::new, ModelManifest::models);

    public static ModelManifest loadBundled() {
        final InputStream input = Objects.requireNonNull(ModelRepository.class.getResourceAsStream("/model_manifest.json"), "Missing bundled model manifest");
        try (final Reader reader = new InputStreamReader(input)) {
            final JsonElement json = JsonParser.parseReader(reader);
            return CODEC.parse(JsonOps.INSTANCE, json).getOrThrow(error -> new IllegalStateException("Bundled model manifest is malformed: " + error));
        } catch (final IOException e) {
            throw new UncheckedIOException("Failed to load bundled model manifest", e);
        }
    }

    public @Nullable ModelConfig getModel(final LanguagePair languagePair) {
        return models.get(languagePair);
    }
}
