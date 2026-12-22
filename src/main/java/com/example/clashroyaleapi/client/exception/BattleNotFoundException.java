package com.example.clashroyaleapi.client.exception;

/**
 * battleTimeで指定された対戦が対戦履歴に無い。
 * 対戦履歴は新しい対戦が入るたびに古いものが押し出されるため、時間が経ったリンクは自然にここへ来る。
 * 対戦履歴は取れているので、そのプレイヤーはいる。エラー画面からプレイヤー情報画面へ案内するためにタグを持つ。
 */
public final class BattleNotFoundException extends ClashRoyaleApiException {

    private final String playerTag;

    public BattleNotFoundException(String playerTag, String battleTime) {
        super("error.battleNotFound", "battle " + battleTime + " of " + playerTag, null);
        this.playerTag = playerTag;
    }

    public String playerTag() {
        return playerTag;
    }
}
