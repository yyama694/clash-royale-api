package com.example.clashroyaleapi.web.view;

/**
 * プレイヤー情報画面へのリンクとして表示する名前。
 *
 * @param pathTag 公式APIに見つからず、プレイヤー情報画面が開けないと分かっている人は null(リンクを付けず名前だけを出す)
 */
public record PlayerLinkView(String name, String pathTag) {
}
