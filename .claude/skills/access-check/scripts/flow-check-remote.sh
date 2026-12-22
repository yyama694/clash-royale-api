#!/bin/bash
# 読むだけの集計(PV向上の提案の裏付け)。VMのビーコンの記録を送信元ごとに時刻順に並べ、
# 30分以上あいたら別の訪問として、着地した画面・ページ数・次に移った画面を数える。
# 一時ファイルは終わったら消す。引数: 開始日・終了日(UTCの日付)・除外するIPのbase64。
set -euo pipefail
export LC_ALL=C TZ=UTC
renice -n 19 -p $$ > /dev/null
ionice -c 2 -n 7 -p $$ 2> /dev/null || true

FROM="$1"; TO="$2"; NOISE=$(printf '%s' "$3" | base64 -d)
BD=/var/log/clash-royale-api/beacons
ASN_DB=/tmp/access-check-ip2asn-v4.tsv
W=$(mktemp -d)
trap 'rm -rf "$W"' EXIT

BOT_REGEX='GPTBot|ClaudeBot|Googlebot|GoogleOther|Google-Extended|bingbot|YandexBot|Baiduspider|DuckDuckBot|facebookexternalhit|Applebot|PetalBot|MJ12bot|AhrefsBot|SemrushBot|DotBot|SeznamBot|Bytespider|CCBot|meta-externalagent|curl/|python-requests|Go-http-client|l9scan|masscan|libredtail|Zgrab|libwww-perl|Wget/|okhttp|Scrapy|[Bb]ot[/ .]|/bot|[Ss]pider|[Cc]rawl'
HOSTING_ASN_REGEX='\bAS15169 |amazon|google-cloud|microsoft|azure|\bovh\b|hetzner|digitalocean|linode|vultr|choopa|contabo|m247|datacamp|cdn77|hostroyale|hostkey|leaseweb|alibaba|aliyun|tencent|hwclouds|huawei cloud|oracle|scaleway|online s\.a\.s|ionos|hostinger|hostwinds|colocrossing|psychz|quadranet|zenlayer|g-core|gcore|selectel|timeweb|vdsina|aeza|kamatera|ucloud|bj-guanghuan|nwcd|worldstream|nforce|cloudzy|hosting|\bservers?\b|\bvps\b|data ?cent(er|re)'
STALE_UA='Chrome/103\.0\.0\.0 Safari'

