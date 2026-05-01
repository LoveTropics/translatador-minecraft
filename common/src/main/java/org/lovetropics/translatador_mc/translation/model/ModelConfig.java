package org.lovetropics.translatador_mc.translation.model;

import com.google.common.hash.HashCode;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.StringRepresentable;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Optional;

public record ModelConfig(String yamlConfig, File model, File sourceVocab, Optional<File> targetVocab, Optional<File> shortList, Status status) {
    public static final Codec<ModelConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.optionalFieldOf("yaml_config", "").forGetter(ModelConfig::yamlConfig),
            File.CODEC.fieldOf("model").forGetter(ModelConfig::model),
            File.CODEC.fieldOf("source_vocab").forGetter(ModelConfig::sourceVocab),
            File.CODEC.optionalFieldOf("target_vocab").forGetter(ModelConfig::targetVocab),
            File.CODEC.optionalFieldOf("short_list").forGetter(ModelConfig::shortList),
            Status.CODEC.optionalFieldOf("status", Status.PRODUCTION).forGetter(ModelConfig::status)
    ).apply(i, ModelConfig::new));

    public record File(URI url, HashCode sha256, long size) {
        private static final Codec<URI> URI_CODEC = Codec.STRING.comapFlatMap(string -> {
            try {
                return DataResult.success(new URI(string));
            } catch (final URISyntaxException e) {
                return DataResult.error(() -> "Malformed URI: " + e.getMessage());
            }
        }, URI::toString);
        private static final Codec<HashCode> HASH_CODE_CODEC = Codec.STRING.xmap(HashCode::fromString, HashCode::toString);

        public static final Codec<File> CODEC = RecordCodecBuilder.create(i -> i.group(
                URI_CODEC.fieldOf("url").forGetter(File::url),
                HASH_CODE_CODEC.fieldOf("sha256").forGetter(File::sha256),
                Codec.LONG.fieldOf("size").forGetter(File::size)
        ).apply(i, File::new));
    }

    public enum Status implements StringRepresentable {
        PRODUCTION("production"),
        DEVELOPMENT("development"),
        ;

        public static final Codec<Status> CODEC = StringRepresentable.fromEnum(Status::values);

        private final String id;

        Status(final String id) {
            this.id = id;
        }

        @Override
        public String getSerializedName() {
            return id;
        }
    }
}
