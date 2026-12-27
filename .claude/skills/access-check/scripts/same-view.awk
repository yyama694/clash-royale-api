# 同じ人が同じ画面を10秒未満でもう一度表示した分を1回と数えるため、ビーコンの行の2回目からを落とす(2026-12-27から)。
# 残していた古い画面が出てすぐ更新した分と、取ったばかりの画面をもう一度更新した分で、12/20〜26は人の表示の12%がこれだった
# (進捗ログ1.318)。check-access.sh と flow-check.sh がVMに送って使う。数え方を変えるときはここだけを直す。
# - 同じ人 = IPとUAが同じ。同じ画面 = ビーコンのRefererに載るページのURLが、?の後ろまで同じ(絞り込み・ページ送り・言語の切り替えは別の画面)
# - 間に別の画面をはさんだら、まとめない。残すのは最初の行(メニューの印 nav= は最初の表示にしか付かないため)
# - クイズの操作(e=)は同じ画面から続けて送るもので、表示ではないので、落とさずそのまま通す
# 使い方: awk -F'"' -v dropped=<落とした行を書くファイル> -f same-view.awk <時刻順のビーコンの行>
BEGIN {
    split("Jan Feb Mar Apr May Jun Jul Aug Sep Oct Nov Dec", names, " ");
    for (i = 1; i <= 12; i++) month[names[i]] = i;
    if (dropped != "") printf "" > dropped;
}
$2 ~ /[?&]e=/ { print; next }
{
    split($1, head, " "); split(substr(head[4], 2), d, /[\/:]/);
    at = mktime(d[3] " " month[d[2]] " " d[1] " " d[4] " " d[5] " " d[6]);
    page = $4;
    if (page == "" || page == "-") { split($2, request, " "); page = request[2] }
    who = head[1] SUBSEP $6;
    repeated = (who in lastAt) && lastPage[who] == page && at - lastAt[who] < 10;
    lastAt[who] = at; lastPage[who] = page;
    if (!repeated) print;
    else if (dropped != "") print > dropped;
}
