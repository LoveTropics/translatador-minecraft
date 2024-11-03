package org.lovetropics.translatador_mc.mixin.chat;

import net.minecraft.server.network.FilteredText;
import org.jetbrains.annotations.Nullable;
import org.lovetropics.translatador_mc.duck.MultiTranslationHolder;
import org.lovetropics.translatador_mc.server.chat.TranslationInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(FilteredText.class)
public class FilteredTextMixin implements MultiTranslationHolder {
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
}