# 記録のフォルダはrootしか読めないので、既存のaccess-checkと同じくsudoで探して読む(読むだけ)。
mapfile -t BF < <(sudo find "$BD" -maxdepth 1 -name 'beacon-*.log' | sort)
for f in "${BF[@]}"; do
    d=${f##*/beacon-}; d=${d%.log}
    if [[ ! "$d" < "$FROM" && ! "$d" > "$TO" ]]; then sudo cat "$f"; fi
done > "$W/b.log"
echo "対象のビーコンの記録: $FROM 〜 $TO (UTC) / $(wc -l < "$W/b.log")行"

awk '{print $1}' "$W/b.log" | sort -u > "$W/ips.txt"
awk -F'\t' '
function num(ip,   o) { if (split(ip, o, ".") != 4) return -1; return ((o[1] * 256 + o[2]) * 256 + o[3]) * 256 + o[4] }
FNR == NR { if ($3 == 0) next; n++; lo[n] = num($1); hi[n] = num($2); as[n] = $3; desc[n] = $5; next }
{
    x = num($1); r = "-";
    if (x >= 0) {
        a = 1; b = n;
        while (a <= b) { m = int((a + b) / 2); if (lo[m] <= x) { if (x <= hi[m]) { r = "AS" as[m] " " desc[m]; break } a = m + 1 } else b = m - 1 }
    }
    printf "%s\t%s\n", $1, r;
}' "$ASN_DB" "$W/ips.txt" > "$W/asn.txt"
grep -iP "\t.*($HOSTING_ASN_REGEX)" "$W/asn.txt" | cut -f1 | sort -u > "$W/host.txt" || true
grep -E "$STALE_UA" "$W/b.log" | awk '{print $1}' | sort -u > "$W/stale.txt" || true
printf '%s\n' "$NOISE" | tr '|' '\n' > "$W/noise.txt"
cat "$W/host.txt" "$W/stale.txt" "$W/noise.txt" | sort -u > "$W/excl.txt"
echo "送信元: $(wc -l < "$W/ips.txt") IP、うち除外(ホスティング事業者・古いUA・本人など): $(wc -l < "$W/excl.txt") IP"

# 1行 = 1表示: IP, 時刻(epoch), パス, from, 再訪の印, 端末, ページのlang, nav
awk -F'"' -v bot="$BOT_REGEX" '
BEGIN { bot = tolower(bot); split("Jan Feb Mar Apr May Jun Jul Aug Sep Oct Nov Dec", m, " "); for (i = 1; i <= 12; i++) mon[m[i]] = i }
FILENAME == ARGV[1] { ex[$1]; next }
{
    split($1, a, " "); ip = a[1]; if (ip in ex) next;
    ua = $6; if (tolower(ua) ~ bot) next;
    split($2, r, " "); url = r[2];
    if (url ~ /[?&]e=/) next;
    t = a[4]; sub(/^\[/, "", t); split(t, tt, /[\/:]/);
    ep = mktime(tt[3] " " mon[tt[2]] " " tt[1] " " tt[4] " " tt[5] " " tt[6]);
    p = ""; if (match(url, /[?&]p=[^&]*/)) p = substr(url, RSTART + 3, RLENGTH - 3); gsub(/%2[Ff]/, "/", p);
    fr = ""; if (match(url, /[?&]from=[^&]*/)) fr = substr(url, RSTART + 6, RLENGTH - 6);
    nv = ""; if (match(url, /[?&]nav=[^&]*/)) nv = substr(url, RSTART + 5, RLENGTH - 5);
    rv = (url ~ /[?&]r=1/) ? 1 : 0;
    ref = $4; lang = "-"; if (match(ref, /[?&]lang=[a-z][a-z]/)) lang = substr(ref, RSTART + 6, 2);
    dev = (ua ~ /iPhone|iPad|Android/) ? "スマホ" : "PC";
    if (p == "") next;
    printf "%s\t%d\t%s\t%s\t%d\t%s\t%s\t%s\n", ip, ep, p, (fr == "" ? "-" : fr), rv, dev, lang, (nv == "" ? "-" : nv);
}' "$W/excl.txt" "$W/b.log" | sort -t "$(printf '\t')" -k1,1 -k2,2n > "$W/ev.tsv"
echo "人のブラウザとみた表示: $(wc -l < "$W/ev.tsv")件 / $(cut -f1 "$W/ev.tsv" | sort -u | wc -l) IP"
echo

awk -F'\t' '
function screen(p) {
    if (p == "/") return "トップ";
    if (p == "/ranking/players") return "個人ランキング";
    if (p == "/ranking/players/movements") return "ランキングの動き";
    if (p ~ /^\/ranking\/players\/movements\/[^\/]+$/) return "日ごとの動き";
    if (p == "/ranking/players/seasons") return "シーズン一覧";
    if (p ~ /^\/ranking\/players\/seasons\/[^\/]+$/) return "シーズン最終順位";
    if (p == "/ranking") return "クランランキング";
    if (p == "/player/search") return "名前検索結果";
    if (p ~ /^\/player\/[^\/]+\/battles\/[^\/]+$/) return "対戦詳細";
    if (p ~ /^\/player\/[^\/]+$/) return "プレイヤー";
    if (p == "/clan/search") return "クラン名検索結果";
    if (p ~ /^\/clan\/[^\/]+$/) return "クラン";
    if (p == "/cards") return "カード一覧";
    if (p ~ /^\/card\/[^\/]+$/) return "カード詳細";
    if (p == "/decks") return "トップのデッキ";
    if (p == "/decks/popular") return "人気のデッキ";
    if (p == "/decks/win-rates") return "デッキの勝率";
    if (p == "/pros") return "プロ";
    if (p == "/balance") return "調整一覧";
    if (p ~ /^\/balance\/[^\/]+$/) return "調整ごと";
    if (p == "/favorites") return "お気に入り";
    if (p == "/about") return "about";
    if (p == "/privacy") return "privacy";
    if (p == "/quiz") return "クイズ";
    return "その他";
}
function closeSession(   i, seg, nxt, k, dp, np, hs, ds) {
    if (n == 0) return;
    S++; PV += n;
    b = (n == 1) ? "1" : (n == 2) ? "2" : (n <= 5) ? "3-5" : (n <= 10) ? "6-10" : "11+";
    lenb[b]++; lenbpv[b] += n;
    land[ls]++; landpv[ls] += n; if (n == 1) landb[ls]++;
    seg = (fr1 ~ /^x/) ? "Xのリンク" : (fr1 != "-") ? "その他のfrom" : (rv1) ? "再訪の印あり" : "印なし(検索・AI・直接など)";
    sg[seg]++; sgpv[seg] += n; if (n == 1) sgb[seg]++;
    if (seg ~ /^印なし/) { nl[ls]++; nlpv[ls] += n; if (n == 1) nlb[ls]++; }
    dv[d1]++; dvpv[d1] += n; if (n == 1) dvb[d1]++;
    lg[(lang1 == "-") ? "langなし" : "lang=" lang1]++;
    if (n >= 2) { nxt = (P[2] == P[1]) ? "(同じページをもう一度)" : SC[2]; ln[ls SUBSEP nxt]++; }
    for (i = 1; i < n; i++) {
        k = SC[i] " → " ((P[i + 1] == P[i]) ? "(同じページ)" : SC[i + 1]); tr[k]++;
        g = T[i + 1] - T[i]; gapn[SC[i]]++; gap[SC[i], gapn[SC[i]]] = g;
    }
    for (i = 1; i <= n; i++) vw[SC[i]]++;
    ex[SC[n]]++;
    delete seenp; dp = 0; np = 0; hs = 0;
    for (i = 1; i <= n; i++) {
        if (SC[i] == "プレイヤー") { np++; if (!(P[i] in seenp)) { seenp[P[i]]; dp++ } }
        if (SC[i] == "名前検索結果") hs = 1;
    }
    if (np > 0) {
        PS++; PSv += np; PSd += dp; if (hs) PSs++;
        ds = (dp == 1) ? "1人" : (dp == 2) ? "2人" : (dp <= 5) ? "3-5人" : "6人以上"; pdist[ds]++;
    }
}
{
    ip = $1; ep = $2; p = $3;
    if (ip != pip || ep - pep > 1800) {
        closeSession(); n = 0; ls = screen(p); fr1 = $4; rv1 = $5; d1 = $6; lang1 = $7;
    }
    n++; P[n] = p; SC[n] = screen(p); T[n] = ep;
    ippv[ip]++; day = strftime("%Y-%m-%d", ep + 9 * 3600); if (!((ip, day) in ipd)) { ipd[ip, day]; ipdays[ip]++ }
    dayip[day, ip]; daypv[day]++;
    pip = ip; pep = ep;
}
END {
    closeSession();
    if (S == 0) { print "表示が0件"; exit }
    printf "== 全体 ==\n訪問(30分以上あいたら別): %d / 表示: %d / 1訪問あたり %.2fページ\n", S, PV, PV / S;
    print "-- 訪問のページ数(訪問数 / その訪問の表示の合計) --";
    split("1 2 3-5 6-10 11+", bs, " "); for (i = 1; i <= 5; i++) printf "  %-5s %5d訪問 (%4.1f%%)  表示%5d (%4.1f%%)\n", bs[i], lenb[bs[i]], lenb[bs[i]] * 100 / S, lenbpv[bs[i]], lenbpv[bs[i]] * 100 / PV;
    print "\n-- 入口の種類(最初の表示の印) : 訪問 / 1ページで帰った割合 / 1訪問あたりのページ --";
    for (k in sg) printf "  %-26s %5d  %5.1f%%  %.2f\n", k, sg[k], sgb[k] * 100 / sg[k], sgpv[k] / sg[k];
    print "\n-- 端末 : 訪問 / 1ページで帰った割合 / 1訪問あたりのページ --";
    for (k in dv) printf "  %-6s %5d  %5.1f%%  %.2f\n", k, dv[k], dvb[k] * 100 / dv[k], dvpv[k] / dv[k];
    print "\n-- 着地した画面(全部) : 訪問 / 1ページで帰った割合 / 1訪問あたりのページ / その訪問の表示の合計 --";
    for (k in land) printf "%6d\t%s\t%5.1f%%\t%.2f\t%d\n", land[k], k, landb[k] * 100 / land[k], landpv[k] / land[k], landpv[k] | "sort -rn";
    close("sort -rn");
    print "\n-- 着地した画面(印なし=検索・AI・直接などの新しい訪問だけ) : 訪問 / 1ページで帰った割合 / 1訪問あたりのページ --";
    for (k in nl) printf "%6d\t%s\t%5.1f%%\t%.2f\n", nl[k], k, nlb[k] * 100 / nl[k], nlpv[k] / nl[k] | "sort -rn";
    close("sort -rn");
    print "\n-- 着地の次に開いた画面(着地 → 次。2ページ以上の訪問) --";
    for (k in ln) { split(k, kk, SUBSEP); printf "%6d\t%s → %s\n", ln[k], kk[1], kk[2] | "sort -rn | head -40" }
    close("sort -rn | head -40");
    print "\n-- 画面から画面への移動(上位45。同じパスの再表示は「(同じページ)」) --";
    for (k in tr) printf "%6d\t%s\n", tr[k], k | "sort -rn | head -45";
    close("sort -rn | head -45");
    print "\n-- 画面ごとの離脱(その画面が訪問の最後だった割合) : 表示 / 最後になった回数 / 離脱率 / 次の表示までの秒数の中央値 --";
    for (k in vw) {
        m = gapn[k]; med = "-";
        if (m > 0) { delete arr; for (i = 1; i <= m; i++) arr[i] = gap[k, i]; asort(arr); med = arr[int((m + 1) / 2)] "秒" }
        printf "%6d\t%s\t%d\t%5.1f%%\t%s\n", vw[k], k, ex[k], ex[k] * 100 / vw[k], med | "sort -rn";
    }
    close("sort -rn");
    printf "\n-- プレイヤー情報画面を含む訪問: %d (うち名前検索を使った %d) / プレイヤー情報の表示 %d / 訪問ごとの別のプレイヤーの数の合計 %d --\n", PS, PSs, PSv, PSd;
    for (k in pdist) printf "  %-8s %5d訪問\n", k, pdist[k];
    print "\n-- 着地のURLのlang --";
    for (k in lg) printf "%6d\t%s\n", lg[k], k | "sort -rn | head -12";
    close("sort -rn | head -12");
    for (ip in ipdays) { NI++; if (ipdays[ip] >= 2) { MI++; MPV += ippv[ip] } ; if (ipdays[ip] >= 5) { M5++; M5PV += ippv[ip] }; TPV += ippv[ip] }
    printf "\n-- 送信元IPの来た日数(日本時間): %d IP、うち2日以上 %d IP(表示の%.1f%%)、5日以上 %d IP(表示の%.1f%%) --\n", NI, MI, MPV * 100 / TPV, M5, M5PV * 100 / TPV;
    print "\n-- 日ごと(日本時間): IP / 表示 --";
    for (k in daypv) { cnt = 0; for (x in dayip) { split(x, xx, SUBSEP); if (xx[1] == k) cnt++ } printf "%s\t%d\t%d\n", k, cnt, daypv[k] | "sort" }
    close("sort");
}' "$W/ev.tsv"

echo
echo "== AIの回答のリンクから来たページ(直近8日のアクセスログ。GETの画面だけ) =="
mapfile -t LF < <(sudo find /var/log/httpd -maxdepth 1 -name 'access_log*' -newermt "-8 days" | sort)
[ "${#LF[@]}" -gt 0 ] && sudo ls -la "${LF[@]}" | awk '{print $5, $9}'
AIRE='"https?://([a-z0-9-]+\.)*(chatgpt\.com|perplexity\.ai|gemini\.google\.com|copilot\.microsoft\.com|claude\.ai)[^"]*"|utm_source=chatgpt'
for f in "${LF[@]}"; do
    case "$f" in
        *.gz) sudo zcat "$f" | grep -a -E "$AIRE" || true ;;
        *)    sudo grep -a -E "$AIRE" "$f" || true ;;
    esac
