package com.example.clashroyaleapi.crawler;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.TreeMap;

/**
 * 巡回で見つけたタグの一覧から、無作為に選んだもの。
 * 一覧には同じタグが見つけるたびに書き足されるので、行を無作為に選ぶと、よく見かけるクランに偏る。
 * タグをハッシュ値に変えて小さい順に取ると、同じタグは何度出ても1つに数えられ、数百万件をメモリに載せずに1回読むだけで済む。
 *
 * @param tags     選んだタグ。一覧に足りなければその分少ない
 * @param distinct 一覧にあるタグの数(重複を除いた推計)
 */
record TagSample(List<String> tags, long distinct) {

    // 値の小さい方からこの数だけ残し、その範囲の狭さから全体の数を見積もる。誤差は約0.4%。
    private static final int KEPT = 1 << 16;

    /** @param seed 選び方の種。同じなら、同じ一覧からは同じ結果になる */
    static TagSample draw(Collection<Path> files, int size, long seed) throws IOException {
        TreeMap<Long, String> smallest = new TreeMap<>();
        for (Path file : files) {
            try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.US_ASCII)) {
                String tag;
                while ((tag = reader.readLine()) != null) {
                    long hash = hash(tag, seed);
                    if (tag.isBlank() || (smallest.size() == KEPT && hash >= smallest.lastKey())) {
                        continue;
                    }
                    smallest.put(hash, tag);
                    if (smallest.size() > KEPT) {
                        smallest.pollLastEntry();
                    }
                }
            }
        }
        return new TagSample(smallest.values().stream().limit(size).toList(),
                smallest.size() < KEPT ? smallest.size()
                        : Math.round((KEPT - 1) / (smallest.lastKey() / (double) Long.MAX_VALUE)));
    }

    // 似たタグや続いた日付からも、ばらばらの値になるように混ぜる(SplitMix64の仕上げの計算)。0以上にそろえる。
    private static long hash(String tag, long seed) {
        long hash = mix(seed);
        for (int i = 0; i < tag.length(); i++) {
            hash = mix(hash ^ tag.charAt(i));
        }
        return hash >>> 1;
    }

    private static long mix(long value) {
        long mixed = value + 0x9E3779B97F4A7C15L;
        mixed = (mixed ^ (mixed >>> 30)) * 0xBF58476D1CE4E5B9L;
        mixed = (mixed ^ (mixed >>> 27)) * 0x94D049BB133111EBL;
        return mixed ^ (mixed >>> 31);
    }
}
