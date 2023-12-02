package org.lovetropics.translatador_mc.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.lovetropics.translatador_mc.TranslatadorMod;

public class TranslatadorFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        TranslatadorMod.initialize();
    }
}
