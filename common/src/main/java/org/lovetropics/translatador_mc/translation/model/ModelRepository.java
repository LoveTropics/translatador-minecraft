package org.lovetropics.translatador_mc.translation.model;

import com.google.common.hash.Hashing;
import com.mojang.logging.LogUtils;
import net.minecraft.util.Util;
import org.apache.commons.io.IOUtils;
import org.jspecify.annotations.Nullable;
import org.lovetropics.translatador_mc.TranslatadorMod;
import org.lovetropics.translatador_mc.translation.LanguagePair;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.zip.GZIPInputStream;

public class ModelRepository {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .executor(Util.ioPool())
            .build();

    private static final String USER_AGENT = TranslatadorMod.ID + "/1.0";

    private final ModelCache cache;
    private final ModelManifest manifest;

    public ModelRepository(final Path cacheRoot) {
        cache = new ModelCache(cacheRoot, Hashing.sha256(), GZIPInputStream::new);
        manifest = ModelManifest.loadBundled();
    }

    public @Nullable CompletableFuture<ModelData> load(final LanguagePair languagePair) {
        final ModelConfig config = manifest.getModel(languagePair);
        if (config == null) {
            return null;
        }
        final CompletableFuture<byte[]> model = loadOrFetchCached(config.model());
        final CompletableFuture<byte[]> sourceVocab = loadOrFetchCached(config.sourceVocab());
        final CompletableFuture<byte @Nullable[]> targetVocab = config.targetVocab().isPresent() ? loadOrFetchCached(config.targetVocab().get()) : CompletableFuture.completedFuture(null);
        final CompletableFuture<byte @Nullable[]> shortList = config.shortList().isPresent() ? loadOrFetchCached(config.shortList().get()) : CompletableFuture.completedFuture(null);
        return CompletableFuture.allOf(model, sourceVocab, targetVocab, shortList).thenApply(unused ->
                new ModelData(config.yamlConfig(), model.join(), sourceVocab.join(), targetVocab.join(), shortList.join())
        );
    }

    private CompletableFuture<byte[]> loadOrFetchCached(final ModelConfig.File file) {
        return loadFromCache(file).thenCompose(bytes -> {
            if (bytes != null) {
                return CompletableFuture.completedFuture(bytes);
            }
            return downloadAndStore(file);
        });
    }

    private CompletableFuture<byte @Nullable[]> loadFromCache(final ModelConfig.File file) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return cache.load(file.sha256());
            } catch (final IOException e) {
                LOGGER.warn("Failed to load file from cache, trying to fetch a clean copy", e);
                return null;
            }
        }, Util.ioPool());
    }

    private CompletableFuture<byte[]> downloadAndStore(final ModelConfig.File file) {
        final HttpRequest request = HttpRequest.newBuilder(file.url())
                .header("User-Agent", USER_AGENT)
                .GET()
                .build();
        return CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofInputStream()).thenApplyAsync(response -> {
            try (final InputStream input = response.body()) {
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    final String message = IOUtils.toString(input, StandardCharsets.UTF_8);
                    throw new IOException("Received unexpected status code (" + response.statusCode() + ") when requesting model: " + message);
                }
                return cache.store(file.sha256(), input);
            } catch (final IOException e) {
                throw new UncheckedIOException(e);
            }
        }, Util.ioPool());
    }

}
