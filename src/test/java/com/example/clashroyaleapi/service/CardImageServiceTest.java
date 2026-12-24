package com.example.clashroyaleapi.service;

import com.example.clashroyaleapi.client.CardImageClient;
import com.example.clashroyaleapi.client.ClashRoyaleApiClient;
import com.example.clashroyaleapi.client.dto.CardsResponse;
import com.example.clashroyaleapi.client.exception.ApiUnavailableException;
import com.example.clashroyaleapi.domain.CardForm;
import com.example.clashroyaleapi.domain.CardStats;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CardImageServiceTest {

    private ClashRoyaleApiClient apiClient;
    private CardImageClient imageClient;
    private CardImageService service;

    @BeforeEach
    void setUp() {
        apiClient = mock(ClashRoyaleApiClient.class);
        imageClient = mock(CardImageClient.class);
        when(apiClient.getCards()).thenReturn(new CardsResponse(List.of(
                card(1, "knight.png", "knight-evo.png", "knight-hero.png"),
                card(2, "giant.png", "giant-evo.png", "giant-hero.png"),
                card(3, "zap.png", null, null)), List.of()));
        when(imageClient.exists(anyString())).thenReturn(true);
        service = new CardImageService(apiClient, imageClient,
                Map.of(new CardImageService.FormIcon("Card2", CardForm.HERO), "/images/cards/giant-hero.png",
                        new CardImageService.FormIcon("Card3", CardForm.EVOLUTION), "/images/cards/zap-evo.png",
                        new CardImageService.FormIcon("Card3", CardForm.NORMAL), "/images/cards/zap.png"),
                path -> path.replace(".", "-abc123."));
    }

    @Test
    void 置き場所に無い進化とヒーローの画像だけを使わない() {
        when(imageClient.exists("giant-evo.png")).thenReturn(false);

        service.refresh();

        assertNull(giantEvolution());
        assertEquals(CardIcon.unscaled("knight-evo.png"), service.formIcon("Card1", CardForm.EVOLUTION, "knight-evo.png"));
        assertEquals(CardIcon.unscaled("knight-hero.png"), service.formIcon("Card1", CardForm.HERO, "knight-hero.png"));
        assertNull(service.formIcon("Card1", CardForm.EVOLUTION, null));
    }

    @Test
    void 地上のエリクサーがあるカードにはすべて地上の形の画像を置いてある() {
        CardImageService real = withRealImages();
        CardStats stats = new CardStatsService().stats();

        List<String> cards = stats.byCard().keySet().stream()
                .filter(card -> stats.groundElixir(card).isPresent())
                .toList();

        assertFalse(cards.isEmpty());
        for (String card : cards) {
            assertScaled(real.groundIcon(card));
        }
        assertNull(real.groundIcon("Knight"));
    }

    @Test
    void 代わりの画像はすべて縮めたものも置いてある() {
        CardImageService real = withRealImages();
        CardImageService.SUBSTITUTES.forEach((icon, path) -> {
            assertNotNull(getClass().getResource("/static" + path), path);
            assertScaled(real.formIcon(icon.card(), icon.form(), null));
        });
    }

    @Test
    void 縮めた画像はどの幅にも同じカードがそろっている() {
        Set<String> thumbs = Set.copyOf(CardImageService.scaledImages(190));

        assertFalse(thumbs.isEmpty());
        assertEquals(thumbs, Set.copyOf(CardImageService.scaledImages(95)));
        assertEquals(thumbs, Set.copyOf(CardImageService.scaledImages(285)));
    }

    @Test
    void 公式の画像も代わりの画像も縮めたものがあれば見せる大きさごとのURLにする() {
        service.useScaledImages(List.of("cardheroes/abc.webp", "local/zap-evo.webp"));

        assertEquals(new CardIcon("/images/cards/285/cardheroes/abc-abc123.webp",
                        "/images/cards/190/cardheroes/abc-abc123.webp", "/images/cards/95/cardheroes/abc-abc123.webp"),
                service.formIcon("Card1", CardForm.HERO, "https://api-assets.clashroyale.com/cardheroes/300/abc.png"));
        assertEquals(new CardIcon("/images/cards/285/local/zap-evo-abc123.webp",
                        "/images/cards/190/local/zap-evo-abc123.webp", "/images/cards/95/local/zap-evo-abc123.webp"),
                service.formIcon("Card3", CardForm.EVOLUTION, null));
        // 通常・限界突破・ヒーローは同じファイル名でフォルダだけが違うので、名前だけで取り違えない
        String normal = "https://api-assets.clashroyale.com/cards/300/abc.png";
        assertEquals(CardIcon.unscaled(normal), service.normalIcon("Card1", normal));
    }

    private CardImageService withRealImages() {
        CardImageService real = new CardImageService(apiClient, imageClient, CardImageService.SUBSTITUTES, path -> path);
        real.loadScaledImages();
        return real;
    }

    private void assertScaled(CardIcon icon) {
        for (String url : List.of(icon.large(), icon.thumb(), icon.mini())) {
            assertTrue(url.endsWith(".webp"), url);
            assertNotNull(getClass().getResource("/static" + url), url);
        }
    }

    @Test
    void 確かめる前はURLをそのまま使う() {
        assertEquals(CardIcon.unscaled("giant-evo.png"), giantEvolution());
    }

    @Test
    void 後から置き場所に画像が置かれれば使う() {
        when(imageClient.exists("giant-evo.png")).thenReturn(false);
        service.refresh();
        when(imageClient.exists("giant-evo.png")).thenReturn(true);

        service.refresh();

        assertEquals(CardIcon.unscaled("giant-evo.png"), giantEvolution());
    }

    @Test
    void 置き場所に繋がらなければ前回の結果のままにする() {
        when(imageClient.exists("giant-evo.png")).thenReturn(false);
        service.refresh();
        when(imageClient.exists(anyString())).thenThrow(new ApiUnavailableException("timeout", null));

        service.refresh();

        assertNull(giantEvolution());
        assertEquals(CardIcon.unscaled("knight-evo.png"), service.formIcon("Card1", CardForm.EVOLUTION, "knight-evo.png"));
    }

    @Test
    void カード一覧が取れなければ前回の結果のままにする() {
        when(imageClient.exists("giant-evo.png")).thenReturn(false);
        service.refresh();
        when(apiClient.getCards()).thenThrow(new ApiUnavailableException("timeout", null));

        service.refresh();

        assertNull(giantEvolution());
    }

    @Test
    void 置き場所に無い画像は代わりの画像があればそれを使う() {
        when(imageClient.exists("giant-hero.png")).thenReturn(false);
        service.refresh();

        assertEquals(CardIcon.unscaled("/images/cards/giant-hero-abc123.png"), service.formIcon("Card2", CardForm.HERO, "giant-hero.png"));
    }

    @Test
    void 公式APIに形の画像のURLが無くても代わりの画像があればそれを使う() {
        service.refresh();

        assertEquals(CardIcon.unscaled("/images/cards/zap-evo-abc123.png"), service.formIcon("Card3", CardForm.EVOLUTION, null));
        assertNull(service.formIcon("Card3", CardForm.HERO, null));
    }

    @Test
    void 代わりの画像があっても置き場所にあれば公式の画像を使う() {
        service.refresh();

        assertEquals(CardIcon.unscaled("giant-hero.png"), service.formIcon("Card2", CardForm.HERO, "giant-hero.png"));
    }

    @Test
    void 新カードの通常の画像は置き場所に無ければ代わりの画像を使う() {
        when(imageClient.exists("zap.png")).thenReturn(false);
        service.refresh();

        assertEquals(CardIcon.unscaled("/images/cards/zap-abc123.png"), service.normalIcon("Card3", "zap.png"));
    }

    @Test
    void 通常の画像は代わりの画像があっても置き場所にあれば公式の画像を使う() {
        service.refresh();

        assertEquals(CardIcon.unscaled("zap.png"), service.normalIcon("Card3", "zap.png"));
        assertEquals(CardIcon.unscaled("/images/cards/zap-abc123.png"), service.normalIcon("Card3", null));
    }

    @Test
    void 代わりの画像の無い通常の画像は確かめずに公式のURLのまま使う() {
        when(imageClient.exists("knight.png")).thenReturn(false);
        service.refresh();

        assertEquals(CardIcon.unscaled("knight.png"), service.normalIcon("Card1", "knight.png"));
        verify(imageClient, never()).exists("knight.png");
    }

    private CardIcon giantEvolution() {
        return service.formIcon("Card2", CardForm.EVOLUTION, "giant-evo.png");
    }

    private static CardsResponse.Card card(int id, String medium, String evolution, String hero) {
        return new CardsResponse.Card(id, "Card" + id, 16, null, 3, "common",
                new CardsResponse.Card.IconUrls(medium, evolution, hero));
    }
}
