package com.example.clashroyaleapi.web.view;

import java.util.List;

/**
 * クラン情報画面の「クラン対戦の参加状況」に、攻撃できない日に出す先週の結果。
 * members は1回以上攻撃した人(表に出す)、notAttacked は1回も攻撃しなかった人(名前だけ並べる)。
 */
public record LastWarView(String intro, int membersBattled, int memberCount, int decksUsed, int maxDecks,
        int decksPerWeek, List<MemberView> members, List<MemberView> notAttacked) {

    public record MemberView(String pathTag, String name, int decksUsed) {
    }
}
