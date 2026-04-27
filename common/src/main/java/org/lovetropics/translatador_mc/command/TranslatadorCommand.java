package org.lovetropics.translatador_mc.command;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.Permissions;
import org.apache.commons.compress.archivers.dump.DumpArchiveEntry;
import org.lovetropics.translatador_mc.TranslatadorMod;

import static net.minecraft.commands.Commands.literal;
import static org.lovetropics.translatador_mc.command.LanguageCodeArgument.getLanguageCode;
import static org.lovetropics.translatador_mc.command.LanguageCodeArgument.languageCode;

public class TranslatadorCommand {
    public static void register(final CommandDispatcher<CommandSourceStack> dispatcher) {
        if (TranslatadorMod.isDevelopment) {
            registerDebug(dispatcher);
        }
    }

    private static void registerDebug(final CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(literal("translatador").then(literal("debug")
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .then(literal("force")
                        .then(languageCode("language")
                                .executes(context -> {
                                    TranslatadorMod.debugAlwaysTranslateTo = getLanguageCode(context, "language");
                                    return 1;
                                })
                        )
                )
                .then(literal("unforce")
                        .executes(context -> {
                            TranslatadorMod.debugAlwaysTranslateTo = null;
                            return 1;
                        })
                )
        ));
    }
}
