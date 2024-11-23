package org.lovetropics.translatador_mc.server.chat;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.lovetropics.translatador_mc.TranslatadorMod;
import org.lovetropics.translatador_mc.duck.MultiTranslationHolder;
import org.lovetropics.translatador_mc.translation.LanguageCode;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class ServerChatTranslation {
    private static final char TRANSLATION_MARKER_SYMBOL = '\uE000';
    private static final Map<LanguageCode, Character> LANGUAGE_SYMBOLS = Map.of(
            LanguageCode.ENGLISH, '\uE001',
            LanguageCode.SPANISH, '\uE002',
            LanguageCode.FRENCH, '\uE003',
            LanguageCode.SWEDISH, '\uE004'
    );

    public static CompletableFuture<Optional<TranslationInfo>> generateTranslations(final ServerPlayer sourcePlayer, final String message) {
        // TODO: Perform identification on language text
        final LanguageCode sourceLanguage = LanguageCode.byPlayer(sourcePlayer);
        if (sourceLanguage == null) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        // TODO: FIXME TRY/CATCH IS A HACKFIX TO MAKE LT WORK
        try {
            final List<LanguageCode> targetLanguages = collectTargetLanguages(sourcePlayer.getServer(), sourceLanguage);
            return TranslatadorMod.translationService().translateMulti(message, sourceLanguage, targetLanguages)
                    .thenApply(translations -> Optional.of(new TranslationInfo(sourceLanguage, translations)));
        } catch (Exception e) {
            System.err.println("Caught an exception while translating. Message: " + message + " Exception: " + e.getMessage());
            return CompletableFuture.completedFuture(Optional.empty());
        }
    }

    @Nullable
    private static String getTranslationFor(final ServerPlayer targetPlayer, final PlayerChatMessage message) {
        final LanguageCode targetLanguage = getTargetLanguage(targetPlayer);
        if (targetLanguage != null) {
            final TranslationInfo info = MultiTranslationHolder.getTranslations(message);
            return info != null ? info.translations().get(targetLanguage) : null;
        }
        return null;
    }

    // TODO: We should have a separate preference for players to pick what language they want to see - and allow configuring with commands if not installed locally
    @Nullable
    private static LanguageCode getTargetLanguage(final ServerPlayer targetPlayer) {
        if (TranslatadorMod.DEBUG_ALWAYS_TRANSLATE_TO != null) {
            return TranslatadorMod.DEBUG_ALWAYS_TRANSLATE_TO;
        }
        return LanguageCode.byPlayer(targetPlayer);
    }

    private static List<LanguageCode> collectTargetLanguages(final MinecraftServer server, @Nullable final LanguageCode sourceLanguage) {
        if (TranslatadorMod.DEBUG_ALWAYS_TRANSLATE_TO != null) {
            return List.of(TranslatadorMod.DEBUG_ALWAYS_TRANSLATE_TO);
        }
        final List<ServerPlayer> players = server.getPlayerList().getPlayers();
        if (players.size() <= 1) {
            return List.of();
        }
        final List<LanguageCode> targetLanguages = new ArrayList<>(4);
        for (final ServerPlayer player : players) {
            final LanguageCode targetLanguage = LanguageCode.byPlayer(player);
            if (targetLanguage != null && targetLanguage != sourceLanguage) {
                targetLanguages.add(targetLanguage);
            }
        }
        return targetLanguages;
    }

    public static PlayerChatMessage translateForPlayer(final ServerPlayer targetPlayer, final PlayerChatMessage message) {
        final String translatedMessage = getTranslationFor(targetPlayer, message);
        if (translatedMessage == null) {
            // No translation for this language - already in correct language, or we don't know how to translate it
            return message;
        }
        return message.withUnsignedContent(Component.literal(translatedMessage));
    }

    public static ChatType.Bound decorateChatType(final ServerPlayer targetPlayer, final ChatType.Bound chatType, final PlayerChatMessage message) {
        final String translatedMessage = getTranslationFor(targetPlayer, message);
        if (translatedMessage == null) {
            return chatType;
        }
        final TranslationInfo info = MultiTranslationHolder.getTranslations(message);
        final LanguageCode originalLanguage = info != null ? info.originalLanguage() : null;
        final Component decoratedName = Component.empty().append(createTranslationMarker(message.signedContent(), originalLanguage)).append(" ").append(chatType.name());
        return new ChatType.Bound(chatType.chatType(), decoratedName, chatType.targetName());
    }

    private static Component createTranslationMarker(final String originalMessage, @Nullable final LanguageCode originalLanguage) {
        // TODO: Don't use this string for unmodded clients - do server translation?
        final Component info = Component.translatable("chat.translatador.translation_info", Component.literal(originalMessage).withStyle(ChatFormatting.WHITE))
                .withStyle(ChatFormatting.GRAY);

        final Character symbol = LANGUAGE_SYMBOLS.getOrDefault(originalLanguage, TRANSLATION_MARKER_SYMBOL);

        final Style style = Style.EMPTY
                .withFont(TranslatadorMod.location("language"))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, info));
        return Component.literal(String.valueOf(symbol)).withStyle(style);
    }
}
