package org.lovetropics.translatador_mc.translation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

public record LanguagePair(LanguageCode source, LanguageCode target) {
    public static final Codec<LanguagePair> CODEC = Codec.STRING.comapFlatMap(
            LanguagePair::parse,
            LanguagePair::toString
    );

    public static DataResult<LanguagePair> parse(final String string) {
        if (string.length() != 5) {
            return DataResult.error(() -> "Expected language pair to be 5 characters: " + string);
        }
        final String sourceId = string.substring(0, 2);
        final LanguageCode source = LanguageCode.CODEC.byName(sourceId);
        if (source == null) {
            return DataResult.error(() -> "Unrecognized source language: " + sourceId);
        }
        final String targetId = string.substring(3);
        final LanguageCode target = LanguageCode.CODEC.byName(targetId);
        if (target == null) {
            return DataResult.error(() -> "Unrecognized target language: " + targetId);
        }
        return DataResult.success(new LanguagePair(source, target));
    }

    @Override
    public String toString() {
        return source.getSerializedName() + "-" + target.getSerializedName();
    }
}
