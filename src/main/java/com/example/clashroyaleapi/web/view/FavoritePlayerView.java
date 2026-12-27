package com.example.clashroyaleapi.web.view;

/** trophies・ranked・clanName・clanPathTag は found() のときだけ値を持つ(ranked はランク戦に入れない人なら null)。 */
public record FavoritePlayerView(FavoriteRowStatus status, String pathTag, String tag, String name,
        Integer trophies, RankedStandingView ranked, String clanName, String clanPathTag) {

    public boolean found() {
        return status == FavoriteRowStatus.FOUND;
    }

    public boolean notFound() {
        return status == FavoriteRowStatus.NOT_FOUND;
    }
}
