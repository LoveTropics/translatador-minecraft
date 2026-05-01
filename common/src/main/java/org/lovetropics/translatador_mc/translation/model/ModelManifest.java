package org.lovetropics.translatador_mc.translation.model;

import com.google.common.hash.HashCode;
import com.google.common.hash.Hashing;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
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
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public record ModelManifest(
        Map<LanguagePair, ModelConfig> models
) {
    private static final Codec<ModelManifest> CODEC = Codec.unboundedMap(LanguagePair.CODEC, ModelConfig.CODEC).xmap(ModelManifest::new, ModelManifest::models);

    public static ModelManifest loadBundled() {
        final InputStream input = Objects.requireNonNull(ModelRepository.class.getResourceAsStream("/model_manifest.json"), "Missing bundled model manifest");
        try (final Reader reader = new InputStreamReader(input)) {
            final JsonElement json = JsonParser.parseReader(reader);
            return CODEC.parse(JsonOps.INSTANCE, json).getOrThrow(error -> new IllegalStateException("Bundled model manifest is malformed: " + error));
        } catch (final IOException e) {
            throw new UncheckedIOException("Failed to load bundled model manifest", e);
        }
    }

    public static void main(final String[] args) throws IOException, InterruptedException {
        final URI registryUri = URI.create("https://storage.googleapis.com/moz-fx-translations-data--303e-prod-translations-data/db/models.json");

        final Map<LanguagePair, ModelConfig> models = new HashMap<>();

        try (final HttpClient client = HttpClient.newHttpClient()) {
            final JsonObject registry = JsonParser.parseString(client.send(
                    HttpRequest.newBuilder(registryUri).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            ).body()).getAsJsonObject();

            final String baseMediaUri = registry.get("baseUrl").getAsString();

            for (final Map.Entry<String, JsonElement> entry : registry.getAsJsonObject("models").entrySet()) {
                // why mozilla, why
                if(entry.getKey().startsWith("hbs-")) { continue; }
                if(! entry.getValue().getAsJsonArray().get(0).getAsJsonObject().getAsJsonObject("files").has("vocab")) { continue; }
                final LanguagePair languagePair = LanguagePair.parse(entry.getKey()).getOrThrow();
                final JsonObject modelObject = entry.getValue().getAsJsonArray().get(0).getAsJsonObject();

                final String modelType = modelObject.get("releaseStatus").isJsonNull() ? "" : modelObject.get("releaseStatus").getAsString();

                models.put(languagePair, new ModelConfig(
                        "",
                        loadFile(client, baseMediaUri, modelObject.getAsJsonObject("files").getAsJsonObject("model")),
                        loadFile(client, baseMediaUri, modelObject.getAsJsonObject("files").getAsJsonObject("vocab")),
                        Optional.empty(),
                        Optional.of(loadFile(client, baseMediaUri, modelObject.getAsJsonObject("files").getAsJsonObject("lexicalShortlist"))),
                        modelType.equals("Release") ? ModelConfig.Status.PRODUCTION : ModelConfig.Status.DEVELOPMENT
                ));
            }
        }

        final Gson gson = new GsonBuilder().setPrettyPrinting().create();
        final String json = gson.toJson(CODEC.encodeStart(JsonOps.INSTANCE, new ModelManifest(models)).getOrThrow());
        Files.writeString(Path.of("model_manifest.json"), json);
    }

    private static ModelConfig.File loadFile(final HttpClient client, final String baseUri, final JsonObject object) throws IOException, InterruptedException {
        final String modelPath = object.get("path").getAsString();

        final URI uri = URI.create(baseUri + "/" + modelPath);
        final HttpRequest request = HttpRequest.newBuilder(uri).GET().build();
        final HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
        final HashCode hash = Hashing.sha256().hashBytes(response.body());
        return new ModelConfig.File(uri, hash);
    }

    public @Nullable ModelConfig getModel(final LanguagePair languagePair) {
        return models.get(languagePair);
    }
}
