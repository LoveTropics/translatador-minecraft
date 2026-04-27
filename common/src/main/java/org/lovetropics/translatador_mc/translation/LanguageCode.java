package org.lovetropics.translatador_mc.translation;

import com.google.common.collect.ImmutableMap;
import net.minecraft.util.Util;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import org.lovetropics.translatador_mc.mixin.chat.ServerPlayerAccessor;

import javax.annotation.Nullable;
import java.util.Map;

public enum LanguageCode implements StringRepresentable {
    ALBANIAN("sq"),
    ARABIC("ar"),
    AZERBAIJANI("az"),
    BELARUSIAN("be"),
    BENGALI("bn"),
    BOSNIAN("bs"),
    BULGARIAN("bg"),
    CATALAN("ca"),
    CHINESE_SIMPLIFIED("zh"),
    CROATIAN("hr"),
    CZECH("cs"),
    DANISH("da"),
    DUTCH("nl"),
    ENGLISH("en"),
    ESTONIAN("et"),
    FINNISH("fi"),
    FRENCH("fr"),
    GERMAN("de"),
    GREEK("el"),
    GUJARATI("gu"),
    HEBREW("he"),
    HINDI("hi"),
    HUNGARIAN("hu"),
    INDONESIAN("id"),
    ICELANDIC("is"),
    ITALIAN("it"),
    JAPANESE("ja"),
    KANNADA("kn"),
    KOREAN("ko"),
    LATVIAN("lv"),
    LITHUANIAN("lt"),
    MALAY("ms"),
    MALAYALAM("ml"),
    MALTESE("mt"),
    NORWEGIAN("no"),
    NORWEGIAN_BOKMAL("nb"),
    NORWEGIAN_NYNORSK("nn"),
    PERSIAN_FARSI("fa"),
    POLISH("pl"),
    PORTUGUESE("pt"),
    ROMANIAN("ro"),
    RUSSIAN("ru"),
    SERBIAN("sr"),
    SLOVAK("sk"),
    SLOVENIAN("sl"),
    SPANISH("es"),
    SWEDISH("sv"),
    TAMIL("ta"),
    TELUGU("te"),
    THAI("th"),
    TURKISH("tr"),
    UKRAINIAN("uk"),
    VIETNAMESE("vi"),
    ;

    // All of our models translate to/from English - so translating between any other two languages must make use of two models
    public static final LanguageCode UNIVERSAL_PIVOT = LanguageCode.ENGLISH;

    public static final EnumCodec<LanguageCode> CODEC = StringRepresentable.fromEnum(LanguageCode::values);

    private static final Map<String, LanguageCode> BY_MINECRAFT_PREFIX = Util.make(() -> {
        final ImmutableMap.Builder<String, LanguageCode> builder = ImmutableMap.builderWithExpectedSize(values().length);
        for (final LanguageCode code : values()) {
            builder.put(code.minecraftPrefix, code);
        }
        return builder.buildOrThrow();
    });

    private final String id;
    private final String minecraftPrefix;

    LanguageCode(final String id) {
        this(id, id);
    }

    LanguageCode(final String id, final String minecraftPrefix) {
        this.id = id;
        this.minecraftPrefix = minecraftPrefix;
        if (id.length() != 2 || minecraftPrefix.length() != 2) {
            throw new IllegalArgumentException("Language id must be 2 characters");
        }
    }

    @Nullable
    public static LanguageCode byId(final String id) {
        return CODEC.byName(id);
    }

    @Nullable
    public static LanguageCode byMinecraft(final String minecraftCode) {
        if (minecraftCode.length() < 2) {
            return null;
        }
        return BY_MINECRAFT_PREFIX.get(minecraftCode.substring(0, 2));
    }

    @Nullable
    public static LanguageCode byPlayer(final ServerPlayer player) {
        final String language = ((ServerPlayerAccessor) player).getLanguage();
        return byMinecraft(language);
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}
