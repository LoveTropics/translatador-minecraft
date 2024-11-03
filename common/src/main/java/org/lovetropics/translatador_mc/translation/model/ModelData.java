package org.lovetropics.translatador_mc.translation.model;

import org.lovetropics.translatador.ModelException;
import org.lovetropics.translatador.Translatador;
import org.lovetropics.translatador.TranslationModel;

import javax.annotation.Nullable;

public record ModelData(@Nullable String yamlConfig, byte[] model, byte[] sourceVocab, @Nullable byte[] targetVocab, @Nullable byte[] shortList) {
    public TranslationModel create() throws ModelException {
        final Translatador.Builder builder = Translatador.builder().model(model);
        if (yamlConfig != null) {
            builder.yamlConfig(yamlConfig);
        }
        if (targetVocab != null) {
            builder.vocab(sourceVocab, targetVocab);
        } else {
            builder.vocab(sourceVocab);
        }
        if (shortList != null) {
            builder.shortList(shortList);
        }
        return builder.load();
    }
}
