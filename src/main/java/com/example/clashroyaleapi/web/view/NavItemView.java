package com.example.clashroyaleapi.web.view;

/**
 * 上部メニューの1項目。key はメニューから移った表示をビーコンで数えるときの名前(data-nav)、labelKey は文言のキー。
 * ariaCurrent は今いる画面の項目にだけ入る(リンク先そのものなら "page"、その下の画面なら "true")。
 */
public record NavItemView(String key, String path, String labelKey, String ariaCurrent) {
}
