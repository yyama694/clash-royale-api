#!/bin/bash
# 訪問ごとの流れの集計の本体(VMで動く。読むだけ)。手元からは flow-check.sh で呼ぶ(週1回。2026-12-22から。PV向上72b)。
# VMのビーコンの記録を送信元ごとに時刻順に並べ、30分以上あいたら別の訪問として、着地した画面・ページ数・次に移った画面を数える。
# 後半は同じ期間のアクセスログから、AIの回答のリンクから来たページと、「これは自分」・お気に入りの操作、残していた画面がそのまま出た表示を数える。
# 一時ファイルは終わったら消す。引数: 開始日・終了日(UTCの日付)・除外するIP・same-view.awk・kept-view.awk・suspect.awkのそれぞれbase64。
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
done > "$W/raw.log"
# 同じ人が同じ画面を10秒未満でもう一度表示した分は1回と数える(2026-12-27から)。
printf '%s' "$4" | base64 -d > "$W/same-view.awk"
awk -F'"' -v dropped="$W/repeat.log" -f "$W/same-view.awk" "$W/raw.log" > "$W/b.log"
echo "対象のビーコンの記録: $FROM 〜 $TO (UTC) / $(wc -l < "$W/b.log")行(ほかに、10秒未満でもう一度表示した同じ画面 $(wc -l < "$W/repeat.log")行は1回と数えて外した。$(awk -F'"' '{ k = ($6 ~ /iPhone|iPad/) ? "iPhone" : ($6 ~ /Android/) ? "Android" : "PC"; c[k]++ } END { printf "iPhone %d・Android %d・PC %d", c["iPhone"], c["Android"], c["PC"] }' "$W/repeat.log"))"

awk '{print $1}' "$W/b.log" | sort -u > "$W/ips.txt"
# 回線の事業者の表は check-access.sh が7日ごとに取り直している。無ければ事業者での除外をせずに続ける。
if [ ! -s "$ASN_DB" ]; then
    echo "(回線の事業者の表 $ASN_DB が無いので、ホスティングの回線を除いていない。先に check-access.sh を流すとできる)"
    : > "$ASN_DB.empty"; ASN_DB="$ASN_DB.empty"
fi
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
write_events() {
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
}
write_events

