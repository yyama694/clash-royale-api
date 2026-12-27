# 残していた画面がそのまま出た表示(スマホのブラウザが、しまっていたタブを開き直すとき、サーバーに取りに来ないで出したもの)を、端末別に数える。
# 12/27 18:29(日本時間)からは、5分以上前の画面が出たら画面の側で最新に読み直すので、減るはず(進捗ログ1.319)。
# 読み直しが止まらなくなった端末がないかも、同じブラウザが同じURLを30秒に4回以上取ったかで見る。
# check-access.sh と flow-check.sh がVMに送って使う。数え方を変えるときはここだけを直す。
# 使い方: awk -F'"' -f kept-view.awk <人とみた送信元のIP(1行に1つ)> <アクセスログの行(時刻順)> <ビーコンの行>
# - 取りに来なかった表示 = ビーコンの45秒前から、同じIPが同じ画面を取った記録(GETの200)が無いもの
# - 繰り返しは、ビーコンを送らないうちに読み直し続ける端末も見つけられるよう、2つ目のファイルにある全員で見る(手で続けて更新した人も入る)
function device(ua) { return ua ~ /iPhone|iPad/ ? "iPhone" : ua ~ /Android/ ? "Android" : "PC" }
function at(    head, d) {
    split($1, head, " "); ip = head[1]; split(substr(head[4], 2), d, /[\/:]/);
    return mktime(d[3] " " month[d[2]] " " d[1] " " d[4] " " d[5] " " d[6]);
}
BEGIN {
    split("Jan Feb Mar Apr May Jun Jul Aug Sep Oct Nov Dec", names, " ");
    for (i = 1; i <= 12; i++) month[names[i]] = i;
}
FILENAME == ARGV[1] { real[$1]; next }
FILENAME == ARGV[2] {
    split($2, request, " "); split($3, status, " "); url = request[2];
    if (request[1] != "GET" || status[1] != "200" || url ~ /^\/(css|js|images|favicon|manifest|robots|sitemap|feed|apple-touch|beacon)/) next;
    t = at(); path = url; sub(/\?.*/, "", path);
    page = ip SUBSEP path; got[page, ++fetched[page]] = t;
    who = ip SUBSEP $6; same = who SUBSEP url; c = ++times[same];
    if (c >= 4 && t - recent[same, (c + 1) % 4] < 30 && !(who in looping)) { looping[who] = same; loops[device($6)]++ }
    recent[same, c % 4] = t;
    next;
}
{
    t = at(); split($2, request, " ");
    if (!(ip in real) || request[2] ~ /[?&]e=/ || !match(request[2], /[?&]p=[^&]*/)) next;
    path = substr(request[2], RSTART + 3, RLENGTH - 3); gsub(/%2[Ff]/, "/", path);
    page = ip SUBSEP path; os = device($6); views[os]++;
    for (i = fetched[page]; i > 0 && got[page, i] > t; i--);
    if (i > 0 && t - got[page, i] <= 45) next;
    kept[os]++; if (!((os, ip) in counted)) { counted[os, ip]; people[os]++ }
}
END {
    n = split("iPhone Android PC", order, " ");
    for (i = 1; i <= n; i++) {
        os = order[i]; all += views[os]; allKept += kept[os];
        printf "  %-8s %5d / %4d (%.1f%%。%d IP)\n", os, views[os], kept[os], views[os] ? kept[os] * 100 / views[os] : 0, people[os];
    }
    printf "  合計     %5d / %4d (%.1f%%)\n", all, allKept, all ? allKept * 100 / all : 0;
    printf "  同じ画面を30秒に4回以上取ったブラウザ: iPhone %d・Android %d・PC %d\n", loops["iPhone"], loops["Android"], loops["PC"];
    for (who in looping) { split(looping[who], part, SUBSEP); printf "    %s %s %s(この期間に%d回)\n", device(part[2]), part[1], part[3], times[looping[who]] }
}
