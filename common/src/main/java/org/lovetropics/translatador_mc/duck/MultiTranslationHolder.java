package org.lovetropics.translatador_mc.duck;

import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.network.FilteredText;
import org.jspecify.annotations.Nullable;
import org.lovetropics.translatador_mc.server.chat.TranslationInfo;

public interface MultiTranslationHolder {
    static void setTranslations(final PlayerChatMessage message, final TranslationInfo translations) {
        ((MultiTranslationHolder) (Object) message).trl$setTranslations(translations);
    }

    static void setTranslations(final FilteredText filteredText, final TranslationInfo translations) {
        ((MultiTranslationHolder) (Object) filteredText).trl$setTranslations(translations);
    }

    static @Nullable TranslationInfo getTranslations(final PlayerChatMessage message) {
        return ((MultiTranslationHolder) (Object) message).trl$getTranslations();
    }

    static @Nullable TranslationInfo getTranslations(final FilteredText filteredText) {
        return ((MultiTranslationHolder) (Object) filteredText).trl$getTranslations();
    }

    void trl$setTranslations(TranslationInfo translations);

    @Nullable TranslationInfo trl$getTranslations();
}
