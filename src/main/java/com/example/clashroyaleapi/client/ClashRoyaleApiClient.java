package com.example.clashroyaleapi.client;

import com.example.clashroyaleapi.client.dto.BattleLogEntry;
import com.example.clashroyaleapi.client.dto.CardsResponse;
import com.example.clashroyaleapi.client.dto.ClanRankingResponse;
import com.example.clashroyaleapi.client.dto.ClanResponse;
import com.example.clashroyaleapi.client.dto.ClanSearchResponse;
import com.example.clashroyaleapi.client.dto.CurrentRiverRaceResponse;
import com.example.clashroyaleapi.client.dto.LocationsResponse;
import com.example.clashroyaleapi.client.dto.PlayerRankingResponse;
import com.example.clashroyaleapi.client.dto.PlayerResponse;
import com.example.clashroyaleapi.client.dto.RiverRaceLogResponse;
import com.example.clashroyaleapi.client.dto.SeasonsResponse;
import com.example.clashroyaleapi.client.exception.ApiAccessDeniedException;
import com.example.clashroyaleapi.client.exception.ApiMaintenanceException;
import com.example.clashroyaleapi.client.exception.ApiRateLimitException;
import com.example.clashroyaleapi.client.exception.ApiUnavailableException;
import com.example.clashroyaleapi.client.exception.ClashRoyaleApiException;
import com.example.clashroyaleapi.client.exception.PlayerNotFoundException;
import com.example.clashroyaleapi.client.exception.ResourceNotFoundException;
import com.example.clashroyaleapi.config.ClashRoyaleApiProperties;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

@Component
public class ClashRoyaleApiClient {

    // 公式APIはこれより古い週を返さない(limit=12で頼んでも10週だった。2026-10-18に確認)。
    private static final int RIVER_RACE_HISTORY_WEEKS = 10;

    // キーは正規化後のタグにする。"2pyl" と "#2PYL" のような表記違いで同じプレイヤー・クランを取り直さないため。
    private static final String TAG_KEY = "T(com.example.clashroyaleapi.client.Tags).normalize(#tag)";

    private static final String FINISHED_SEASONS_KEY =
            "T(com.example.clashroyaleapi.domain.SeasonCalendar).currentSeasonStart(T(java.time.Instant).now())";

    private final RestClient restClient;

    /**
     * RestClient.Builder はSpring Bootが用意したものを受け取る。自前で RestClient.builder() を呼ぶと
     * spring.http.clients.* のタイムアウト設定やHTTPクライアントのメトリクスが一切効かなくなるため。
     */
    public ClashRoyaleApiClient(RestClient.Builder builder, ClashRoyaleApiProperties properties) {
        this.restClient = builder
                .baseUrl(properties.baseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.token())
                .build();
    }

    @Cacheable(cacheNames = "players", key = TAG_KEY)
    public PlayerResponse getPlayer(String tag) {
        return forPlayer(tag, () -> {
            PlayerResponse player = call(() -> restClient.get()
                    .uri("/players/{tag}", Tags.normalize(tag))
                    .retrieve()
                    .body(PlayerResponse.class));
            return requireFound(player, ResourceNotFoundException.ANY, "player " + tag);
        });
    }

    /**
     * 公式APIにそのプレイヤーがいるか(応答の中身は読まない)。いないと分かったとき(404)だけ false にし、混雑や通信エラーは
     * 例外のまま投げる。例外はキャッシュに載らないので、次に聞かれたときに確かめ直す。
     */
    @Cacheable(cacheNames = "playerExistence", key = TAG_KEY)
    public boolean playerExists(String tag) {
        try {
            call(() -> restClient.get().uri("/players/{tag}", Tags.normalize(tag)).retrieve().toBodilessEntity());
            return true;
        } catch (ResourceNotFoundException e) {
            return false;
        }
    }

    @Cacheable(cacheNames = "clans", key = TAG_KEY)
    public ClanResponse getClan(String tag) {
        return fetchClan(tag);
    }

    /** 標本用(ClanSampler)。getRiverRaceLog と同じ理由でキャッシュしない。 */
    public ClanResponse getClanUncached(String tag) {
        return fetchClan(tag);
    }

    private ClanResponse fetchClan(String tag) {
        ClanResponse clan = call(() -> restClient.get()
                .uri("/clans/{tag}", Tags.normalize(tag))
                .retrieve()
                .body(ClanResponse.class), ResourceNotFoundException.CLAN);
        return requireFound(clan, ResourceNotFoundException.CLAN, "clan " + tag);
    }

