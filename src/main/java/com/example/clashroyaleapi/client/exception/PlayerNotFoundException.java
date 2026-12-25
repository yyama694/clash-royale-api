package com.example.clashroyaleapi.client.exception;

/**
 * 指定したタグのプレイヤーが公式APIにいない。エラー画面で、そのタグについて分かっていること(世界ランキングの順位)を
 * 添えるためにタグを持つ。
 */
public final class PlayerNotFoundException extends ResourceNotFoundException {

    private final String playerTag;

    public PlayerNotFoundException(String playerTag, String detail, Throwable cause) {
        super("error.playerNotFound", detail, cause);
        this.playerTag = playerTag;
    }

    public String playerTag() {
        return playerTag;
    }
}
