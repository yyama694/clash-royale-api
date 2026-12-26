package com.example.clashroyaleapi.web.view;

import java.util.List;

/** 上部メニュー。束の後ろにクイズを並べ、お気に入りは言語メニューの隣に☆で出す。 */
public record NavMenuView(List<NavGroupView> groups, NavItemView quiz, NavItemView favorites) {
}
