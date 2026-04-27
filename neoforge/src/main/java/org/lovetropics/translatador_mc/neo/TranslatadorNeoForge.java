package org.lovetropics.translatador_mc.neo;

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
        TranslatadorMod.isDevelopment = !FMLEnvironment.isProduction();
        TranslatadorMod.initialize(FMLLoader.getCurrent().getGameDir());
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            Client.initialize();
        }
        NeoForge.EVENT_BUS.addListener(this::registerCommands);
    }

    private void registerCommands(final RegisterCommandsEvent event) {
        TranslatadorMod.registerCommands(event.getDispatcher(), event.getBuildContext(), event.getCommandSelection());
    }

    public static class Client {
        public static void initialize() {
            TranslatadorClientMod.initialize();
        }
    }
}
