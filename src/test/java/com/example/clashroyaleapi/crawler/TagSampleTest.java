package com.example.clashroyaleapi.crawler;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TagSampleTest {

    @TempDir
    Path dir;

    @Test
    void 同じタグは何度出ても1つに数える() throws IOException {
        Path first = write("a", List.of("#AAA", "#BBB", "#AAA", ""));
        Path second = write("b", List.of("#BBB", "#CCC"));

        TagSample sample = TagSample.draw(List.of(first, second), 10, 1);

        assertEquals(new HashSet<>(List.of("#AAA", "#BBB", "#CCC")), new HashSet<>(sample.tags()));
        assertEquals(3, sample.tags().size());
        assertEquals(3, sample.distinct());
    }

    @Test
    void 種が同じなら同じで違えば別のタグを選ぶ() throws IOException {
        Path file = write("a", tags(1000));

        assertEquals(TagSample.draw(List.of(file), 50, 7), TagSample.draw(List.of(file), 50, 7));
        assertNotEquals(TagSample.draw(List.of(file), 50, 7).tags(), TagSample.draw(List.of(file), 50, 8).tags());
    }

    @Test
    void 何度も出るタグに偏らない() throws IOException {
        // 前半の1,000個だけ、10回ずつ書かれている。
        List<String> lines = new ArrayList<>(tags(2000));
        for (int i = 0; i < 9; i++) {
            lines.addAll(tags(1000));
        }
        HashSet<String> repeated = new HashSet<>(tags(1000));

        long fromRepeated = TagSample.draw(List.of(write("a", lines)), 400, 1).tags().stream()
                .filter(repeated::contains).count();

        assertTrue(fromRepeated > 160 && fromRepeated < 240, "400個のうち" + fromRepeated + "個");
    }

    @Test
    void 多いときは重複を除いた数を見積もる() throws IOException {
        List<String> lines = new ArrayList<>(tags(300_000));
        lines.addAll(tags(100_000));

        long distinct = TagSample.draw(List.of(write("a", lines)), 10, 1).distinct();

        assertEquals(300_000, distinct, 6_000);
    }

    private static List<String> tags(int count) {
        return IntStream.range(0, count).mapToObj(i -> "#" + Integer.toString(i + 100_000, 14).toUpperCase()).toList();
    }

    private Path write(String name, List<String> lines) throws IOException {
        return Files.write(dir.resolve(name), lines);
    }
}
