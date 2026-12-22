#!/bin/bash
# 読むだけの集計その3(直近9日のアクセスログ)。
# A: AIのエージェントが利用者の代わりに取りに来たページ / B: 外から来たPCの人が確かめ用のページで止まった数
# C: 名前検索の応答の大きさ(0件の見分け) / D: 「これは自分」・お気に入りの操作
set -euo pipefail
export LC_ALL=C TZ=UTC
renice -n 19 -p $$ > /dev/null
ionice -c 2 -n 7 -p $$ 2> /dev/null || true

NOISE=$(printf '%s' "$1" | base64 -d)
ASN_DB=/tmp/access-check-ip2asn-v4.tsv
W=$(mktemp -d)
trap 'rm -rf "$W"' EXIT

BOT_REGEX='GPTBot|ClaudeBot|Googlebot|GoogleOther|Google-Extended|bingbot|YandexBot|Baiduspider|DuckDuckBot|facebookexternalhit|Applebot|PetalBot|MJ12bot|AhrefsBot|SemrushBot|DotBot|SeznamBot|Bytespider|CCBot|meta-externalagent|curl/|python-requests|Go-http-client|l9scan|masscan|libredtail|Zgrab|libwww-perl|Wget/|okhttp|Scrapy|[Bb]ot[/ .]|/bot|[Ss]pider|[Cc]rawl|ChatGPT-User|Perplexity|Claude-|MistralAI|DuckAssist|OAI-SearchBot|princess-tower-|ranking-live/|Lightpanda|WebSiphon|ClashGegnerfenster'
HOSTING_ASN_REGEX='\bAS15169 |amazon|google-cloud|microsoft|azure|\bovh\b|hetzner|digitalocean|linode|vultr|choopa|contabo|m247|datacamp|cdn77|hostroyale|hostkey|leaseweb|alibaba|aliyun|tencent|hwclouds|huawei cloud|oracle|scaleway|online s\.a\.s|ionos|hostinger|hostwinds|colocrossing|psychz|quadranet|zenlayer|g-core|gcore|selectel|timeweb|vdsina|aeza|kamatera|ucloud|bj-guanghuan|nwcd|worldstream|nforce|cloudzy|hosting|\bservers?\b|\bvps\b|data ?cent(er|re)'

mapfile -t LF < <(sudo find /var/log/httpd -maxdepth 1 -name 'access_log*' -newermt "-9 days" | sort)
for f in "${LF[@]}"; do sudo zcat -f "$f"; done \
    | grep -a -E '"GET /(player|clan|decks)|"POST /(human-check|me/|favorites|beacon)|ChatGPT-User|OAI-SearchBot|Perplexity|Claude-User|Claude-SearchBot|MistralAI-User|DuckAssistBot' > "$W/sub.log" || true
echo "対象: ${#LF[@]}ファイル / 部分集合 $(wc -l < "$W/sub.log")行 / $(head -1 "$W/sub.log" | grep -oE '\[[^]]+\]') 〜 $(tail -1 "$W/sub.log" | grep -oE '\[[^]]+\]')"

