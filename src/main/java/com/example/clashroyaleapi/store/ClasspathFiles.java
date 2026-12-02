package com.example.clashroyaleapi.store;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** jarに入れたテキストファイル(UTF-8)を読む。無ければ例外にして起動を止める(入れ忘れに気付けるように)。 */
public final class ClasspathFiles {

    private ClasspathFiles() {
    }

    public static String read(String path) {
        try (InputStream in = ClasspathFiles.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("missing resource: " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static List<String> lines(String path) {
        return read(path).lines().toList();
    }
}
