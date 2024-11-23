package org.lovetropics.translatador_mc;

import net.minecraft.resources.ResourceLocation;
import org.lovetropics.translatador_mc.translation.LanguageCode;
import org.lovetropics.translatador_mc.translation.TranslationService;
import org.lovetropics.translatador_mc.translation.model.ModelRepository;

import javax.annotation.Nullable;
import java.nio.file.Path;
import java.util.Objects;

public class TranslatadorMod {
    public static final String ID = "translatador_mc";

    // Debug constants
    @Nullable
    public static final LanguageCode DEBUG_ALWAYS_TRANSLATE_TO = null;

    @Nullable
    private static TranslationService translationService;

    public static ResourceLocation location(final String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    public static void initialize(final Path gameDirectory) {
        final Path modDirectory = gameDirectory.resolve("mods").resolve("translatador");
        final ModelRepository modelRepository = new ModelRepository(modDirectory.resolve("models"));
        translationService = new TranslationService(LanguageCode.UNIVERSAL_PIVOT, modelRepository);
        System.out.println("TranslationService initialized");
    }

    public static TranslationService translationService() {
        return Objects.requireNonNull(translationService, "Translation service has not been initialized");
    }
}
