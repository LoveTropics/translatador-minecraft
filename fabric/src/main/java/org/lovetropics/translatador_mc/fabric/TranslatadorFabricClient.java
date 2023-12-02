package org.lovetropics.translatador_mc.fabric;

import net.fabricmc.api.ClientModInitializer;
import org.lovetropics.translatador_mc.client.TranslatadorClientMod;

public class TranslatadorFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TranslatadorClientMod.initialize();
    }
}
