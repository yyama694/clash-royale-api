package com.example.clashroyaleapi.store;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AtomicFilesTest {

    @TempDir
    Path dir;

    @Test
    void 書き終えた内容で元のファイルを置き換え一時ファイルは残さない() throws IOException {
        Path file = dir.resolve("ranking.tsv");
        Files.writeString(file, "old\n");

        AtomicFiles.write(file, writer -> writer.write("新しい\n"));

        assertEquals("新しい\n", Files.readString(file));
        assertFalse(Files.exists(AtomicFiles.tmpOf(file)));
    }

    @Test
    void 書いている途中で失敗したら元のファイルを残し一時ファイルを消す() throws IOException {
        Path file = dir.resolve("ranking.tsv");
        Files.writeString(file, "old\n");

        assertThrows(IOException.class, () -> AtomicFiles.write(file, writer -> {
            writer.write("half");
            throw new IOException("disk full");
        }));

        assertEquals("old\n", Files.readString(file));
        assertFalse(Files.exists(AtomicFiles.tmpOf(file)));
    }
}
