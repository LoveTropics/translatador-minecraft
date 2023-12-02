package org.lovetropics.translatador_mc;

import net.minecraft.resources.ResourceLocation;

public class TranslatadorMod {
    public static final String ID = "translatador_mc";
    public static final String NETWORK_VERSION = "1";

    public static ResourceLocation location(final String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    public static void initialize() {
    }
}
