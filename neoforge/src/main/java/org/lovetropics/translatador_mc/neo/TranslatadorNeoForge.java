package org.lovetropics.translatador_mc.neo;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import org.lovetropics.translatador_mc.TranslatadorMod;
import org.lovetropics.translatador_mc.client.TranslatadorClientMod;

@Mod(TranslatadorMod.ID)
public class TranslatadorNeoForge {
    public TranslatadorNeoForge() {
        TranslatadorMod.initialize();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            Client.initialize();
        }
    }

    public static class Client {
        public static void initialize() {
            TranslatadorClientMod.initialize();
        }
    }
}