    /** クラン対戦に参加していないクランでは404(ResourceNotFoundException)になる。 */
    @Cacheable(cacheNames = "riverRaces", key = TAG_KEY)
    public CurrentRiverRaceResponse getCurrentRiverRace(String tag) {
        CurrentRiverRaceResponse race = call(() -> restClient.get()
                .uri("/clans/{tag}/currentriverrace", Tags.normalize(tag))
                .retrieve()
                .body(CurrentRiverRaceResponse.class));
        return requireFound(race, ResourceNotFoundException.ANY, "current river race " + tag);
    }

    // 公式APIのクラン名検索。タグ検索と異なり、完全一致ではなく部分一致で検索される。
    @Cacheable("clanSearches")
    public List<ClanSearchResponse.ClanSummary> searchClansByName(String name) {
        ClanSearchResponse response = call(() -> restClient.get()
                // 名前はURI変数として渡す。queryParam に直接入れると "{" がURI変数として展開されて例外になり、
                // "+" もエンコードされず公式API側で空白と解釈される。
                .uri(uriBuilder -> uriBuilder.path("/clans").queryParam("name", "{name}").build(name))
                .retrieve()
                .body(ClanSearchResponse.class));
        return itemsOf(response, ClanSearchResponse::items);
    }

    /**
     * 指定範囲のクランランキング上位。locationId には "global" か /locations が返す数値IDを渡す。
     * プレイヤーのトロフィーランキング(/rankings/players)は現在の公式API仕様では常に空配列を返すため使わない。
     */
    @Cacheable("clanRankings")
    public List<ClanRankingResponse.RankedClan> getClanRankings(String locationId, int limit) {
        ClanRankingResponse response = call(() -> restClient.get()
                .uri(uriBuilder -> uriBuilder.path("/locations/{locationId}/rankings/clans")
                        .queryParam("limit", limit)
                        .build(locationId))
                .retrieve()
                .body(ClanRankingResponse.class));
        return itemsOf(response, ClanRankingResponse::items);
    }

    /**
     * カード一覧(通常のカードとタワーユニット)。カードの詳細表示に使う。
     * 公式APIは説明文やステータスを返さないため、名前・画像・レアリティ・エリクサー・最大レベル・進化の有無だけが取れる。
     */
    @Cacheable("cards")
    public CardsResponse getCards() {
        CardsResponse response = call(() -> restClient.get()
                .uri(uriBuilder -> uriBuilder.path("/cards").build())
                .retrieve()
                .body(CardsResponse.class));
        return new CardsResponse(itemsOf(response, CardsResponse::items),
                itemsOf(response, CardsResponse::supportItems));
    }

    /**
     * 国・地域の一覧。公式APIのlocationIdは国コードから機械的に導けないため、この一覧から引く必要がある。
     * 内容はほぼ変化しないので、キャッシュが切れてもAPIへの負荷は小さい。
     */
    @Cacheable("locations")
    public List<LocationsResponse.Location> getLocations() {
        LocationsResponse response = call(() -> restClient.get()
                .uri(uriBuilder -> uriBuilder.path("/locations").queryParam("limit", 1000).build())
                .retrieve()
                .body(LocationsResponse.class));
        return itemsOf(response, LocationsResponse::items);
    }

    /**
     * パス・オブ・レジェンドの個人ランキング上位(現在シーズン)。locationIdは "global" か数値ID。
     * トロフィーの個人ランキング(/rankings/players)は公式API側が常に空配列を返すため、こちらを使う。
     * なお /pathoflegend/{seasonId}/rankings/players は確定済みシーズン専用で、当月や国別は404になる。
     */
    @Cacheable("playerRankings")
    public List<PlayerRankingResponse.RankedPlayer> getPathOfLegendRankings(String locationId, int limit) {
        PlayerRankingResponse response = call(() -> restClient.get()
                .uri(uriBuilder -> uriBuilder.path("/locations/{locationId}/pathoflegend/players")
                        .queryParam("limit", limit)
                        .build(locationId))
                .retrieve()
                .body(PlayerRankingResponse.class));
        return itemsOf(response, PlayerRankingResponse::items);
    }

