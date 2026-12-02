package com.example.clashroyaleapi.web.view;

import java.util.Locale;

/** 増減の向き。画面ではCSSのクラス名(up・down・same・new)にして、色と矢印を変える。 */
public enum Trend {
    UP, DOWN, SAME, NEW;

    public static Trend of(double change) {
        return change > 0 ? UP : change < 0 ? DOWN : SAME;
    }

    public String cssClass() {
        return name().toLowerCase(Locale.ROOT);
    }
}
