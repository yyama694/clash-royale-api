#!/bin/bash
# 訪問ごとの流れを週1回見る(access-checkスキル。2026-12-22追加。PV向上72b)。
# 日ごとの集計(check-access.sh)はページの表示を数えるだけで、着地した画面で帰ったのか、どこへ移ったのかは分からない。
# VMのビーコンの記録(日次集計がUTCの日ごとに残す)を送信元ごとに時刻順に並べ、30分以上あいたら別の訪問として、
# 着地した画面・1ページで帰った割合・次に開いた画面・画面ごとの離脱を出す。本体はflow-check-remote.sh(VMで動く。読むだけ)。
# 使い方: bash flow-check.sh [開始日 [終了日]](UTCの日付 YYYY-MM-DD)。省略すると、昨日までの7日。
set -euo pipefail

SSH_KEY="$HOME/.ssh/oci_clash_royale_api"
HOST="opc@161.33.136.175"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# `date -d "2026-12-21 -6 days"`は"-6"を時差と読むことがある(check-access.shで1日が32時間になった)ので、秒で引く。
TO="${2:-$(date -u -d "@$(( $(date -u +%s) - 86400 ))" +%Y-%m-%d)}"
FROM="${1:-$(date -u -d "@$(( $(date -u -d "$TO" +%s) - 6 * 86400 ))" +%Y-%m-%d)}"

# 除外するIP(既知のスキャナー・本人)はcheck-access.shと同じ noise-ips.sh で集め、base64にして渡す。
NOISE_IPS_B64=$(bash "$SCRIPT_DIR/noise-ips.sh" | base64 -w0)

# 同じ人が同じ画面を10秒未満でもう一度表示した分を1回と数える処理、残していた画面がそのまま出た表示を数える処理、
# 人でない疑いのある送信元を見分ける条件。どれもcheck-access.shと同じファイルを渡す。
SAME_VIEW_B64=$(base64 -w0 < "$SCRIPT_DIR/same-view.awk")
KEPT_VIEW_B64=$(base64 -w0 < "$SCRIPT_DIR/kept-view.awk")
SUSPECT_B64=$(base64 -w0 < "$SCRIPT_DIR/suspect.awk")

echo "訪問ごとの流れ: $FROM 〜 $TO(UTCの日付。ビーコンの記録の日ごとのファイルで区切る)"
ssh -i "$SSH_KEY" -o ConnectTimeout=10 "$HOST" bash -s -- "$FROM" "$TO" "$NOISE_IPS_B64" "$SAME_VIEW_B64" "$KEPT_VIEW_B64" "$SUSPECT_B64" < "$SCRIPT_DIR/flow-check-remote.sh"
