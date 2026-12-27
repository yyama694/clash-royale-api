#!/bin/bash
# アクセスの集計から除くIPを、`|`でつないで出す。check-access.sh・flow-check.sh・beacon-miss-check.sh が使う。
# - 既知のスキャナー: references/known_noise.md の「- `IP`」で始まる行(ここに追記するだけで除外対象が増える)
# - ユーザー本人の回線: git管理外の config/own-ips.txt(1行に1つ)。リポジトリは公開なので、known_noise.md には書かない(2026-12-27から)
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
NOISE_FILE="$SCRIPT_DIR/../references/known_noise.md"
# git管理外のファイルはworktreeには無いので、どこで動かしても元のフォルダのものを見る。
OWN_FILE="$(dirname "$(git -C "$SCRIPT_DIR" rev-parse --path-format=absolute --git-common-dir)")/config/own-ips.txt"

# 無いまま集計すると、本人のアクセスが実訪問に混ざった数字が記録に残るので、止める。
if ! grep -qE '^[0-9]+\.' "$OWN_FILE" 2> /dev/null; then
    echo "本人の回線のIPの一覧が無い(または空): $OWN_FILE" >&2
    echo "作り方は references/known_noise.md の「ユーザー本人の開発用IP」" >&2
    exit 1
fi
{ grep -oE '^- `[0-9.]+`' "$NOISE_FILE"; grep -oE '^[0-9.]+' "$OWN_FILE"; } | grep -oE '[0-9.]+' | paste -sd '|' -
