package com.example.clashroyaleapi.domain;

import com.example.clashroyaleapi.client.dto.ClanResponse;
import com.example.clashroyaleapi.client.dto.ClanSearchResponse;

import java.util.List;

/**
 * クラン検索の結果。タグ完全一致・クラン名部分一致・該当なしの3通りを型で表し、
 * Controller側が「404ならフォールバック」のようなHTTPの都合を意識しなくて済むようにする。
 */
public sealed interface ClanSearchResult {

    /** タグとして一意に特定できた。 */
    record Found(ClanResponse clan) implements ClanSearchResult {
    }

    /**
     * クラン名で見つかった候補の1ページ分。
     *
     * @param total  候補の総数
     * @param offset clans の先頭が候補の何件目か(0始まり)
     */
    record Candidates(List<ClanSearchResponse.ClanSummary> clans, int total, int offset) implements ClanSearchResult {
    }

    /** タグ・クラン名のどちらとしても一致しなかった。 */
    record NotFound(String query) implements ClanSearchResult {
    }
}
