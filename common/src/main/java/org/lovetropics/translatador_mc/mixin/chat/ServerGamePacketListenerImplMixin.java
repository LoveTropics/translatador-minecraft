package org.lovetropics.translatador_mc.mixin.chat;

import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.FilteredText;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.lovetropics.translatador_mc.duck.MultiTranslationHolder;
import org.lovetropics.translatador_mc.server.chat.ServerChatTranslation;
import org.lovetropics.translatador_mc.server.chat.TranslationInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@Mixin(ServerGamePacketListenerImpl.class)
public class ServerGamePacketListenerImplMixin {
    @Shadow
    public ServerPlayer player;

    @Inject(method = "filterTextPacket(Ljava/lang/String;)Ljava/util/concurrent/CompletableFuture;", at = @At("RETURN"), cancellable = true)
    private void attachTranslationsToChatFuture(final String message, final CallbackInfoReturnable<CompletableFuture<FilteredText>> ci) {
        final CompletableFuture<Optional<TranslationInfo>> translationFutures = ServerChatTranslation.generateTranslations(player, message);
        ci.setReturnValue(ci.getReturnValue().thenCombine(translationFutures, (filteredText, translations) -> {
            translations.ifPresent(info -> MultiTranslationHolder.setTranslations(filteredText, info));
            return filteredText;
        }));
    }

    @ModifyVariable(method = "sendPlayerChatMessage", at = @At("HEAD"), argsOnly = true)
    private PlayerChatMessage replaceIncomingChatWithTranslation(final PlayerChatMessage message) {
        return ServerChatTranslation.translateForPlayer(player, message);
    }

    @ModifyVariable(method = "sendPlayerChatMessage", at = @At("HEAD"), argsOnly = true)
    private ChatType.Bound addTranslationMarker(final ChatType.Bound chatType, final PlayerChatMessage message) {
        return ServerChatTranslation.decorateChatType(player, chatType, message);
    }
}
