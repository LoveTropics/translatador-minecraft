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
import org.lovetropics.translatador_mc.translation.LanguagePair;

import javax.annotation.Nullable;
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
        final URI registryUri = URI.create("https://raw.githubusercontent.com/mozilla/firefox-translations-models/6d33a2784c8690618eb72cb60ba04ee997830c89/registry.json");
        final String baseMediaUri = "https://media.githubusercontent.com/media/mozilla/firefox-translations-models/6d33a2784c8690618eb72cb60ba04ee997830c89";

        final Map<LanguagePair, ModelConfig> models = new HashMap<>();

        try (final HttpClient client = HttpClient.newHttpClient()) {
            final JsonObject registry = JsonParser.parseString(client.send(
                    HttpRequest.newBuilder(registryUri).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            ).body()).getAsJsonObject();

            for (final Map.Entry<String, JsonElement> entry : registry.entrySet()) {
                final LanguagePair languagePair = LanguagePair.parse(entry.getKey()).getOrThrow();
                final JsonObject modelObject = entry.getValue().getAsJsonObject();

                final String modelType = modelObject.get("model").getAsJsonObject().get("modelType").getAsString();
                final String modelBaseUri = baseMediaUri + "/models/" + modelType + "/" + languagePair;

                models.put(languagePair, new ModelConfig(
                        "",
                        loadFile(client, modelBaseUri, modelObject.get("model").getAsJsonObject()),
                        loadFile(client, modelBaseUri, modelObject.get("vocab").getAsJsonObject()),
                        Optional.empty(),
                        Optional.of(loadFile(client, modelBaseUri, modelObject.get("lex").getAsJsonObject())),
                        modelType.equals("prod") ? ModelConfig.Status.PRODUCTION : ModelConfig.Status.DEVELOPMENT
                ));
            }
        }

        final Gson gson = new GsonBuilder().setPrettyPrinting().create();
        final String json = gson.toJson(CODEC.encodeStart(JsonOps.INSTANCE, new ModelManifest(models)).getOrThrow());
        Files.writeString(Path.of("model_manifest.json"), json);
    }

    private static ModelConfig.File loadFile(final HttpClient client, final String baseUri, final JsonObject object) throws IOException, InterruptedException {
        final String name = object.get("name").getAsString();

        final URI uri = URI.create(baseUri + "/" + name + ".gz");
        final HttpRequest request = HttpRequest.newBuilder(uri).GET().build();
        final HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
        final HashCode hash = Hashing.sha256().hashBytes(response.body());
        return new ModelConfig.File(uri, hash);
    }

    @Nullable
    public ModelConfig getModel(final LanguagePair languagePair) {
        return models.get(languagePair);
    }
}
