package com.example.clashroyaleapi.store;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * 書きかけのファイルを画面や集計が読まないよう、同じフォルダの一時ファイル(名前.tmp)に書き終えてから差し替える。
 * 書いている途中で失敗したら一時ファイルは消し、元のファイルはそのまま残す。
 * ディスクへの書き出しを待つ処理(fsync)はしていない。OSごと落ちると、直前の差し替えが消えることがある。
 */
public final class AtomicFiles {

    @FunctionalInterface
    public interface Content {
        void writeTo(Writer writer) throws IOException;
    }

    private AtomicFiles() {
    }

    public static void write(Path target, Content content) throws IOException {
        write(target, StandardCharsets.UTF_8, content);
    }

    public static void write(Path target, Charset charset, Content content) throws IOException {
        Path tmp = tmpOf(target);
        try (Writer writer = Files.newBufferedWriter(tmp, charset)) {
            content.writeTo(writer);
        } catch (IOException | RuntimeException e) {
            deleteQuietly(tmp, e);
            throw e;
        }
        replace(tmp, target);
    }

    /** 書いた後で差し替えるかを決めるときなど、一時ファイルに自分で書く場合の名前。 */
    public static Path tmpOf(Path target) {
        return target.resolveSibling(target.getFileName() + ".tmp");
    }

    public static void replace(Path written, Path target) throws IOException {
        Files.move(written, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private static void deleteQuietly(Path tmp, Exception cause) {
        try {
            Files.deleteIfExists(tmp);
        } catch (IOException e) {
            cause.addSuppressed(e);
        }
    }
}
