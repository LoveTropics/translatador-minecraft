package org.lovetropics.translatador_mc.neo;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.lovetropics.translatador_mc.TranslatadorMod;
import org.lovetropics.translatador_mc.client.TranslatadorClientMod;

@Mod(TranslatadorMod.ID)
public class TranslatadorNeoForge {
    public TranslatadorNeoForge() {
        TranslatadorMod.initialize(FMLLoader.getGamePath());
        if (FMLEnvironment.dist == Dist.CLIENT) {
            Client.initialize();
        }
        NeoForge.EVENT_BUS.addListener(this::registerCommands);
    }

    public static class Client {
        public static void initialize() {
            TranslatadorClientMod.initialize();
        }
    }

    private void registerCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        TranslatadorCommands.register(dispatcher);
    }
}
