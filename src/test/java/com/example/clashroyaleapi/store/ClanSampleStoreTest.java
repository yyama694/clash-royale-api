package com.example.clashroyaleapi.store;

import com.example.clashroyaleapi.domain.ClanSample;
import com.example.clashroyaleapi.domain.TrophyHistogram;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClanSampleStoreTest {

    private static final ClanSample SAMPLE = new ClanSample(LocalDate.of(2027, 1, 1), 3_450_000, 1000, 2100, 9000,
            71_234, TrophyHistogram.EMPTY.plus(0).plus(5_000).plus(14_000), TrophyHistogram.EMPTY.plus(14_000));

    @TempDir
    Path dir;

    @Test
    void 書いたものをそのまま読める() throws IOException {
        ClanSampleStore store = new ClanSampleStore(dir.resolve("clan-samples"));
        assertEquals(List.of(), store.readAll());

        store.write(SAMPLE);

        assertEquals(List.of(SAMPLE), store.readAll());
    }

    @Test
    void 壊れたファイルは飛ばす() throws IOException {
        ClanSampleStore store = new ClanSampleStore(dir);
        store.write(SAMPLE);
        Files.writeString(dir.resolve("2027-01-02.tsv"), "3450000\t1000\n");
        Files.writeString(dir.resolve("memo.tsv"), "");

        assertEquals(List.of(SAMPLE), store.readAll());
    }
}
