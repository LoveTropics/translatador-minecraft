package org.lovetropics.translatador_mc.translation.model;

import com.google.common.hash.HashCode;
import com.google.common.hash.HashFunction;
import com.google.common.hash.HashingInputStream;
import com.google.common.hash.HashingOutputStream;
import net.minecraft.util.FileUtil;
import org.apache.commons.io.function.IOFunction;
import org.apache.commons.io.input.TeeInputStream;

import org.jspecify.annotations.Nullable;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class ModelCache {
    private final Path root;
    private final HashFunction hashFunction;
    private final IOFunction<InputStream, InputStream> decorator;

    public ModelCache(final Path root, final HashFunction hashFunction, final IOFunction<InputStream, InputStream> decorator) {
        this.root = root;
        this.hashFunction = hashFunction;
        this.decorator = decorator;
    }

    private Path getPath(final HashCode hashCode) {
        return root.resolve(hashCode.toString());
    }

    public byte @Nullable[] load(final HashCode hashCode) throws IOException {
        final Path path = getPath(hashCode);
        if (!Files.exists(path)) {
            return null;
        }
        try (
                final HashingInputStream hasher = new HashingInputStream(hashFunction, Files.newInputStream(path));
                final InputStream decoratedInput = decorator.apply(hasher)
        ) {
            final byte[] bytes = decoratedInput.readAllBytes();
            checkHash(hashCode, hasher.hash());
            return bytes;
        } catch (final IOException e) {
            try {
                Files.deleteIfExists(path);
            } catch (final IOException ignored) {
            }
            throw e;
        }
    }

    public byte[] store(final HashCode hashCode, final InputStream input) throws IOException {
        FileUtil.createDirectoriesSafe(root);
        final Path path = getPath(hashCode);
        try (
                final OutputStream fileOutput = Files.newOutputStream(path);
                final HashingOutputStream hasher = new HashingOutputStream(hashFunction, fileOutput);
                final InputStream decoratedInput = decorator.apply(new TeeInputStream(input, hasher))
        ) {
            final byte[] bytes = decoratedInput.readAllBytes();
            checkHash(hashCode, hasher.hash());
            return bytes;
        } catch (final IOException e) {
            // Clear any partially written state that might be left over
            try {
                Files.deleteIfExists(path);
            } catch (final IOException ignored) {
            }
            throw e;
        }
    }

    private static void checkHash(final HashCode expected, final HashCode actual) throws IOException {
        if (!actual.equals(expected)) {
            throw new IOException("Hash mismatch for model file: expected '" + expected + "', got '" + actual + "'");
        }
    }
}
