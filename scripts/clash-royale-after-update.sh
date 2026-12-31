#!/bin/bash
# セキュリティの自動更新(dnf-automatic)の後に動く。更新はファイルを差し替えるだけで、動いているサービスは消えた古い
# 部品を使い続けるので、外から届くサービスだけを再起動して新しい版に替える。カーネルはKspliceが再起動なしで直し、
# そのほか(systemdなど)は、ときどきVMを再起動して替える。置き方と設定は 運用.md の「OSの更新」。
set -u

APP=clash-royale-api

# dnf needs-restarting は、版がファイル名に入る部品(Java・OpenSSL)が入れ替わったことを見つけられない。
uses_replaced_files() {
    local pid
    for pid in $(cat "/sys/fs/cgroup$(systemctl show -p ControlGroup --value "$1")/cgroup.procs"); do
        grep -qE '\.so[.0-9]* \(deleted\)$' "/proc/$pid/maps" && return 0
    done
    return 1
}

for service in sshd httpd; do
    if uses_replaced_files "$service"; then
        echo "restarting $service: it was using files replaced by an update"
        systemctl restart "$service"
    fi
done

if uses_replaced_files "$APP"; then
    # 名前検索の索引の整理を途中で止めると、次の起動で索引を全件作り直すことになる。翌日の回でもう一度見る。
    if [ -e /var/lib/clash-royale-api/player-index/by-name.rebuild ]; then
        echo "$APP is using replaced files, but the name index is being rebuilt: leaving it until tomorrow"
        exit 0
    fi
    # ランキングの記録(毎時1・16・31・46分)は、取り逃すと後から埋められない。起動に約1分かかるので、記録のすぐ後に始める。
    until minute=$((10#$(date +%M) % 15)) && [ "$minute" -ge 2 ] && [ "$minute" -le 10 ]; do
        sleep 20
    done
    echo "restarting $APP: it was using files replaced by an update"
    systemctl restart "$APP"
    # 起動してから最初の /pros だけは、公式APIに約60人分を聞くので1分ほどかかる。来た人を待たせないよう、先に1回開いておく。
    for _ in $(seq 60); do
        curl -sf -o /dev/null --max-time 10 http://localhost:8080/ && break
        sleep 3
    done
    curl -s -o /dev/null --max-time 180 http://localhost:8080/pros
fi
