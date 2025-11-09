package org.lovetropics.translatador_mc.server;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

// Not all clients will have the mod installed locally - but we still want to localise messages
public class BuiltinServerTranslations {
    public static Component localize(final ServerPlayer player, final Component text) {
        // TODO: Implement
        return text;
    }

    public static Component localize(final CommandSourceStack source, final Component text) {
        final ServerPlayer player = source.getPlayer();
        if (player != null) {
            return localize(player, text);
        }
        return text;
    }

    public static CommandSyntaxException localize(final CommandSourceStack source, final CommandSyntaxException exception) {
        if (exception.getRawMessage() instanceof final Component text) {
            return new CommandSyntaxException(exception.getType(), localize(source, text));
        }
        return exception;
    }

    public static CommandSyntaxException createLocalized(final CommandSourceStack source, final SimpleCommandExceptionType type) {
        return localize(source, type.create());
    }

    public static CommandSyntaxException createLocalized(final CommandSourceStack source, final DynamicCommandExceptionType type, final Object argument) {
        return localize(source, type.create(argument));
    }
}
