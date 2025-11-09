package org.lovetropics.translatador_mc.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import org.lovetropics.translatador_mc.server.BuiltinServerTranslations;
import org.lovetropics.translatador_mc.translation.LanguageCode;

import java.util.Arrays;

import static net.minecraft.commands.Commands.argument;

public class LanguageCodeArgument {
    private static final DynamicCommandExceptionType NO_LANGUAGE = new DynamicCommandExceptionType(code -> Component.translatableEscape("command.translatador.no_language", code));

    public static RequiredArgumentBuilder<CommandSourceStack, String> languageCode(final String name) {
        return argument(name, StringArgumentType.word())
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                        Arrays.stream(LanguageCode.values()).map(LanguageCode::getSerializedName),
                        builder
                ));
    }

    public static LanguageCode getLanguageCode(final CommandContext<CommandSourceStack> context, final String name) throws CommandSyntaxException {
        final String string = StringArgumentType.getString(context, name);
        final LanguageCode code = LanguageCode.byId(string);
        if (code == null) {
            throw BuiltinServerTranslations.createLocalized(context.getSource(), NO_LANGUAGE, string);
        }
        return code;
    }
}
