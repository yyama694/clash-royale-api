package com.example.clashroyaleapi.domain;

import com.example.clashroyaleapi.client.ApiTimestamp;
import com.example.clashroyaleapi.client.Tags;
import com.example.clashroyaleapi.client.dto.ClanResponse;
import com.example.clashroyaleapi.client.dto.RiverRaceLogResponse;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 先週(一番新しく終わった週)のクラン対戦での、今のメンバーそれぞれの使用デッキ数。攻撃できない日に、今週の参加状況の代わりに出す。
 * 対戦の参加者には1回も攻撃しなかったメンバーも0として入る(2026-12-26に実データで確認)。参加者にいない今のメンバーは
 * 対戦の後に加入した人で、「攻撃しなかった」とは言えないので入れない。
 */
public record LastWarParticipation(LocalDate endedOn, List<Member> members) {

    private static final int BATTLE_DAYS = 4;
    public static final int DECKS_PER_WEEK = ClanWarParticipation.DECKS_PER_DAY * BATTLE_DAYS;

    /** 攻撃できない日は対戦が終わってから3日ほど。これより古い結果しか無ければ、先週は対戦していない(か、まだ結果が出ていない)。 */
    static final Duration MAX_AGE = Duration.ofDays(4);

    public record Member(String tag, String name, int decksUsed) {
    }

    public static Optional<LastWarParticipation> of(String clanTag, List<ClanResponse.Member> memberList,
            RiverRaceLogResponse log, Instant now) {
        if (log == null || log.items() == null || log.items().isEmpty() || memberList == null) {
            return Optional.empty();
        }
        RiverRaceLogResponse.RiverRace latest = log.items().getFirst();
        Instant endedAt = ApiTimestamp.parse(latest.createdDate()).orElse(null);
        if (endedAt == null || endedAt.isBefore(now.minus(MAX_AGE))) {
            return Optional.empty();
        }
        Map<String, Integer> decksByTag = participants(Tags.normalize(clanTag), latest)
                .filter(p -> p.tag() != null)
                .collect(Collectors.toMap(p -> Tags.normalize(p.tag()), RiverRaceLogResponse.Participant::decksUsed,
                        (first, second) -> first));
        List<Member> members = memberList.stream()
                .filter(member -> decksByTag.containsKey(Tags.normalize(member.tag())))
                .map(member -> new Member(member.tag(), member.name(), decksByTag.get(Tags.normalize(member.tag()))))
                .sorted(Comparator.comparingInt(Member::decksUsed))
                .toList();
        return members.isEmpty() ? Optional.empty()
                : Optional.of(new LastWarParticipation(LocalDate.ofInstant(endedAt, ZoneOffset.UTC), members));
    }

    private static Stream<RiverRaceLogResponse.Participant> participants(String clanTag,
            RiverRaceLogResponse.RiverRace race) {
        return race.standings() == null ? Stream.empty() : race.standings().stream()
                .map(RiverRaceLogResponse.Standing::clan)
                .filter(clan -> clan != null && clan.tag() != null && clan.participants() != null
                        && Tags.normalize(clan.tag()).equals(clanTag))
                .flatMap(clan -> clan.participants().stream());
    }

    public int membersBattled() {
        return (int) members.stream().filter(m -> m.decksUsed() > 0).count();
    }

    public int decksUsed() {
        return members.stream().mapToInt(Member::decksUsed).sum();
    }

    public int maxDecks() {
        return members.size() * DECKS_PER_WEEK;
    }
}
