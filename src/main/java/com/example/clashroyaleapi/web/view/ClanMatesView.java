package com.example.clashroyaleapi.web.view;

import java.util.List;

/** プレイヤー情報画面の「クランの仲間」。mates は本人を含まない、順位の近い人。 */
public record ClanMatesView(int rank, int total, List<Mate> mates) {

    public record Mate(int rank, String pathTag, String name) {
    }
}