    /**
     * 終わったシーズンのうち最新のもののID("2026-09"など)。一覧が空なら null。
     * null はキャッシュしない(2026-10-17に再起動直後の1回だけ空が返り、1時間そのまま使われた)。
     * キーをシーズンの開始時刻にして、シーズンが切り替わったら前のシーズン中に取った値を使わない。
     * 切り替わった直後で、終わったばかりのシーズンがまだ一覧に無い値もキャッシュしない
     * (公式APIに載るまでの間を1時間引きずり、トップページに2つ前のシーズンの最終順位が出るため)。
     */
    @Cacheable(value = "finishedSeasons", key = FINISHED_SEASONS_KEY,
            unless = "#result == null || T(com.example.clashroyaleapi.domain.SeasonCalendar)"
                    + ".awaitingLastFinishedSeason(T(java.util.List).of(#result), T(java.time.Instant).now())")
    public String getLatestFinishedSeasonId() {
        List<SeasonsResponse.Season> seasons = finishedSeasons();
        return seasons.isEmpty() ? null : seasons.getLast().id();
    }

    /**
     * 終わったシーズンのID(古い順・重複なし)。シーズンごとの最終順位の画面の一覧に使う。
     * キャッシュの扱いは {@link #getLatestFinishedSeasonId()} と同じ(載る前の一覧を持つと、終わったばかりのシーズンの画面が404になる)。
     */
    @Cacheable(value = "finishedSeasonIds", key = FINISHED_SEASONS_KEY,
            unless = "T(com.example.clashroyaleapi.domain.SeasonCalendar)"
                    + ".awaitingLastFinishedSeason(#result, T(java.time.Instant).now())")
    public List<String> getFinishedSeasonIds() {
        return finishedSeasons().stream().map(SeasonsResponse.Season::id).distinct().toList();
    }

    private List<SeasonsResponse.Season> finishedSeasons() {
        SeasonsResponse response = call(() -> restClient.get()
                .uri("/locations/global/seasons")
                .retrieve()
                .body(SeasonsResponse.class));
        return itemsOf(response, SeasonsResponse::items);
    }

    /**
     * 終わったシーズンのランク戦の最終順位(グローバルだけ。国別は404になる)。
     * 空はキャッシュしない(終わった直後に空が返ると、最終順位の画面が1時間404になるため)。
     */
    @Cacheable(value = "finishedSeasonPlayerRankings", unless = "#result.isEmpty()")
    public List<PlayerRankingResponse.RankedPlayer> getFinishedSeasonPathOfLegendRankings(String seasonId, int limit) {
        return fetchFinishedSeasonPathOfLegendRankings(seasonId, limit);
    }

    /**
     * 過去の全シーズンの最終順位の索引(WorldRankMarkService)用。約50シーズンを順に読むので、
     * 最終順位の画面のキャッシュ(12件)を押し出さないよう、キャッシュを通さない。
     */
    public List<PlayerRankingResponse.RankedPlayer> getFinishedSeasonPathOfLegendRankingsUncached(String seasonId,
            int limit) {
        return fetchFinishedSeasonPathOfLegendRankings(seasonId, limit);
    }

    private List<PlayerRankingResponse.RankedPlayer> fetchFinishedSeasonPathOfLegendRankings(String seasonId, int limit) {
        PlayerRankingResponse response = call(() -> restClient.get()
                .uri(uriBuilder -> uriBuilder.path("/locations/global/pathoflegend/{seasonId}/rankings/players")
                        .queryParam("limit", limit)
                        .build(seasonId))
                .retrieve()
                .body(PlayerRankingResponse.class));
        return itemsOf(response, PlayerRankingResponse::items);
    }

    // battlelogはAPI仕様上、直近の対戦を返すのみで件数指定やページネーションはできない。返却件数は変動する(上限は保証されない)。
    @Cacheable(cacheNames = "battleLogs", key = TAG_KEY)
    public List<BattleLogEntry> getBattleLog(String tag) {
        return fetchBattleLog(tag);
    }

    /** 巡回用。getRiverRaceLog と同じ理由でキャッシュしない。 */
    public List<BattleLogEntry> getBattleLogUncached(String tag) {
        return fetchBattleLog(tag);
    }

