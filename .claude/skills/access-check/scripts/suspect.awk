# ビーコンを送ってきた送信元のうち、人でない疑いのあるものを、日本時間の日ごとに出す(2026-12-31から)。
# 12/27〜29は、住宅やVPNの回線から本物のブラウザで来る機械が画面別の表示を大きく歪めた(12/28の対戦詳細は49回のうち47回)。
# 回線では分けられないので、残った跡で分ける。check-access.sh と flow-check.sh がVMに送って使う。条件を変えるときはここだけを直す。
# どれか1つに当たれば「疑い」:
# - 素通り: 外から画面を開いてfaviconも取ったのに、CSSも画像も取っていない。CSSだけで見ると、CSSとビーコンが別のIPから来る
#   iCloudプライベートリレーの人を巻き込み(12/6〜29で48人)、faviconを条件から外すと、IPが途中で替わった携帯回線の人などを
#   巻き込む(12月に7人)。再訪の印がある人と、サイト内から移ってきただけの人は、ブラウザに残した分を使うので除く
# - 連続: 60秒に別々のページを20枚以上(機械は25〜45枚、人は最多で13枚だった)
# - Linux: LinuxのChromeで、ボタンを押しておらず、再訪の印も無い。Cloudflareの回線(VPN)のLinuxのChromeは、
#   ボタンを押すものがいたので(12/12・12/27・12/28)、押していても疑う
# 人が大勢来た日に巻き込まないよう、「同じ画面へ1枚だけの訪問が多い」のような、集まった数では決めない。
# 使い方: awk -F'"' -f suspect.awk <候補の送信元(IP、タブ、回線の事業者)> <アクセスログの行> <ビーコンの行(時刻順)>
# 出力: 日(日本時間)、タブ、IP、タブ、理由(複数なら・でつなぐ)
function at(    head, d) {
    split($1, head, " "); ip = head[1]; split(substr(head[4], 2), d, /[\/:]/);
    return mktime(d[3] " " month[d[2]] " " d[1] " " d[4] " " d[5] " " d[6], 1);
}
function day(t) { return strftime("%Y-%m-%d", t + 9 * 3600, 1) }
BEGIN {
    split("Jan Feb Mar Apr May Jun Jul Aug Sep Oct Nov Dec", names, " ");
    for (i = 1; i <= 12; i++) month[names[i]] = i;
}
FILENAME == ARGV[1] { split($0, column, "\t"); carrier[column[1]] = tolower(column[2]); next }
FILENAME == ARGV[2] {
    split($1, head, " "); if (!(head[1] in carrier)) next;
    split($2, request, " "); split($3, status, " "); t = at(); who = day(t) SUBSEP ip;
    if (request[1] == "POST" && request[2] ~ /^\/human-check\/press/ && status[1] == "204") pressed[who];
    if (request[1] != "GET") next;
    if (request[2] ~ /^\/(css|images)\//) { looked[who]; next }
    if (request[2] ~ /^\/favicon/) { icon[who]; next }
    if (request[2] ~ /^\/(manifest|robots|sitemap|feed|apple-touch|beacon|human-check)/) next;
    if (status[1] == "200" && $4 !~ /^https?:\/\/(princess-tower|clashroyale-api)\.duckdns\.org/) opened[who];
    next;
}
{
    t = at(); if (!(ip in carrier)) next;
    split($2, request, " "); if (request[2] ~ /[?&]e=/) next;
    who = day(t) SUBSEP ip; sender[who];
    if (request[2] ~ /[?&]r=1(&|$)/) returning[who];
    if ($6 ~ /X11; Linux/ && $6 ~ /Chrome\//) linux[who];
    page = ($4 == "" || $4 == "-") ? request[2] : $4;
    seenAt[who, ++seen[who]] = t; seenPage[who, seen[who]] = page;
    # 60秒より前のものを窓から外しながら、窓の中の別々のページを数える。
    if (inWindow[who, page]++ == 0) distinct[who]++;
    if (!(who in from)) from[who] = 1;
    while (seenAt[who, from[who]] < t - 60) {
        if (--inWindow[who, seenPage[who, from[who]]] == 0) distinct[who]--;
        from[who]++;
    }
    if (distinct[who] >= 20) rapid[who];
}
END {
    for (who in sender) {
        split(who, part, SUBSEP); reason = "";
        if ((who in opened) && (who in icon) && !(who in looked) && !(who in returning)) reason = reason "・素通り";
        if (who in rapid) reason = reason "・連続";
        if ((who in linux) && !(who in returning) && (!(who in pressed) || carrier[part[2]] ~ /cloudflare/)) reason = reason "・Linux";
        if (reason != "") { sub(/^・/, "", reason); printf "%s\t%s\t%s\n", part[1], part[2], reason }
    }
}
