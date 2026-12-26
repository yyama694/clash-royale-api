package com.example.clashroyaleapi.web.view;

import java.util.List;

/** 上部メニューの、押すと開く束。current は今いる画面がこの束の中にあるとき true。 */
public record NavGroupView(String labelKey, boolean current, List<NavItemView> items) {
}
