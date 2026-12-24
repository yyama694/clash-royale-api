package com.example.clashroyaleapi.service;

import com.example.clashroyaleapi.client.CardImageClient;
import com.example.clashroyaleapi.client.ClashRoyaleApiClient;
import com.example.clashroyaleapi.client.dto.CardsResponse;
import com.example.clashroyaleapi.client.exception.ClashRoyaleApiException;
import com.example.clashroyaleapi.domain.CardForm;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.resource.ResourceUrlProvider;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 進化・ヒーローと新カードの画像を、公式の画像が使えるときだけ公式のURLで、使えないときは手元の代わりの画像で出す。
 * 新しい進化・ヒーローは、公式の画像が遅れて来ることがある。URLだけ先に公式APIに載って置き場所では404のもの
 * (2026-10のエレクトロジャイアントの進化とエレクトロウィザードのヒーロー、2026-11の鏡の進化、2026-12のアーチャークイーンの限界突破)と、対戦では使われているのに公式APIに
 * URLすら無いもの(2026-11のジャイアントの進化)があった。新カードの通常の画像も404のことがある(2026-12のバーバリアンキング)。
 * 404のURLは裏で定期的に確かめて覚えておき、画面の表示を待たせない。後から公式に置かれれば、次の確認で公式の画像に戻る。
 *
 * 代わりの画像(`static/images/cards/`)はファンWiki(clashroyale.fandom.com)か公式ブログのカード画像を、公式と同じ
 * 285x420の同じ位置に収めたもので、枠の光り方が公式と少し違う。公式の画像が出るようになったら、画像と対応表から消してよい
 * (2026-10〜11の4つは2026-11-13に、2026-12のバーバリアンキングは2026-12-13に、公式の画像が揃ったので消した。
 * 新しい形が来たときのために仕組みは残す)。
 *
 * 公式の画像は幅285pxのPNGだけで1枚約170KBあり、幅56pxほどで見せるデッキや一覧には大きすぎるので、縮めたWebPを
 * `static/images/cards/<幅>/<フォルダ>/` に置いて使う(`scripts/make-card-images.py` で作る)。公式のURLのフォルダと
 * ファイル名で引くので、出たばかりのカードや公式のURLが変わったカードは公式の画像のまま出る。そのときはログに書くので、
 * スクリプトで縮めた画像を足す。
 */
@Service
public class CardImageService {

    private static final Logger log = LoggerFactory.getLogger(CardImageService.class);

    // 限界突破アーチャークイーンは公式ブログ(2026-12のシーズンのお知らせ)の画像から、周りの紫の光を除いて作った
    static final Map<FormIcon, String> SUBSTITUTES = Map.of(
            new FormIcon("Archer Queen", CardForm.EVOLUTION), "/images/cards/archer-queen-evolution.png");

    private static final Map<String, String> GROUND_ICONS = Map.of(
            "Spirit Empress", "/images/cards/spirit-empress-ground.png");

    private static final String IMAGES = "/images/cards/";
    /** 縮めた画像のうち、手元に置いた代わりの画像のフォルダ。ほかのフォルダの名前は公式のURLと同じ(cards・cardevolutions・cardheroes)。 */
    private static final String LOCAL_FOLDER = "local";
    private static final int LARGE_WIDTH = 285;
    private static final int THUMB_WIDTH = 190;
    private static final int MINI_WIDTH = 95;

    private final ClashRoyaleApiClient apiClient;
    private final CardImageClient imageClient;
    private final Map<FormIcon, String> substitutes;
    private final UnaryOperator<String> staticUrl;

    private volatile Set<String> missing = Set.of();
    private volatile Map<String, CardIcon> scaled = Map.of();
    private volatile Set<String> unscaled = Set.of();

    @Autowired
    public CardImageService(ClashRoyaleApiClient apiClient, CardImageClient imageClient,
            ResourceUrlProvider resourceUrls) {
        // テンプレートは th:src="${...}" でURLをそのまま出すので、内容ハッシュ付きのURLはここで作る
        this(apiClient, imageClient, SUBSTITUTES, path -> {
            String versioned = resourceUrls.getForLookupPath(path);
            return versioned != null ? versioned : path;
        });
    }

    CardImageService(ClashRoyaleApiClient apiClient, CardImageClient imageClient, Map<FormIcon, String> substitutes,
            UnaryOperator<String> staticUrl) {
        this.apiClient = apiClient;
        this.imageClient = imageClient;
        this.substitutes = substitutes;
        this.staticUrl = staticUrl;
    }

    /**
     * 縮めた画像を、元の画像のURLで引けるようにする。1画面に数百枚出るので、内容ハッシュ付きのURLはここで1度だけ作る
     * (作る仕組みが使えるのは起動が終わってから。それまでの表示は元の画像になる)。
     */
    @EventListener(ApplicationReadyEvent.class)
    public void loadScaledImages() {
        useScaledImages(scaledImages(THUMB_WIDTH));
    }

    void useScaledImages(Collection<String> files) {
        scaled = files.stream().collect(Collectors.toUnmodifiableMap(CardImageService::originalUrl,
                file -> new CardIcon(scaledUrl(LARGE_WIDTH, file), scaledUrl(THUMB_WIDTH, file),
                        scaledUrl(MINI_WIDTH, file))));
        log.info("card images: {} scaled", scaled.size());
    }

