package org.lovetropics.translatador_mc.mixin.chat;

import net.minecraft.network.chat.PlayerChatMessage;
import org.jetbrains.annotations.Nullable;
import org.lovetropics.translatador_mc.duck.MultiTranslationHolder;
import org.lovetropics.translatador_mc.server.chat.TranslationInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerChatMessage.class)
public class PlayerChatMessageMixin implements MultiTranslationHolder {
    @Unique
    @Nullable
    private TranslationInfo trl$translationInfo;

    @Override
    public void trl$setTranslations(final TranslationInfo translations) {
        trl$translationInfo = translations;
    }

    @Override
    @Nullable
    public TranslationInfo trl$getTranslations() {
        return trl$translationInfo;
    }

    @Inject(method = {
            "filter(Lnet/minecraft/network/chat/FilterMask;)Lnet/minecraft/network/chat/PlayerChatMessage;",
            "removeSignature",
            "removeUnsignedContent",
            "withUnsignedContent"
    }, at = @At("RETURN"))
    private void reattachTranslationsToCopy(final CallbackInfoReturnable<PlayerChatMessage> ci) {
        final PlayerChatMessage returnValue = ci.getReturnValue();
        if (returnValue != (Object) this && trl$translationInfo != null) {
            MultiTranslationHolder.setTranslations(returnValue, trl$translationInfo);
        }
    }
}