    private List<BattleLogEntry> fetchBattleLog(String tag) {
        List<BattleLogEntry> log = forPlayer(tag, () -> call(() -> restClient.get()
                .uri("/players/{tag}/battlelog", Tags.normalize(tag))
                .retrieve()
                .body(new ParameterizedTypeReference<List<BattleLogEntry>>() {
                })));
        return log == null ? List.of() : log;
    }

    /**
     * クラン対戦の履歴。巡回専用なので、意図的に @Cacheable を付けていない。
     * 巡回の結果をキャッシュに載せると、2度は使わないデータでメモリが埋まり、利用者の分が追い出されるため。
     */
    public RiverRaceLogResponse getRiverRaceLog(String clanTag, int limit) {
        return fetchRiverRaceLog(clanTag, limit);
    }

    /** クラン情報画面の「クラン対戦成績」用。巡回の分とは別のキャッシュに載せ、利用者の分だけを持つ。 */
    @Cacheable(cacheNames = "riverRaceLogs", key = TAG_KEY)
    public RiverRaceLogResponse getRiverRaceHistory(String tag) {
        return fetchRiverRaceLog(tag, RIVER_RACE_HISTORY_WEEKS);
    }

    private RiverRaceLogResponse fetchRiverRaceLog(String clanTag, int limit) {
        RiverRaceLogResponse response = call(() -> restClient.get()
                .uri(uriBuilder -> uriBuilder.path("/clans/{tag}/riverracelog")
                        .queryParam("limit", limit)
                        .build(Tags.normalize(clanTag)))
                .retrieve()
                .body(RiverRaceLogResponse.class));
        return response == null || response.items() == null ? new RiverRaceLogResponse(List.of()) : response;
    }

    /** 応答が空(null)のときや、一覧の項目が無いときは空の一覧にする。 */
    private static <R, T> List<T> itemsOf(R response, Function<R, List<T>> items) {
        List<T> list = response == null ? null : items.apply(response);
        return list == null ? List.of() : list;
    }

    /** 「見つからない」を、どのプレイヤーを探していたかが分かる例外にして投げ直す。 */
    private static <T> T forPlayer(String tag, Supplier<T> request) {
        try {
            return request.get();
        } catch (ResourceNotFoundException e) {
            throw new PlayerNotFoundException(tag, e.getMessage(), e.getCause());
        }
    }

    private <T> T call(Supplier<T> request) {
        return call(request, ResourceNotFoundException.ANY);
    }

    /** @param notFoundKey 404(と400)のときに画面に出す文言のキー。何を探していたかで変える。 */
    private <T> T call(Supplier<T> request, String notFoundKey) {
        try {
            return request.get();
        } catch (RestClientResponseException e) {
            throw translate(e, notFoundKey);
        } catch (ResourceAccessException e) {
            // 接続タイムアウト・読み取りタイムアウト・名前解決失敗。未捕捉だと500の白画面に落ちる。
            throw new ApiUnavailableException("clash royale api not reachable", e);
        } catch (RestClientException e) {
            // 本文の読み取り中に接続が切れた(EOF)場合などは、ResourceAccessExceptionではなくこの例外で届く。
            throw new ApiUnavailableException("failed to read clash royale api response", e);
        }
    }

    static ClashRoyaleApiException translate(RestClientResponseException e, String notFoundKey) {
        return switch (e.getStatusCode().value()) {
            // タグとして不正な形式の場合、公式APIは404ではなく400を返す。どちらも「見つからない」として扱う。
            case 400, 404 -> new ResourceNotFoundException(notFoundKey, e.getStatusText(), e);
            case 403 -> new ApiAccessDeniedException(e.getStatusText(), e);
            case 429 -> new ApiRateLimitException(e.getStatusText(), e);
            // メンテナンス中は {"reason":"inMaintenance",...} が返る(2026-09-24に本番ログで確認)。
            case 503 -> e.getResponseBodyAsString().contains("\"inMaintenance\"")
                    ? new ApiMaintenanceException("in maintenance", e)
                    : new ApiUnavailableException(e.getStatusCode() + " " + e.getStatusText(), e);
            default -> new ApiUnavailableException(e.getStatusCode() + " " + e.getStatusText(), e);
        };
    }

    // RestClient は 204 やボディ空のときに null を返しうるため、呼び出し側でNPEにせず例外に寄せる。
    private <T> T requireFound(T body, String notFoundKey, String what) {
        if (body == null) {
            throw new ResourceNotFoundException(notFoundKey, "empty body for " + what, null);
        }
        return body;
    }
}