    /** その幅の縮めた画像を「cards/ファイル名.webp」の形で返す。 */
    static List<String> scaledImages(int width) {
        try {
            List<String> files = new ArrayList<>();
            for (Resource image : new PathMatchingResourcePatternResolver()
                    .getResources("classpath:/static" + IMAGES + width + "/*/*.webp")) {
                String[] path = image.getURL().getPath().split("/");
                files.add(path[path.length - 2] + "/" + path[path.length - 1]);
            }
            return files;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private String scaledUrl(int width, String file) {
        return staticUrl.apply(IMAGES + width + "/" + file);
    }

    private static String originalUrl(String file) {
        String folder = file.substring(0, file.indexOf('/'));
        String name = file.substring(folder.length() + 1, file.length() - ".webp".length());
        return folder.equals(LOCAL_FOLDER) ? IMAGES + name + ".png"
                : "https://api-assets.clashroyale.com/" + folder + "/300/" + name + ".png";
    }

    private CardIcon icon(String original) {
        CardIcon icon = scaled.get(original);
        if (icon != null) {
            return icon;
        }
        return CardIcon.unscaled(original.startsWith(IMAGES) ? staticUrl.apply(original) : original);
    }

    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.HOURS)
    public void refresh() {
        CardsResponse cards;
        try {
            cards = apiClient.getCards();
        } catch (ClashRoyaleApiException e) {
            log.warn("card images: skipped: {}", e.toString());
            return;
        }
        Set<String> found = new HashSet<>();
        for (String url : checkedIconUrls(cards)) {
            try {
                if (!imageClient.exists(url)) {
                    found.add(url);
                }
            } catch (ClashRoyaleApiException e) {
                // 置き場所に繋がらないなら残りも繋がらない。定期実行のスレッドは巡回などと共用なので、
                // 残りのタイムアウトを待たずに打ち切り、前回の結果のままにする。
                log.warn("card images: skipped: {}", e.toString());
                return;
            }
        }
        if (!found.equals(missing)) {
            log.info("card images: missing on the image host: {}", found);
        }
        missing = Set.copyOf(found);
        logUnscaled(cards);
    }

    private void logUnscaled(CardsResponse cards) {
        // 起動の途中の1回目は、縮めた画像をまだ読んでいない
        if (scaled.isEmpty()) {
            return;
        }
        Set<String> found = icons(cards)
                .flatMap(icons -> Stream.of(icons.medium(), icons.evolutionMedium(), icons.heroMedium()))
                .filter(url -> url != null && !missing.contains(url) && !scaled.containsKey(url))
                .collect(Collectors.toUnmodifiableSet());
        if (!found.equals(unscaled)) {
            log.info("card images: not scaled yet (run scripts/make-card-images.py): {}", found);
        }
        unscaled = found;
    }

    private static Stream<CardsResponse.Card.IconUrls> icons(CardsResponse cards) {
        return Stream.concat(cards.items().stream(), cards.supportItems().stream())
                .map(CardsResponse.Card::iconUrls)
                .filter(Objects::nonNull);
    }

    /**
     * 地上に出したときの形(スピリットエンプレス（地上）)のカード画像。ゲームでは別のカードだが公式APIには無いので、
     * ファンWikiのカード画像を公式と同じ285x420に収めて手元に置いた。無いカードは null。
     */
    public CardIcon groundIcon(String card) {
        String path = GROUND_ICONS.get(card);
        return path == null ? null : icon(path);
    }

    /**
     * カードのその形の画像。公式のURL(officialUrl)が置き場所にあればそれを、無い(URLが無い・置き場所に無いと
     * 分かっている)なら代わりの画像を返す。代わりも無ければ null。
     */
    public CardIcon formIcon(String card, CardForm form, String officialUrl) {
        if (officialUrl != null && !missing.contains(officialUrl)) {
            return icon(officialUrl);
        }
        String substitute = substitutes.get(new FormIcon(card, form));
        return substitute == null ? null : icon(substitute);
    }

    /**
     * カードの通常の画像。公式のURL(officialUrl)が無い・置き場所に無いと分かっていて、代わりの画像があればそれを返す。
     * 代わりが無ければ公式の画像のまま(null にすると、デッキの並びからカードごと消えてしまうため)。公式のURLも無ければ null。
     */
    public CardIcon normalIcon(String card, String officialUrl) {
        CardIcon icon = formIcon(card, CardForm.NORMAL, officialUrl);
        return icon == null && officialUrl != null ? icon(officialUrl) : icon;
    }

    /**
     * 進化・ヒーローの画像は全部確かめる(無ければ通常の画像で出すため)。通常の画像は代わりの画像を置いたカードだけ
     * (代わりが無ければ置き場所に無くても公式のURLのまま出すので、確かめても使い道が無い)。
     */
    private Set<String> checkedIconUrls(CardsResponse cards) {
        Set<String> urls = new HashSet<>();
        Stream.concat(cards.items().stream(), cards.supportItems().stream())
                .filter(card -> card.iconUrls() != null)
                .forEach(card -> {
                    CardsResponse.Card.IconUrls icons = card.iconUrls();
                    Stream.of(icons.evolutionMedium(), icons.heroMedium())
                            .filter(Objects::nonNull)
                            .forEach(urls::add);
                    if (icons.medium() != null && substitutes.containsKey(new FormIcon(card.name(), CardForm.NORMAL))) {
                        urls.add(icons.medium());
                    }
                });
        return urls;
    }

    /** card は公式APIの英語のカード名。 */
    record FormIcon(String card, CardForm form) {
    }
}
