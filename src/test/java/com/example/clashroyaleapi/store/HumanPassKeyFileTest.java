package com.example.clashroyaleapi.store;

import com.example.clashroyaleapi.domain.HumanPass;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class HumanPassKeyFileTest {

    @TempDir
    Path dir;

    @Test
    void 無ければ作って保存し_次からは同じ鍵を返す() {
        Path file = dir.resolve("human-check").resolve("signing.key");

        byte[] first = HumanPassKeyFile.loadOrCreate(file);
        byte[] second = HumanPassKeyFile.loadOrCreate(file);

        assertEquals(HumanPassKeyFile.KEY_BYTES, first.length);
        assertArrayEquals(first, second);
        assertTrue(Files.exists(file));
        assertFalse(Files.exists(AtomicFiles.tmpOf(file)));
    }

    @Test
    void 再起動しても前の起動で出した通行証が通る() {
        Path file = dir.resolve("human-check").resolve("signing.key");
        Clock clock = Clock.fixed(Instant.parse("2026-12-23T00:00:00Z"), ZoneOffset.UTC);
        HumanPass before = new HumanPass(HumanPassKeyFile.loadOrCreate(file), 0, clock);
        String challenge = before.challenge("203.0.113.10").orElseThrow();
        String pass = before.solve("203.0.113.10", challenge, "1").orElseThrow();

        HumanPass after = new HumanPass(HumanPassKeyFile.loadOrCreate(file), 0, clock);

        assertTrue(after.isValidPass("203.0.113.10", pass));
    }

    @Test
    void Base64でない中身は新しい鍵で置き換える() throws IOException {
        Path file = dir.resolve("signing.key");
        Files.writeString(file, "not a key!\n");

        byte[] key = HumanPassKeyFile.loadOrCreate(file);

        assertEquals(HumanPassKeyFile.KEY_BYTES, key.length);
        assertArrayEquals(key, HumanPassKeyFile.loadOrCreate(file));
    }

    @Test
    void 長さの違う鍵は新しい鍵で置き換える() throws IOException {
        Path file = dir.resolve("signing.key");
        Files.writeString(file, Base64.getEncoder().encodeToString(new byte[16]) + "\n");

        byte[] key = HumanPassKeyFile.loadOrCreate(file);

        assertEquals(HumanPassKeyFile.KEY_BYTES, key.length);
        assertArrayEquals(key, HumanPassKeyFile.loadOrCreate(file));
    }

    @Test
    void 保存できなくてもその起動の間の鍵を返す() throws IOException {
        Path notADirectory = dir.resolve("not-a-directory");
        Files.writeString(notADirectory, "");

        byte[] key = HumanPassKeyFile.loadOrCreate(notADirectory.resolve("human-check").resolve("signing.key"));

        assertEquals(HumanPassKeyFile.KEY_BYTES, key.length);
    }

    @Test
    void 持ち主だけが読める権限で作る() throws IOException {
        assumeTrue(dir.getFileSystem().supportedFileAttributeViews().contains("posix"));
        Path file = dir.resolve("human-check").resolve("signing.key");

        HumanPassKeyFile.loadOrCreate(file);

        assertEquals(PosixFilePermissions.fromString("rw-------"), Files.getPosixFilePermissions(file));
        assertEquals(PosixFilePermissions.fromString("rwx------"), Files.getPosixFilePermissions(file.getParent()));
    }
}
