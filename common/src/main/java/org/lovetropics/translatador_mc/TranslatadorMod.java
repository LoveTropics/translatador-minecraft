package org.lovetropics.translatador_mc;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import org.lovetropics.translatador_mc.command.TranslatadorCommand;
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
    public static LanguageCode debugAlwaysTranslateTo = null;
    public static boolean isDevelopment;

    @Nullable
    private static ModelRepository modelRepository;
    @Nullable
    private static TranslationService translationService;

    public static FontDescription location(final String path) {
        return new FontDescription.Resource(
                Identifier.fromNamespaceAndPath(ID, path)
        );
    }

    public static void initialize(final Path gameDirectory) {
        final Path modDirectory = gameDirectory.resolve("mods").resolve("translatador");
        modelRepository = new ModelRepository(modDirectory.resolve("models"));
        translationService = new TranslationService(LanguageCode.UNIVERSAL_PIVOT, modelRepository);
    }

    public static void registerCommands(final CommandDispatcher<CommandSourceStack> dispatcher, final CommandBuildContext buildContext, final Commands.CommandSelection selection) {
        TranslatadorCommand.register(dispatcher);
    }

    public static ModelRepository modelRepository() {
        return Objects.requireNonNull(modelRepository, "Model repository has not been initialized");
    }

    public static TranslationService translationService() {
        return Objects.requireNonNull(translationService, "Translation service has not been initialized");
    }
}
