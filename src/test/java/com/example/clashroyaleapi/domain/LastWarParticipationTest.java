package com.example.clashroyaleapi.domain;

import com.example.clashroyaleapi.client.dto.ClanResponse;
import com.example.clashroyaleapi.client.dto.RiverRaceLogResponse;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LastWarParticipationTest {

    private static final Instant TUESDAY = Instant.parse("2026-12-22T12:00:00Z");

    private static ClanResponse.Member member(String tag, String name) {
        ClanResponse.Member member = mock(ClanResponse.Member.class);
        when(member.tag()).thenReturn(tag);
        when(member.name()).thenReturn(name);
        return member;
    }

    private static RiverRaceLogResponse.RiverRace race(String createdDate, String clanTag,
            RiverRaceLogResponse.Participant... participants) {
        return new RiverRaceLogResponse.RiverRace(createdDate, List.of(
                new RiverRaceLogResponse.Standing(1, 0, new RiverRaceLogResponse.Clan("#OTHER", "other", 0,
                        List.of(new RiverRaceLogResponse.Participant("#A", "Alice", 9)))),
                new RiverRaceLogResponse.Standing(2, 0, new RiverRaceLogResponse.Clan(clanTag, "mine", 0,
                        List.of(participants)))));
    }

    private static RiverRaceLogResponse.Participant participant(String tag, int decksUsed) {
        return new RiverRaceLogResponse.Participant(tag, "name", decksUsed);
    }

    @Test
    void 一番新しい週の自分のクランの使用デッキ数を_少ない順に並べる() {
        RiverRaceLogResponse log = new RiverRaceLogResponse(List.of(
                race("20261221T094215.000Z", "#MINE", participant("#A", 16), participant("#B", 0),
                        participant("#C", 5), participant("#LEFT", 12)),
                race("20261214T094001.000Z", "#MINE", participant("#A", 1))));

        LastWarParticipation war = LastWarParticipation.of("#MINE",
                List.of(member("#A", "Alice"), member("#B", "Bob"), member("#C", "Carol")), log, TUESDAY).orElseThrow();

        assertEquals(LocalDate.of(2026, 12, 21), war.endedOn());
        assertEquals(List.of(new LastWarParticipation.Member("#B", "Bob", 0),
                new LastWarParticipation.Member("#C", "Carol", 5),
                new LastWarParticipation.Member("#A", "Alice", 16)), war.members());
        assertEquals(2, war.membersBattled());
        assertEquals(21, war.decksUsed());
        assertEquals(48, war.maxDecks());
    }

    @Test
    void 参加者にいないメンバーは後から加入した人なので入れない() {
        RiverRaceLogResponse log = new RiverRaceLogResponse(List.of(
                race("20261221T094215.000Z", "#MINE", participant("#A", 16))));

        LastWarParticipation war = LastWarParticipation.of("#MINE",
                List.of(member("#A", "Alice"), member("#NEW", "Newcomer")), log, TUESDAY).orElseThrow();

        assertEquals(List.of("#A"), war.members().stream().map(LastWarParticipation.Member::tag).toList());
    }

    @Test
    void 一番新しい結果が先週のものでなければ空() {
        RiverRaceLogResponse log = new RiverRaceLogResponse(List.of(
                race("20261214T094001.000Z", "#MINE", participant("#A", 16))));

        assertEquals(Optional.empty(), LastWarParticipation.of("#MINE", List.of(member("#A", "Alice")), log, TUESDAY));
    }

    @Test
    void 結果が無いか今のメンバーが1人も入っていなければ空() {
        List<ClanResponse.Member> members = List.of(member("#NEW", "Newcomer"));

        assertEquals(Optional.empty(), LastWarParticipation.of("#MINE", members,
                new RiverRaceLogResponse(List.of()), TUESDAY));
        assertEquals(Optional.empty(), LastWarParticipation.of("#MINE", members, new RiverRaceLogResponse(List.of(
                race("20261221T094215.000Z", "#MINE", participant("#A", 16)))), TUESDAY));
    }
}
