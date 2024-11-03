package org.lovetropics.translatador_mc.server.chat;

import org.lovetropics.translatador_mc.translation.LanguageCode;

import java.util.Map;

public record TranslationInfo(
        LanguageCode originalLanguage,
        Map<LanguageCode, String> translations
) {
}
