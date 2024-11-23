package org.lovetropics.translatador_mc.neo;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLLoader;
import org.lovetropics.translatador_mc.TranslatadorMod;
import org.lovetropics.translatador_mc.translation.TranslationService;

import static net.minecraft.commands.Commands.literal;

public class TranslatadorCommands {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                literal("translatador").then(literal("reload")
                        .requires(s -> s.hasPermission(2))
                        .executes(c -> resetTranslationService(c.getSource())))
        );
    }

    private static int resetTranslationService(CommandSourceStack source) {
        TranslatadorMod.translationService().close();

        TranslatadorMod.initialize(FMLLoader.getGamePath());

        source.sendSuccess(() -> Component.literal("Reloaded"), false);
        return Command.SINGLE_SUCCESS;
    }
}
