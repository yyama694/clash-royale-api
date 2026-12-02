package com.example.clashroyaleapi.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * サイト内のURLの組み立て。クエリの「?」と「&」の使い分けやサイトのオリジンを、画面ごとに書かずにここで決める
 * (片方だけ直すと、二重の「?」や、CSRFの確かめが正しい送信を拒む食い違いになるため)。
 */
public final class Urls {

    private Urls() {
    }

    /**
     * サイトのオリジン(https://ドメイン)。ApacheからのX-Forwarded-*を反映済みの値(forward-headers-strategy: framework)
     * なので、本番でもHTTPSのドメインになる。hreflangなどの絶対URLにも、CSRFの確かめにも使う。
     */
    public static String origin(HttpServletRequest request) {
        return ServletUriComponentsBuilder.fromRequestUri(request)
                .replacePath(null)
                .replaceQuery(null)
                .toUriString();
    }

    /**
     * パラメータを1つ足す。value が null なら名前だけを足す(?favoriteLimit)。「#」から後ろは最後に残す。
     * value はURLに書ける形のもの(言語コードなど)だけを渡す。
     */
    public static String withParam(String url, String name, String value) {
        int hash = url.indexOf('#');
        String beforeFragment = hash < 0 ? url : url.substring(0, hash);
        String fragment = hash < 0 ? "" : url.substring(hash);
        String separator = !beforeFragment.contains("?") ? "?"
                : beforeFragment.endsWith("?") || beforeFragment.endsWith("&") ? "" : "&";
        return beforeFragment + separator + name + (value == null ? "" : "=" + value) + fragment;
    }

    /**
     * lang が対応言語の言語コードなら ?lang= を足す。画面の言語のまま戻す転送や、言語つきの正規URLに使う。
     * 対応外の値・null なら url のまま(Cookie・Accept-Languageの言語で出る)。
     */
    public static String withLanguage(String url, String lang) {
        return SupportedLanguages.fromParameter(lang)
                .map(locale -> withParam(url, WebConstants.LANGUAGE_PARAM, locale.getLanguage()))
                .orElse(url);
    }

    /** 「?」と「#」より前のパス。 */
    static String path(String url) {
        int end = url.length();
        for (char mark : new char[] {'?', '#'}) {
            int index = url.indexOf(mark);
            if (index >= 0 && index < end) {
                end = index;
            }
        }
        return url.substring(0, end);
    }

    /** 「?」から「#」までのクエリ。無ければ空。 */
    static String query(String url) {
        int hash = url.indexOf('#');
        String beforeFragment = hash < 0 ? url : url.substring(0, hash);
        int question = beforeFragment.indexOf('?');
        return question < 0 ? "" : beforeFragment.substring(question + 1);
    }

    /** クエリのパラメータの名前(値の無い ?favoriteLimit も名前として数える)。 */
    static Stream<String> paramNames(String query) {
        return params(query).map(param -> param.split("=", 2)[0]);
    }

    /** 名前が excluded に入るパラメータを除いたクエリ。残らなければ空。 */
    static String queryWithout(String query, Set<String> excluded) {
        return params(query)
                .filter(param -> !excluded.contains(param.split("=", 2)[0]))
                .collect(Collectors.joining("&"));
    }

    private static Stream<String> params(String query) {
        return query == null ? Stream.empty() : Arrays.stream(query.split("&")).filter(param -> !param.isEmpty());
    }
}