done | awk -F'"' '{
    split($1, a, " "); split($2, r, " ");
    if (r[1] != "GET" || r[2] ~ /^\/(css|js|images|favicon|beacon|human-check)/) next;
    ref = $4; sub(/^https?:\/\//, "", ref); sub(/\/.*/, "", ref); if (r[2] ~ /utm_source=chatgpt/ && ref !~ /chatgpt/) ref = ref "(utm=chatgpt)";
    t = a[4]; sub(/^\[/, "", t);
    path = r[2]; sub(/[?&]utm_source=[^&]*/, "", path);
    printf "%s\t%s\t%s\t%s\t%s\n", substr(t, 1, 17), a[1], path, ref, ($6 ~ /iPhone|iPad|Android/) ? "スマホ" : "PC";
}' > "$W/ai.tsv"
cut -f2 "$W/ai.tsv" | sort -u > "$W/aiips.txt"
awk -F'\t' '
function num(ip,   o) { if (split(ip, o, ".") != 4) return -1; return ((o[1] * 256 + o[2]) * 256 + o[3]) * 256 + o[4] }
FNR == NR { if ($3 == 0) next; n++; lo[n] = num($1); hi[n] = num($2); as[n] = $3; desc[n] = $5; next }
{ x = num($1); r = "-"; if (x >= 0) { a = 1; b = n; while (a <= b) { m = int((a + b) / 2); if (lo[m] <= x) { if (x <= hi[m]) { r = "AS" as[m] " " desc[m]; break } a = m + 1 } else b = m - 1 } } printf "%s\t%s\n", $1, r }' "$ASN_DB" "$W/aiips.txt" > "$W/aiasn.txt"
echo "件数: $(wc -l < "$W/ai.tsv") / IP: $(wc -l < "$W/aiips.txt")"
echo "-- AIの種類別(IP数) --"
cut -f2,4 "$W/ai.tsv" | sed -E 's/\(utm=chatgpt\)//' | sort -u | cut -f2 | sort | uniq -c | sort -rn
echo "-- 着地の画面の種類別(件数) --"
cut -f3 "$W/ai.tsv" | sed -E 's#^/player/[^/?]+/battles/[^?]+#/player/{tag}/battles/{t}#; s#^/player/[^/?]+#/player/{tag}#; s#^/clan/[^/?]+#/clan/{tag}#; s#^/card/[^/?]+#/card/{id}#; s#\?.*##' | sort | uniq -c | sort -rn | head -20
echo "-- 明細(IPは/16まで。事業者・ホスティングなら*) --"
awk -F'\t' 'FILENAME == ARGV[1] { asn[$1] = $2; next } { split($2, o, "."); h = (tolower(asn[$2]) ~ /amazon|google|microsoft|azure|ovh|hetzner|digitalocean|linode|vultr|m247|datacamp|alibaba|tencent|oracle|hosting|server|vps|data ?cent/) ? "*" : " "; printf "%s %s %s.%s.x.x\t%s\t%s\t%s\t[%s]\n", h, $1, o[1], o[2], $3, $4, $5, asn[$2] }' "$W/aiasn.txt" "$W/ai.tsv" | head -80
