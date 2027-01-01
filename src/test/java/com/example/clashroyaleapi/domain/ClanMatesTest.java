package com.example.clashroyaleapi.domain;

import com.example.clashroyaleapi.client.dto.ClanResponse;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClanMatesTest {

    @Test
    void 前後2人ずつを順位の順に選び本人は含めない() {
        ClanMates mates = ClanMates.of(members(10), "#P5").orElseThrow();

        assertEquals(5, mates.rank());
        assertEquals(10, mates.total());
        assertEquals(List.of(3, 4, 6, 7), ranks(mates));
    }

    @Test
    void 一番上と一番下の人では足りない分を反対側から補う() {
        assertEquals(List.of(2, 3, 4, 5), ranks(ClanMates.of(members(10), "#P1").orElseThrow()));
        assertEquals(List.of(6, 7, 8, 9), ranks(ClanMates.of(members(10), "#P10").orElseThrow()));
    }

    @Test
    void 人数の少ないクランでは全員を出し1人だけなら空になる() {
        assertEquals(List.of(1, 3), ranks(ClanMates.of(members(3), "#P2").orElseThrow()));
        assertEquals(List.of(), ranks(ClanMates.of(members(1), "#P1").orElseThrow()));
    }

    @Test
    void シャープの無いタグでも本人を見つける() {
        assertEquals(2, ClanMates.of(members(3), "p2").orElseThrow().rank());
    }

    @Test
    void 本人がメンバーにいないか順位が無ければ空() {
        assertEquals(Optional.empty(), ClanMates.of(members(3), "#P9"));
        assertEquals(Optional.empty(), ClanMates.of(null, "#P1"));
        assertTrue(ClanMates.of(List.of(member("#P1", 0)), "#P1").isEmpty());
    }

    private static List<Integer> ranks(ClanMates mates) {
        return mates.nearest().stream().map(ClanResponse.Member::clanRank).toList();
    }

    private static List<ClanResponse.Member> members(int count) {
        return IntStream.rangeClosed(1, count).mapToObj(rank -> member("#P" + rank, rank)).toList();
    }

    private static ClanResponse.Member member(String tag, int rank) {
        return new ClanResponse.Member(tag, "name" + rank, "member", 9000, 0, null, rank);
    }
}
