package com.example.clashroyaleapi.domain;

import com.example.clashroyaleapi.client.dto.PlayerResponse;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RankedStandingTest {

    private static final Instant NOW = Instant.parse("2027-01-01T06:00:00Z");

    @Test
    void 世界の順位のある人は一番上のリーグとし_レーティングは一番上のリーグの人だけが持つ() {
        assertEquals(Optional.of(new RankedStanding(RankedLeague.TOP, 25, 3100)), standing(14000, 7, 3100, 25));
        assertEquals(Optional.of(new RankedStanding(RankedLeague.TOP, null, 1650)), standing(14000, 7, 1650, null));
        assertEquals(Optional.of(new RankedStanding(3, null, null)), standing(14000, 3, 0, null));
    }

    @Test
    void ランク戦に入れない人と成績の無い人は空にする() {
        assertEquals(Optional.empty(), standing(9000, 1, 0, null));
        assertEquals(Optional.empty(), RankedStanding.of(player(14000, null), NOW));
    }

    @Test
    void 強さはリーグ_レーティング_順位の順に比べる() {
        RankedStanding master = new RankedStanding(3, null, null);
        RankedStanding topWithoutRating = new RankedStanding(RankedLeague.TOP, null, null);
        RankedStanding unranked = new RankedStanding(RankedLeague.TOP, null, 1650);
        RankedStanding second = new RankedStanding(RankedLeague.TOP, 2, 3100);
        RankedStanding first = new RankedStanding(RankedLeague.TOP, 1, 3100);

        assertEquals(List.of(master, topWithoutRating, unranked, second, first),
                Stream.of(second, unranked, first, master, topWithoutRating)
                        .sorted(RankedStanding.BY_STRENGTH).toList());
    }

    private static Optional<RankedStanding> standing(int trophies, int league, int rating, Integer rank) {
        return RankedStanding.of(player(trophies, new PlayerResponse.RankedSeasonResult(league, rating, rank)), NOW);
    }

    private static PlayerResponse player(int trophies, PlayerResponse.RankedSeasonResult current) {
        return new PlayerResponse("#AAA", "太郎", 10, trophies, trophies, 900, 400, 100, null,
                List.of(), List.of(), current, null, null, List.of());
    }
}