# 期間より後に書かれたログのファイルを読み、行の日付(UTC)で期間に絞る。人でない疑いの見分けのほか、後半の、AIの回答のリンクから来たページ、
# 「これは自分」・お気に入りの操作、人とみた送信元の画面の取得もここから数える。
mapfile -t LF < <(sudo find /var/log/httpd -maxdepth 1 -name 'access_log*' -newermt "$FROM" | sort)
AIRE='"https?://([a-z0-9-]+\.)*(chatgpt\.com|perplexity\.ai|gemini\.google\.com|copilot\.microsoft\.com|claude\.ai)[^"]*"|utm_source=chatgpt'
HUMAN_IPS=$(cut -f1 "$W/ev.tsv" | sort -u | sed 's/\./\\./g' | paste -sd '|' -)
for f in "${LF[@]}"; do sudo zcat -f "$f" | grep -a -E "$AIRE|\"POST /(me|favorites)/|^(${HUMAN_IPS:-none}) " || true; done \
    | awk -v from="$FROM" -v to="$TO" '
    BEGIN { split("Jan Feb Mar Apr May Jun Jul Aug Sep Oct Nov Dec", m, " "); for (i = 1; i <= 12; i++) mon[m[i]] = sprintf("%02d", i) }
    match($0, /\[([0-9]{2})\/([A-Za-z]{3})\/([0-9]{4}):/, d) { k = d[3] "-" mon[d[2]] "-" d[1]; if (k >= from && k <= to) print }' > "$W/acc.log"

# 人でない疑いのある送信元を、日本時間の日ごとに外す(2026-12-31から。条件はsuspect.awk。check-access.shの「?」と同じ)。
printf '%s' "$6" | base64 -d > "$W/suspect.awk"
cut -f1 "$W/ev.tsv" | sort -u | awk -F'\t' 'FILENAME == ARGV[1] { carrier[$1] = $2; next } { print $1 "\t" carrier[$1] }' "$W/asn.txt" - > "$W/candidates.txt"
awk -F'"' -f "$W/suspect.awk" "$W/candidates.txt" "$W/acc.log" "$W/b.log" | sort > "$W/suspects.tsv"
awk -v dropped="$W/b-suspect.log" '
BEGIN { split("Jan Feb Mar Apr May Jun Jul Aug Sep Oct Nov Dec", m, " "); for (i = 1; i <= 12; i++) mon[m[i]] = i; printf "" > dropped }
FILENAME == ARGV[1] { suspect[$1, $2]; next }
{
    split(substr($4, 2), d, /[\/:]/);
    day = strftime("%Y-%m-%d", mktime(d[3] " " mon[d[2]] " " d[1] " " d[4] " " d[5] " " d[6]) + 9 * 3600);
    if ((day, $1) in suspect) print > dropped; else print;
}' "$W/suspects.tsv" "$W/b.log" > "$W/b-kept.log"
mv "$W/b-kept.log" "$W/b.log"
write_events
echo "人でない疑いとして外した表示: $(wc -l < "$W/b-suspect.log")件 / $(cut -f2 "$W/suspects.tsv" | sort -u | wc -l) IP(理由ごとの、日と送信元の組: $(cut -f3 "$W/suspects.tsv" | sort | uniq -c | awk '{printf "%s%s %d", (NR > 1 ? "、" : ""), $2, $1}'))"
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
    if (p == "/season") return "シーズン日程";
    if (p == "/trophies") return "トロフィーの分布";
    if (p == "/player-count") return "クラロワの人口";
    if (p == "/player/search") return "名前検索結果";
    if (p ~ /^\/player\/[^\/]+\/battles\/[^\/]+$/) return "対戦詳細";
    if (p ~ /^\/player\/[^\/]+\/compare\/[^\/]+$/) return "見比べる";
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
    if (SC[n] == "見比べる" && !(ip in cmp)) { cmp[ip]; CI++ }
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
    # PV向上74・75の予想(TODO.md)と比べる数字。74は対戦相手の印で、プレイヤーからプレイヤーへ移る割合が上がるはず。
    # 75は「これは自分」で再訪が増えるはず。どちらも12/22のデプロイの前は、11/24〜12/21で33%・23%(同じ画面の10秒未満の繰り返しを1回と数えた値)。
    printf "\n-- 効果を見る数字 --\n";
    printf "  プレイヤー情報画面の表示 %d のうち、次に別のプレイヤーを開いた %d(%.1f%%。PV向上74)\n", vw["プレイヤー"], tr["プレイヤー → プレイヤー"], vw["プレイヤー"] ? tr["プレイヤー → プレイヤー"] * 100 / vw["プレイヤー"] : 0;
    printf "  訪問 %d のうち、再訪の印のある訪問 %d(%.1f%%。PV向上75)\n", S, sg["再訪の印あり"], sg["再訪の印あり"] * 100 / S;
    printf "  2人を見比べる画面の表示 %d / %d IP(PV向上91)\n", vw["見比べる"], CI;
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
echo "== また来た人が、プレイヤー情報画面の中のリンクで次へ進んだ回数(PV向上92) =="
# 表示の順ではなく、リンク元(Referer)で数える。常連は、いつも見る人をタブやブックマークで次々に開くため。
# 検索欄・「クランの仲間」・「最近見たもの」で移った分(navの付いた表示と、タグ検索からの転送)は除く。
awk -F'"' '
BEGIN { split("Jan Feb Mar Apr May Jun Jul Aug Sep Oct Nov Dec", m, " "); for (i = 1; i <= 12; i++) mon[m[i]] = i }
function day(t) { return strftime("%Y-%m-%d", t + 9 * 3600) }
FILENAME == ARGV[1] {
    split($0, e, "\t");
    if (e[5] == 1) { back[e[1], day(e[2])]; if (e[3] ~ /^\/player\/[^\/]+$/ && e[3] != "/player/search") views++ }
    if (e[8] != "-") for (i = -1; i <= 1; i++) labeled[e[1], e[3], int(e[2] / 60) + i];
    next
}
{
    split($1, a, " "); split($2, r, " "); split($3, st, " ");
    if (r[1] != "GET") next;
    split(substr(a[4], 2), d, /[\/:]/); t = mktime(d[3] " " mon[d[2]] " " d[1] " " d[4] " " d[5] " " d[6]);
    to = r[2]; sub(/\?.*/, "", to);
    if (to == "/player/search" && st[1] == 302) tagSearch[a[1]] = t;
    if (st[1] != 200 || $4 !~ /^https?:\/\/[^\/]+\/player\/[^\/]+$/) next;
    from = $4; sub(/^https?:\/\/[^\/]+/, "", from); sub(/\?.*/, "", from);
    if (from == "/player/search") next;
    if (index(to, from "/battles/") == 1) kind = "battle";
    else if (to ~ /^\/player\/[^\/]+$/ && to != from && to != "/player/search") kind = "player";
    else next;
    if (!((a[1], day(t)) in back) || (a[1], to, int(t / 60)) in labeled) next;
    if (a[1] in tagSearch && t >= tagSearch[a[1]] && t - tagSearch[a[1]] <= 3) next;
    if ((a[1], to) in last && t - last[a[1], to] <= 60) next;
    last[a[1], to] = t; n[kind]++;
}
END {
    tot = n["battle"] + n["player"];
    printf "  表示 %d のうち %d(%.1f%%)。対戦詳細へ %d・対戦相手などのプレイヤーへ %d\n", views, tot, views ? tot * 100 / views : 0, n["battle"], n["player"];
}' "$W/ev.tsv" "$W/acc.log"

echo
echo "== AIの回答のリンクから来たページ($FROM 〜 $TO のアクセスログ。GETの画面だけ) =="
# 着地だけを数える。サイト内の移動(Refererが自分のページ。着地のURLのutm_sourceがRefererに残る)・マニフェストなどの取得・ボットは除く。
# PCは確かめのページの後に同じURLを読み直すので、件数ではなく、日本時間の日ごとの送信元(延べ)で数える。
{ grep -a -E "$AIRE" "$W/acc.log" || true; } | awk -F'"' -v bot="$BOT_REGEX" '
BEGIN { lbot = tolower(bot) }
{
    split($1, a, " "); split($2, r, " ");
    if (r[1] != "GET" || r[2] ~ /^\/(css|js|images|favicon|beacon|human-check|manifest|apple-touch)/) next;
    if (tolower($6) ~ lbot) next;
    ref = $4;
    if (ref ~ /^https?:\/\/(princess-tower|clashroyale-api)\.duckdns\.org/) next;
    if (ref ~ /chatgpt\.com/ || r[2] ~ /utm_source=chatgpt/) k = "ChatGPT";
    else if (ref ~ /perplexity\.ai/) k = "Perplexity"; else if (ref ~ /gemini\.google/) k = "Gemini";
    else if (ref ~ /copilot\.microsoft/) k = "Copilot"; else if (ref ~ /claude\.ai/) k = "Claude"; else next;
    t = a[4]; sub(/^\[/, "", t);
    path = r[2]; sub(/[?&]utm_source=[^&]*/, "", path);
    printf "%s\t%s\t%s\t%s\t%s\n", substr(t, 1, 17), a[1], path, k, ($6 ~ /iPhone|iPad|Android/) ? "スマホ" : "PC";
}' > "$W/ai.tsv"
cut -f2 "$W/ai.tsv" | sort -u > "$W/aiips.txt"
awk -F'\t' '
function num(ip,   o) { if (split(ip, o, ".") != 4) return -1; return ((o[1] * 256 + o[2]) * 256 + o[3]) * 256 + o[4] }
FNR == NR { if ($3 == 0) next; n++; lo[n] = num($1); hi[n] = num($2); as[n] = $3; desc[n] = $5; next }
{ x = num($1); r = "-"; if (x >= 0) { a = 1; b = n; while (a <= b) { m = int((a + b) / 2); if (lo[m] <= x) { if (x <= hi[m]) { r = "AS" as[m] " " desc[m]; break } a = m + 1 } else b = m - 1 } } printf "%s\t%s\n", $1, r }' "$ASN_DB" "$W/aiips.txt" > "$W/aiasn.txt"
{ grep -iP "\t.*($HOSTING_ASN_REGEX)" "$W/aiasn.txt" | cut -f1 || true; } > "$W/aihost.txt"
# 日別の記録(daily.csvのai)はビーコンまで届いた人だけを数えるので、ここの数より少し少ない。
awk -F'\t' '
BEGIN { split("Jan Feb Mar Apr May Jun Jul Aug Sep Oct Nov Dec", m, " "); for (i = 1; i <= 12; i++) mon[m[i]] = i }
FILENAME == ARGV[1] { host[$1]; next }
FILENAME == ARGV[2] { asn[$1] = $2; next }
{
    split($1, tt, /[\/:]/); d = strftime("%Y-%m-%d", mktime(tt[3] " " mon[tt[2]] " " tt[1] " " tt[4] " " tt[5] " 0", 1) + 9 * 3600, 1);
    if ($2 in host) { hd[d, $2]; next }
    if (!((d, $2) in v)) { v[d, $2]; days[d]++; tot++; kind[$4]++; dev[$5]++ }
    lp = $3; sub(/\?.*/, "", lp); gsub(/^\/player\/[^\/]+\/battles\/.*/, "/player/{tag}/battles/…", lp); sub(/^\/player\/[^\/]+$/, "/player/{tag}", lp);
    sub(/^\/clan\/[^\/]+$/, "/clan/{tag}", lp); sub(/^\/card\/[^\/]+$/, "/card/{id}", lp);
    if (!(($2, $3) in seen)) { seen[$2, $3]; land[lp]++; if (shown++ < 40) { split($2, o, "."); det = det sprintf("  %s %s.%s.x.x %s %s %s [%s]\n", $1, o[1], o[2], $4, $5, $3, asn[$2]) } }
}
END {
    nh = 0; for (x in hd) nh++;
    printf "AIの回答のリンクから来た送信元(日本時間の日ごとの延べ): %d(ホスティングの回線を除く。除いた分 %d)\n", tot, nh;
    printf "  日ごと:"; n = asorti(days, ds); for (i = 1; i <= n; i++) printf " %s=%d", ds[i], days[ds[i]]; print "";
    printf "  AIの種類:"; for (k in kind) printf " %s=%d", k, kind[k]; print "";
    printf "  端末:"; for (k in dev) printf " %s=%d", k, dev[k]; print "";
    print "-- 着地の画面の種類別(送信元とURLの組) --";
    for (k in land) printf "%6d\t%s\n", land[k], k | "sort -rn"; close("sort -rn");
    printf "-- 明細(時刻はUTC。IPは/16まで。先頭の%d件) --\n", (shown < 40 ? shown : 40);
    printf "%s", det;
}' "$W/aihost.txt" "$W/aiasn.txt" "$W/ai.tsv"

echo
echo "== 「これは自分」・お気に入りの操作($FROM 〜 $TO のアクセスログ。POST。ボットのUAを除く。件数 / IP数。PV向上75) =="
# /me/{タグ} は「これは自分」の登録、/me/{タグ}/remove は外す、/favorites/… はお気に入りの追加・外す。12/22のデプロイの前は「これは自分」の操作が1日約1.3件。
# 1件も無いとgrepが1を返し、set -eでここから先が出ないまま終わるので、|| true を付ける(上のAIの節も同じ)。
{ grep -a -E '"POST /(me|favorites)/' "$W/acc.log" || true; } | awk -F'"' -v bot="$BOT_REGEX" -v days="$(( ( $(date -u -d "$TO" +%s) - $(date -u -d "$FROM" +%s) ) / 86400 + 1 ))" '
BEGIN { lbot = tolower(bot) }
{
    if (tolower($6) ~ lbot) next;
    split($2, r, " "); k = r[2]; sub(/\?.*/, "", k); split($1, a, " "); split($3, sb, " ");
    # 成功は、画面からのfetchなら200、JSが動かないときのフォーム送信なら303(本人のページへ移す)。
    ok = (sb[1] == "200" || sb[1] == "303");
    if (k ~ /^\/me\/[^\/]+\/remove$/) { k = "これは自分を外す"; if (ok) rm++ }
    else if (k ~ /^\/me\//) { k = "これは自分の登録"; if (ok) set++ }
    else { split(k, s, "/"); k = "お気に入り(/favorites/" s[3] "/…)" }
    k = k " " sb[1]; n[k]++; tot++; if (!((k, a[1]) in u)) { u[k, a[1]]; ip[k]++ }
}
END {
    if (!tot) { print "  (なし)"; exit }
    for (k in n) printf "  %s\t%d件 / %d IP\n", k, n[k], ip[k] | "sort"; close("sort");
    printf "  「これは自分」の操作(成功。登録と外すの合計): %d件、1日あたり %.1f件(%d日)。うち登録 %d件\n", set + rm, (set + rm) / days, days, set;
}'

echo
echo "== 残していた画面がそのまま出た表示($FROM 〜 $TO。端末: 表示 / うちサーバーに取りに来なかった表示) =="
cut -f1 "$W/ev.tsv" | sort -u > "$W/human.txt"
printf '%s' "$5" | base64 -d > "$W/kept-view.awk"
grep -viE "$BOT_REGEX" "$W/b.log" > "$W/b-human.log" || true
awk -F'"' -f "$W/kept-view.awk" "$W/human.txt" "$W/acc.log" "$W/b-human.log"