echo; echo "== A: AIのエージェント(利用者の質問で取りに来る・AIの検索用) =="
awk -F'"' '
function kind(p,   t) {
    t = p; sub(/\?.*/, "", t);
    if (t == "/player/search") return "名前検索";
    if (t ~ /^\/player\/[^\/]+\/battles\//) return "対戦詳細";
    if (t ~ /^\/player\/[^\/]+$/) return "プレイヤー";
    if (t == "/clan/search") return "クラン名検索";
    if (t ~ /^\/clan\/[^\/]+$/) return "クラン";
    if (t ~ /^\/card\//) return "カード詳細";
    if (t == "/cards") return "カード一覧";
    if (t ~ /^\/decks/) return "デッキ";
    if (t == "/pros") return "プロ";
    if (t ~ /^\/ranking/) return "ランキング";
    if (t == "/") return "トップ";
    if (t ~ /robots|sitemap|llms/) return t;
    return "その他";
}
{
    ua = $6; f = "";
    if (ua ~ /ChatGPT-User/) f = "ChatGPT-User"; else if (ua ~ /OAI-SearchBot/) f = "OAI-SearchBot";
    else if (ua ~ /Perplexity-User/) f = "Perplexity-User"; else if (ua ~ /PerplexityBot/) f = "PerplexityBot";
    else if (ua ~ /Claude-User/) f = "Claude-User"; else if (ua ~ /Claude-SearchBot/) f = "Claude-SearchBot";
    else if (ua ~ /MistralAI-User/) f = "MistralAI-User"; else if (ua ~ /DuckAssistBot/) f = "DuckAssistBot";
    if (f == "") next;
    split($2, r, " "); p = r[2]; split($3, sb, " "); st = sb[1]; k = kind(p);
    match($1, /\[[0-9]+\/[A-Za-z]+/); d = substr($1, RSTART + 1, RLENGTH - 1);
    n[f]++; kk[f, k]++; ss[f, st]++; dd[f, d]++; fam[f];
    if (k == "名前検索") { q = p; sub(/.*[?&]q=/, "", q); sub(/&.*/, "", q); uq[f, q] = 1 }
    if (k == "プレイヤー" || k == "クラン") { t = p; sub(/\?.*/, "", t); up[f, t] = 1 }
}
END {
    for (f in fam) {
        printf "-- %s: %d件 --\n  種類:", f, n[f];
        for (x in kk) { split(x, a, SUBSEP); if (a[1] == f) printf " %s=%d", a[2], kk[x] } print "";
        printf "  応答:"; for (x in ss) { split(x, a, SUBSEP); if (a[1] == f) printf " %s=%d", a[2], ss[x] } print "";
        printf "  日別:"; for (x in dd) { split(x, a, SUBSEP); if (a[1] == f) printf " %s=%d", a[2], dd[x] } print "";
        c = 0; for (x in uq) { split(x, a, SUBSEP); if (a[1] == f) c++ } e = 0; for (x in up) { split(x, a, SUBSEP); if (a[1] == f) e++ }
        printf "  名前検索の別々の語: %d / 別々のプレイヤー・クランのページ: %d\n", c, e;
    }
}' "$W/sub.log"

echo; echo "== B: 外から来た人の最初の表示と、その後10分(/player・/clan・/decks。ボットのUA・ホスティング・既知のノイズを除く) =="
awk -F'"' -v bot="$BOT_REGEX" '
BEGIN { split("Jan Feb Mar Apr May Jun Jul Aug Sep Oct Nov Dec", m, " "); for (i = 1; i <= 12; i++) mon[m[i]] = i }
{
    split($2, r, " "); if (r[1] != "GET") next; p = r[2];
    if (p !~ /^\/(player|clan|decks)/) next;
    ua = $6; if (ua ~ bot) next;
    split($1, a, " "); ip = a[1]; if (ip in seen) next;
    ref = $4; src = "";
    if (p ~ /[?&]utm_source=/ || ref ~ /chatgpt\.com|perplexity\.ai|gemini\.google|copilot\.microsoft|claude\.ai/) src = "AI";
    else if (p ~ /[?&]from=x/ || ref ~ /^https?:\/\/(t\.co|x\.com|twitter\.com)/) src = "X";
    else if (ref ~ /^https?:\/\/([a-z0-9-]+\.)*(google|bing|duckduckgo|yahoo|yandex|naver|ecosia|brave|qwant|baidu|startpage|seznam)\./) src = "検索";
    else if (ref != "-" && ref != "" && ref !~ /princess-tower\.duckdns\.org|clashroyale-api\.duckdns\.org/) src = "ほかのサイト";
    if (src == "") next;
    seen[ip] = 1;
    t = a[4]; sub(/^\[/, "", t); split(t, tt, /[\/:]/);
    ep = mktime(tt[3] " " mon[tt[2]] " " tt[1] " " tt[4] " " tt[5] " " tt[6]);
    dev = (ua ~ /iPhone|iPad|Android/) ? "スマホ" : "PC";
    printf "%s\t%d\t%s\t%s\n", ip, ep, src, dev;
}' "$W/sub.log" > "$W/land.tsv"
cut -f1 "$W/land.tsv" | sort -u > "$W/land_ips.txt"
awk -F'\t' '
function num(ip,   o) { if (split(ip, o, ".") != 4) return -1; return ((o[1] * 256 + o[2]) * 256 + o[3]) * 256 + o[4] }
FNR == NR { if ($3 == 0) next; n++; lo[n] = num($1); hi[n] = num($2); as[n] = $3; desc[n] = $5; next }
{ x = num($1); r = "-"; if (x >= 0) { a = 1; b = n; while (a <= b) { m = int((a + b) / 2); if (lo[m] <= x) { if (x <= hi[m]) { r = "AS" as[m] " " desc[m]; break } a = m + 1 } else b = m - 1 } } printf "%s\t%s\n", $1, r }' "$ASN_DB" "$W/land_ips.txt" > "$W/land_asn.txt"
{ grep -iP "\t.*($HOSTING_ASN_REGEX)" "$W/land_asn.txt" | cut -f1 || true; printf '%s\n' "$NOISE" | tr '|' '\n'; } | sort -u > "$W/excl.txt"
awk -F'\t' 'FNR == NR { ex[$1]; next } !($1 in ex)' "$W/excl.txt" "$W/land.tsv" > "$W/land2.tsv"
echo "外から来た送信元: $(wc -l < "$W/land.tsv") IP、うちホスティング・ノイズを除いて $(wc -l < "$W/land2.tsv") IP"
awk -F'"' '
BEGIN { split("Jan Feb Mar Apr May Jun Jul Aug Sep Oct Nov Dec", m, " "); for (i = 1; i <= 12; i++) mon[m[i]] = i }
FILENAME == ARGV[1] { split($0, f, "\t"); t0[f[1]] = f[2]; src[f[1]] = f[3]; dev[f[1]] = f[4]; next }
{
    split($1, a, " "); ip = a[1]; if (!(ip in t0)) next;
    t = a[4]; sub(/^\[/, "", t); split(t, tt, /[\/:]/);
    ep = mktime(tt[3] " " mon[tt[2]] " " tt[1] " " tt[4] " " tt[5] " " tt[6]);
    if (ep < t0[ip] || ep > t0[ip] + 600) next;
    split($2, r, " "); p = r[2]; split($3, sb, " "); st = sb[1]; by = sb[2] + 0;
    if (r[1] == "GET" && p ~ /^\/(player|clan|decks)/) {
        if (st == "200") app[ip] = 1;
        else if (st == "403" && by >= 1000 && by < 1700) cmp[ip] = 1;
        else if (st == "403" && by >= 1700 && by < 2600) btn[ip] = 1;
        if (st == "403") sz[by < 1700 ? "計算" : "ボタン", int(by / 100) * 100]++;
    }
    if (r[1] == "POST" && p ~ /^\/human-check\/press/ && st == "204") pr[ip] = 1;
    else if (r[1] == "POST" && p ~ /^\/human-check/ && st == "204") sv[ip] = 1;
    if (r[1] == "POST" && p ~ /^\/beacon/) bc[ip] = 1;
}
END {
    for (ip in t0) {
        s = src[ip]; d = dev[ip];
        if (d == "スマホ") o = app[ip] ? (bc[ip] ? "1:画面が出てビーコンあり" : "2:画面が出たがビーコンなし") : "9:画面が出ていない(" (cmp[ip] ? "計算" : "") (btn[ip] ? "ボタン" : "") ")";
        else if (app[ip] && !cmp[ip] && !btn[ip]) o = bc[ip] ? "1:通行証があり画面が出た(ビーコンあり)" : "2:通行証があり画面が出た(ビーコンなし)";
        else if (pr[ip]) o = bc[ip] ? "3:ボタンを押して通った(ビーコンあり)" : "4:ボタンを押したがビーコンなし";
        else if (btn[ip] || sv[ip]) o = "5:計算は解いたがボタンで止まった";
        else if (cmp[ip]) o = "6:計算のページで止まった(JSが動かない・すぐ閉じた)";
        else o = "7:その他";
        res[s "\t" d "\t" o]++;
    }
    for (k in res) printf "  %s\t%d\n", k, res[k] | "sort";
    close("sort");
    print "  -- 403の大きさ(種類・100バイト刻み) --";
    for (k in sz) { split(k, a, SUBSEP); printf "    %s %d〜 %d\n", a[1], a[2], sz[k] | "sort" }
    close("sort");
}' "$W/land2.tsv" "$W/sub.log"

echo; echo "== C: 名前検索(GET /player/search?q=)の応答の大きさ。ビーコンを送ったIPのものだけ =="
awk -F'"' -v bot="$BOT_REGEX" '
FNR == NR { split($1, a, " "); if ($2 ~ /^POST \/beacon/ && $6 !~ bot) bip[a[1]] = 1; next }
{
    split($1, a, " "); ip = a[1]; split($2, r, " "); if (r[1] != "GET" || r[2] !~ /^\/player\/search\?/) next;
    split($3, sb, " "); st = sb[1]; by = sb[2] + 0;
    if ($6 ~ /^curl\// && r[2] ~ /q=(zzqxjvkwqz|luca)/) { printf "  較正: %s %s %d\n", r[2], st, by; next }
    if (!(ip in bip) || $6 ~ bot) next;
    n++; if (st != "200") { other[st]++; next }
    b = (by < 9300) ? "a: 9.3KB未満(0件の見込み)" : (by < 9800) ? "b: 9.3〜9.8KB" : (by < 11000) ? "c: 9.8〜11KB" : "d: 11KB以上";
    h[b]++; hip[b, ip] = 1;
}
END {
    printf "  件数 %d\n", n;
    for (k in h) { c = 0; for (x in hip) { split(x, a, SUBSEP); if (a[1] == k) c++ } printf "  %s\t%d件 / %d IP\n", k, h[k], c | "sort" }
    close("sort");
    for (k in other) printf "  応答%s\t%d件\n", k, other[k];
}' "$W/sub.log" "$W/sub.log"

echo; echo "== D: 「これは自分」・お気に入りの操作(POST。ボットのUAを除く) =="
awk -F'"' -v bot="$BOT_REGEX" '
{
    split($2, r, " "); if (r[1] != "POST") next; p = r[2]; if (p !~ /^\/(me|favorites)\//) next; if ($6 ~ bot) next;
    split($1, a, " "); ip = a[1]; split($3, sb, " "); st = sb[1];
    k = p; sub(/\?.*/, "", k); sub(/^\/me\/.*/, "/me/…", k); if (k ~ /^\/favorites\//) { split(k, s, "/"); k = "/favorites/" s[3] "/…" }
    n[k " " st]++; ips[k " " st, ip] = 1;
}
END { for (k in n) { c = 0; for (x in ips) { split(x, a, SUBSEP); if (a[1] == k) c++ } printf "  %s\t%d件 / %d IP\n", k, n[k], c } }' "$W/sub.log"
