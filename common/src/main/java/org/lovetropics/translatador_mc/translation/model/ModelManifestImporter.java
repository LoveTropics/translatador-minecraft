package org.lovetropics.translatador_mc.translation.model;

import com.google.common.base.Splitter;
import com.google.common.hash.HashCode;
import com.google.common.hash.Hashing;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.jspecify.annotations.Nullable;
import org.lovetropics.translatador_mc.translation.LanguageCode;
import org.lovetropics.translatador_mc.translation.LanguagePair;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.StreamSupport;

public class ModelManifestImporter {
    private static final Splitter LANGUAGE_PAIR_SPLITTER = Splitter.on('-').limit(2);

    // For now, prefer smallest model available
    private static final List<String> ARCHITECTURE_PREFERENCE_ORDER = List.of(
            "tiny",
            "base-memory",
            "base"
    );
    private static final Comparator<String> ARCHITECTURE_COMPARATOR = Comparator.comparing(architecture -> {
        final int order = ARCHITECTURE_PREFERENCE_ORDER.indexOf(architecture);
        return order == -1 ? Integer.MAX_VALUE : order;
    });

    static void main() throws IOException, InterruptedException {
        final URI registryUri = URI.create("https://storage.googleapis.com/moz-fx-translations-data--303e-prod-translations-data/db/models.json");

        final Map<LanguagePair, ModelConfig> models = new HashMap<>();

        try (final HttpClient client = HttpClient.newHttpClient()) {
            final JsonObject registry = JsonParser.parseString(client.send(
                    HttpRequest.newBuilder(registryUri).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            ).body()).getAsJsonObject();

            final String baseMediaUri = registry.get("baseUrl").getAsString();

            for (final Map.Entry<String, JsonElement> entry : registry.getAsJsonObject("models").entrySet()) {
                final LanguagePair languagePair = tryParseLanguagePair(entry.getKey());
                if (languagePair == null) {
                    System.out.println("Ignoring model with unrecognized key: " + entry.getKey());
                    continue;
                }

                final JsonArray modelArray = entry.getValue().getAsJsonArray();

                final JsonObject modelObject = StreamSupport.stream(modelArray.spliterator(), false)
                        .map(JsonElement::getAsJsonObject)
                        .min(Comparator.comparing(model -> model.get("architecture").getAsString(), ARCHITECTURE_COMPARATOR))
                        .orElseThrow();

                final String releaseStatus = modelObject.get("releaseStatus").isJsonNull() ? "" : modelObject.get("releaseStatus").getAsString();
                final JsonObject filesObject = modelObject.getAsJsonObject("files");

                final ModelConfig.File sourceVocab;
                final Optional<ModelConfig.File> targetVocab;
                if (filesObject.has("vocab")) {
                    sourceVocab = loadFile(client, baseMediaUri, filesObject.getAsJsonObject("vocab"));
                    targetVocab = Optional.empty();
                } else {
                    sourceVocab = loadFile(client, baseMediaUri, filesObject.getAsJsonObject("srcVocab"));
                    targetVocab = Optional.of(loadFile(client, baseMediaUri, filesObject.getAsJsonObject("trgVocab")));
                }

                models.put(languagePair, new ModelConfig(
                        "",
                        loadFile(client, baseMediaUri, filesObject.getAsJsonObject("model")),
                        sourceVocab,
                        targetVocab,
                        Optional.of(loadFile(client, baseMediaUri, filesObject.getAsJsonObject("lexicalShortlist"))),
                        releaseStatus.equals("Release") ? ModelConfig.Status.PRODUCTION : ModelConfig.Status.DEVELOPMENT
                ));
            }
        }

        final Gson gson = new GsonBuilder().setPrettyPrinting().create();
        final String json = gson.toJson(ModelManifest.CODEC.encodeStart(JsonOps.INSTANCE, new ModelManifest(models)).getOrThrow());
        Files.writeString(Path.of("model_manifest.json"), json);
    }

    private static @Nullable LanguagePair tryParseLanguagePair(final String key) {
        final List<String> parts = LANGUAGE_PAIR_SPLITTER.splitToList(key);
        if (parts.size() != 2) {
            return null;
        }
        final LanguageCode source = LanguageCode.byId(parts.getFirst());
        final LanguageCode target = LanguageCode.byId(parts.getLast());
        if (source == null || target == null) {
            return null;
        }
        return new LanguagePair(source, target);
    }

    private static ModelConfig.File loadFile(final HttpClient client, final String baseUri, final JsonObject object) throws IOException, InterruptedException {
        final String modelPath = object.get("path").getAsString();

        final URI uri = URI.create(baseUri + "/" + modelPath);
        System.out.println("Downloading and hashing " + uri);

        final HttpRequest request = HttpRequest.newBuilder(uri).GET().build();
        final HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
        final HashCode hash = Hashing.sha256().hashBytes(response.body());
        return new ModelConfig.File(uri, hash, response.body().length);
    }
}
