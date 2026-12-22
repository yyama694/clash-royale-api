package com.example.clashroyaleapi.store;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;
import java.util.Set;

/**
 * 通行証(HumanPass)の署名の鍵をファイルに残し、再起動の後も同じ鍵を使う。起動ごとに作っていた間は、
 * デプロイのたびに全員の通行証が無効になり、ボタンのページの「30日間この確認は出ません」と食い違っていた(2026-12-23)。
 * 中身はBase64の1行で、持ち主(アプリ)だけが読める権限で作る。無いか壊れていれば作り直す。
 * 消して再起動すると鍵が替わり、全員が1回だけ確かめ直しになる(漏れたと疑うときの替え方)。
 */
public final class HumanPassKeyFile {

    private static final Logger log = LoggerFactory.getLogger(HumanPassKeyFile.class);

    static final int KEY_BYTES = 32;
    private static final Set<PosixFilePermission> OWNER_ONLY_DIR = PosixFilePermissions.fromString("rwx------");
    private static final Set<PosixFilePermission> OWNER_ONLY_FILE = PosixFilePermissions.fromString("rw-------");

    private HumanPassKeyFile() {
    }

    /** 保存できなくても、その起動の間だけの鍵を返す(確かめのせいで画面を出せなくしないため)。 */
    public static byte[] loadOrCreate(Path file) {
        Optional<byte[]> stored = read(file);
        if (stored.isPresent()) {
            return stored.get();
        }
        byte[] key = new byte[KEY_BYTES];
        new SecureRandom().nextBytes(key);
        try {
            write(file, key);
            log.info("human pass: saved a new signing key to {}", file);
        } catch (IOException | RuntimeException e) {
            log.warn("human pass: could not save the signing key to {}, so passes will reset on the next restart: {}",
                    file, e.toString());
        }
        return key;
    }

    private static Optional<byte[]> read(Path file) {
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        try {
            byte[] key = Base64.getDecoder().decode(Files.readString(file).strip());
            if (key.length == KEY_BYTES) {
                return Optional.of(key);
            }
            log.warn("human pass: the signing key in {} has {} bytes, so a new one replaces it", file, key.length);
        } catch (IOException | IllegalArgumentException e) {
            log.warn("human pass: could not read the signing key in {}, so a new one replaces it: {}", file, e.toString());
        }
        return Optional.empty();
    }

    // AtomicFiles.write は一時ファイルを既定の権限(本番は644)で作り、差し替えた後もその権限が残るので、
    // 一時ファイルを先に持ち主だけの権限で作ってから書く。
    private static void write(Path file, byte[] key) throws IOException {
        boolean posix = file.getFileSystem().supportedFileAttributeViews().contains("posix");
        Path dir = file.toAbsolutePath().getParent();
        if (posix) {
            Files.createDirectories(dir, PosixFilePermissions.asFileAttribute(OWNER_ONLY_DIR));
        } else {
            Files.createDirectories(dir);
        }
        Path tmp = AtomicFiles.tmpOf(file);
        Files.deleteIfExists(tmp);
        if (posix) {
            Files.createFile(tmp, PosixFilePermissions.asFileAttribute(OWNER_ONLY_FILE));
        } else {
            Files.createFile(tmp);
        }
        try {
            Files.writeString(tmp, Base64.getEncoder().encodeToString(key) + "\n");
            AtomicFiles.replace(tmp, file);
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(tmp);
            throw e;
        }
    }
}
