package org.lovetropics.translatador_mc.neo.mixin.chat;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.network.FilteredText;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.lovetropics.translatador_mc.duck.MultiTranslationHolder;
import org.lovetropics.translatador_mc.server.chat.TranslationInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public class ServerGamePacketListenerImplMixin {
    @Inject(method = "lambda$handleChat$1", at = @At(value = "HEAD"))
    private void attachTranslationsToChatMessage(final Component decorated, final PlayerChatMessage message, final FilteredText filteredText, final CallbackInfo ci) {
        final TranslationInfo translations = MultiTranslationHolder.getTranslations(filteredText);
        if (translations != null) {
            MultiTranslationHolder.setTranslations(message, translations);
        }
    }
}
