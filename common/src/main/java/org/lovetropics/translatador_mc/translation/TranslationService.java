package org.lovetropics.translatador_mc.translation;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.common.util.concurrent.MoreExecutors;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.mojang.logging.LogUtils;
import net.minecraft.util.StringUtil;
import org.lovetropics.translatador.ModelException;
import org.lovetropics.translatador.TranslationBatch;
import org.lovetropics.translatador.TranslationException;
import org.lovetropics.translatador.TranslationModel;
import org.lovetropics.translatador_mc.translation.model.ModelData;
import org.lovetropics.translatador_mc.translation.model.ModelRepository;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.time.Duration;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TranslationService implements AutoCloseable {
    private static final Duration CACHE_EXPIRY_TIME = Duration.ofMinutes(5);

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final TranslationBatch NO_RESULT = TranslationBatch.of();

    private final ExecutorService executor = createExecutor();
    private final LanguageCode pivotLanguage;
    private final LoadingCache<LanguagePair, ModelHolder> modelCache;

    public TranslationService(final LanguageCode pivotLanguage, final ModelRepository modelRepository) {
        this.pivotLanguage = pivotLanguage;
        modelCache = CacheBuilder.newBuilder()
                .expireAfterAccess(CACHE_EXPIRY_TIME)
                .<LanguagePair, ModelHolder>removalListener(notification -> notification.getValue().close())
                .build(new CacheLoader<>() {
                    @Override
                    public ModelHolder load(final LanguagePair languagePair) {
                        return loadModel(modelRepository, languagePair);
                    }
                });
    }

    // Each model enforces sequential access, but translating to multiple languages concurrently is still a good idea
    private static ExecutorService createExecutor() {
        return Executors.newFixedThreadPool(2, new ThreadFactoryBuilder()
                .setNameFormat("translation-service-%d")
                .setDaemon(true)
                .build());
    }

    // TODO: Make the action of downloading a specific model and supporting that translation explicit
    private ModelHolder loadModel(final ModelRepository modelRepository, final LanguagePair languagePair) {
        final CompletableFuture<ModelData> future = modelRepository.load(languagePair);
        if (future == null) {
            return ModelHolder.createEmpty();
        }
        return new ModelHolder(executor, future.handleAsync((modelData, throwable) -> {
            if (throwable != null) {
                LOGGER.error("Failed to load translation model for '{}'", languagePair, throwable);
                return Optional.empty();
            }
            try {
                return Optional.of(modelData.create());
            } catch (final ModelException e) {
                LOGGER.error("Malformed translation model for '{}'", languagePair, e);
                return Optional.empty();
            }
        }, executor));
    }

    private CompletableFuture<TranslationBatch> translateDirect(final TranslationBatch inputBatch, final LanguageCode source, final LanguageCode target) {
        return modelCache.getUnchecked(new LanguagePair(source, target)).translate(inputBatch);
    }

    // Does not take ownership of `inputBatch`, caller is responsible for freeing
    private CompletableFuture<TranslationBatch> translateBatch(final TranslationBatch inputBatch, final LanguageCode source, final LanguageCode target) {
        if (source == target) {
            return CompletableFuture.completedFuture(TranslationBatch.plainCopyOf(inputBatch));
        }
        if (source == pivotLanguage || target == pivotLanguage) {
            return translateDirect(inputBatch, source, target).exceptionally(t -> NO_RESULT);
        } else {
            return translateDirect(inputBatch, source, pivotLanguage)
                    .thenCompose(pivotBatch -> translateDirect(pivotBatch, pivotLanguage, target)
                            .whenComplete((b, t) -> closeSafe(pivotBatch))
                    )
                    .exceptionally(t -> NO_RESULT);
        }
    }

    // TODO: HACK
    private static void closeSafe(final TranslationBatch pivotBatch) {
        if (pivotBatch != NO_RESULT) {
            pivotBatch.close();
        }
    }

    public CompletableFuture<Optional<String>> translate(final String string, final LanguageCode source, final LanguageCode target) {
        return translateBatch(TranslationBatch.of(string), source, target)
                .thenApply(TranslationService::unpackResult);
    }

    public CompletableFuture<Map<LanguageCode, String>> translateMulti(final String string, final LanguageCode source, final Collection<LanguageCode> targets) {
        if (targets.isEmpty()) {
            return CompletableFuture.completedFuture(Map.of());
        }
        return translateBatch(TranslationBatch.of(string), source, pivotLanguage).thenCompose(pivotBatch -> {
            if (pivotBatch == NO_RESULT) {
                return CompletableFuture.completedFuture(Map.of());
            }
            final Map<LanguageCode, CompletableFuture<TranslationBatch>> futures = new EnumMap<>(LanguageCode.class);
            for (final LanguageCode target : targets) {
                futures.put(target, translateBatch(pivotBatch, pivotLanguage, target));
            }
            return CompletableFuture.allOf(futures.values().toArray(new CompletableFuture[0]))
                    .whenComplete((v, t) -> closeSafe(pivotBatch))
                    .thenApply(unused -> {
                        final Map<LanguageCode, String> translations = new EnumMap<>(LanguageCode.class);
                        for (final LanguageCode target : targets) {
                            unpackResult(futures.get(target).join())
                                    .ifPresent(translated -> translations.put(target, translated));
                        }
                        return translations;
                    });
        });
    }

    private static Optional<String> unpackResult(final TranslationBatch batch) {
        try (batch) {
            if (batch == NO_RESULT) {
                return Optional.empty();
            }
            final String translated = batch.get()[0];
            // An empty string is probably not a useful translation (can happen with emojis)
            if (StringUtil.isBlank(translated)) {
                return Optional.empty();
            }
            return Optional.of(translated);
        }
    }

    @Override
    public void close() {
        modelCache.invalidateAll();
        executor.shutdown();
        System.out.println("TranslationService shut down");
    }

    private static class ModelHolder implements AutoCloseable {
        private final Executor executor;
        // Ensure sequential access to the model, and enforce that the model can only be closed once no longer in use
        @Nullable
        private CompletableFuture<Optional<TranslationModel>> modelFuture;

        public ModelHolder(final Executor executor, final CompletableFuture<Optional<TranslationModel>> modelFuture) {
            this.executor = executor;
            this.modelFuture = modelFuture;
        }

        public static ModelHolder createEmpty() {
            return new ModelHolder(MoreExecutors.directExecutor(), CompletableFuture.completedFuture(Optional.empty()));
        }

        public synchronized CompletableFuture<TranslationBatch> translate(final TranslationBatch batch) {
            if (modelFuture == null) {
                LOGGER.error("ModelHolder has already been closed");
                return CompletableFuture.completedFuture(NO_RESULT);
            }
            if (batch == NO_RESULT) {
                return CompletableFuture.completedFuture(NO_RESULT);
            }
            final CompletableFuture<TranslationBatch> result = modelFuture.thenApplyAsync(model -> {
                try {
                    if (model.isPresent()) {
                        return model.get().translateBatch(batch);
                    }
                } catch (final TranslationException e) {
                    LOGGER.error("Failed to translate strings: {}", batch.asList(), e);
                }
                return NO_RESULT;
            }, executor);
            modelFuture = modelFuture.thenCombine(result, (model, ignored) -> model);
            return result;
        }

        @Override
        public synchronized void close() {
            if (modelFuture != null) {
                modelFuture.thenAccept(model -> model.ifPresent(TranslationModel::close));
                modelFuture = null;
            }
        }
    }
}
