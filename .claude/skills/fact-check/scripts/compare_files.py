"""本番VMのデッキ集計のファイルと、画面の使用率の増減・デッキの勝率・カードの相性・調整の前後の勝率を照合する。

使い方: python compare_files.py <作業ディレクトリ>
作業ディレクトリに、VMの card-usage/ から次の3つを取ってから動かす(SSHはスクリプトの外で行う。SKILL.md の手順3)。
- top-decks.tsv: 今の集計
- week-ago.tsv: カード一覧画面の注記「since the <月日> update」の日の history/<日付>/<時刻>.tsv
- top-battles/: 上位どうしの対戦(日付ごとのファイル)
デッキ集計が終わった直後(ファイルが替わった直後)に取ると、画面とファイルの回がずれる。注記の集計日時で確かめる。
"""
import collections
import datetime
import math
import os
import re
import sys

from common import site, text


def usage_of(path):
    """CardUsage と同じ数え方の使用率(%)。通常のカードとタワーユニットを別に、1人1回。"""
    users, n = collections.Counter(), 0
    for line in open(path, encoding="utf-8"):
        cols = line.rstrip("\n").split("\t")
        if len(cols) < 3:
            continue
        n += 1
        users.update(set(int(c) for c in cols[0].split(",") if c))
        if cols[1]:
            users[int(cols[1])] += 1
    return {card: u * 100 / n for card, u in users.items()}, n


def half_up(x):
    """ViewMapper#roundPercent(Math.round)と同じ、小数第1位への四捨五入。"""
    return int(x * 10 + 0.5) / 10 if x >= 0 else -int(-x * 10 + 0.5) / 10


def usage_changes(work):
    now, n = usage_of(os.path.join(work, "top-decks.tsv"))
    before, m = usage_of(os.path.join(work, "week-ago.tsv"))
    page = site("/cards?sort=usage&lang=en")
    notice = re.search(r"since the ([A-Z][a-z]+ \d+) update", text(page))
    wrong, checked = [], 0
    for block in page.split('<div class="deck-card"')[1:]:
        card = int(re.search(r'href="/card/(\d+)"', block).group(1))
        rate = re.search(r'<div class="card-sub card-usage">.*?<span>([\d.]+)%</span>', block, re.S)
        change = re.search(r'<span\s+aria-hidden="true">([▲▼±][\d.]+)</span>', block)
        if not rate:
            continue
        checked += 1
        delta = half_up(half_up(now.get(card, 0)) - half_up(before.get(card, 0)))
        want = f"▲{delta:.1f}" if delta > 0 else f"▼{-delta:.1f}" if delta < 0 else "±0"
        if float(rate.group(1)) != half_up(now.get(card, 0)) or (change and change.group(1)) != want:
            wrong.append((card, rate.group(1), change and change.group(1), f"{half_up(now.get(card, 0))}", want))
    print(f"[使用率の増減] 今 {n}人・比べた集計 {m}人(画面の注記: {notice and notice.group(1)})。"
          f"{checked}枚中 使用率か増減の不一致 {len(wrong)}枚")
    for w in wrong[:5]:
        print("    カード, 画面の使用率, 画面の増減, 計算の使用率, 計算の増減:", w)


def win_rates(work):
    """デッキの勝率画面を、DeckWinRates と同じ規則で数え直す。数えた期間(直近7日)は画面に出ないので、
    新しい方から「数えた対戦」の数だけを数える。始まりは、集計か再起動の7日前になるはず。"""
    page = site("/decks/win-rates?lang=en")
    counted = int(re.search(r"Battles counted: ([\d,]+)", text(page)).group(1).replace(",", ""))
    shown = []
    for b in page.split('<div class="card top-deck popular-deck">')[1:]:
        cards = frozenset(int(x) for x in re.findall(r'href="/card/(\d+)"', b.split('<div class="support-row">')[0]))
        m = re.search(r"Estimated win rate (\d+)% ([\d,]+) battles?, ([\d,]+) wins?.*?([\d,]+) players", text(b))
        shown.append((cards, *(int(x.replace(",", "")) for x in m.groups())))
    now = datetime.datetime.now(datetime.timezone.utc)
    battles = [b for b in top_battles(work, now - datetime.timedelta(days=10), now) if b[0][0] != b[1][0]][-counted:]
    stats = collections.defaultdict(lambda: [0, 0, collections.Counter()])
    for a, b, _ in battles:
        for side, other in ((a, b), (b, a)):
            deck = stats[frozenset(side[0])]
            deck[0] += 1
            deck[1] += side[1] > other[1]
            deck[2][side[2]] += 1
    enough = {cards: d for cards, d in stats.items() if d[0] >= 50 and len(d[2]) >= 10}
    listed = {cards: d for cards, d in enough.items() if max(d[2].values()) * 100 <= d[0] * 30}
    want = [(cards, int(100 * (wins + 100) / (n + 200) + 0.5), n, wins, len(players)) for cards, (n, wins, players)
            in sorted(listed.items(), key=lambda e: (-(e[1][1] + 100) / (e[1][0] + 200), -e[1][0]))]
    print(f"\n[デッキの勝率] top-battles/ から数え直す。数えた対戦 {counted:,}戦({battles[0][2]:%m/%d %H:%M}〜"
          f"{battles[-1][2]:%m/%d %H:%M} UTC)、条件を満たす {len(want)}件 / 画面 {len(shown)}件、"
          f"{'一致' if set(shown) == set(want) else '★不一致'}、並び順 "
          f"{'一致' if [s[1:3] for s in shown] == [w[1:3] for w in want] else '★不一致'}")
    for row in sorted(set(shown) ^ set(want), key=lambda r: sorted(r[0]))[:6]:
        print("    ", "画面" if row in shown else "計算", sorted(row[0])[:3], row[1:])
    print(f"  50戦・10人以上だが1人の対戦が3割を超えて載せないデッキ {len(enough) - len(listed)}件")


def top_battles(work, since, until):
    """top-battles/<日付>.tsv(1行1戦: 時刻・両者のタグ・8枚・クラウン・消費漏れ・形・タワー)の、since〜until の対戦(古い順)。
    1戦は (片方, もう片方, 時刻) で、片方は (8枚の集合, クラウン, タグ)。"""
    battles = []
    folder = os.path.join(work, "top-battles")
    for name in sorted(os.listdir(folder)):
        if not str(since.date()) <= name[:10] <= str(until.date()):
            continue
        for line in open(os.path.join(folder, name), encoding="utf-8"):
            c = line.rstrip("\n").split("\t")
            at = datetime.datetime.fromisoformat(c[0].replace("Z", "+00:00"))
            if since <= at <= until:
                battles.append(((set(int(x) for x in c[2].split(",")), int(c[3]), c[1]),
                                (set(int(x) for x in c[6].split(",")), int(c[7]), c[5]), at))
    return battles


def balance_win_rates(work):
    """バランス調整画面の「Win rate among top players」を、BalanceWinRates と同じ規則(前の7日間と、翌日からの7日間。
    片方のデッキだけに入っていた対戦。引き分けは除く)で数え直す。同じカードが8日以内にまた変わった調整は、期間が短くなるので食い違う。"""
    page = site("/balance?lang=en")
    checked, wrong = 0, []
    for section in re.split(r'<section class="card" id="', page)[1:]:
        day = datetime.datetime.fromisoformat(section[:10] + "T00:00:00+00:00")
        rows = [(int(re.search(r'href="/card/(\d+)"', item).group(1)), text(item)) for item in
                re.split(r'<li class="balance-item', section)[1:] if "Win rate among top players" in item]
        if not rows:
            continue
        one = datetime.timedelta(days=1)
        windows = [top_battles(work, day - 7 * one, day - one / 86400), top_battles(work, day + one, day + 8 * one)]
        for card, shown in rows:
            rates = []
            for battles in windows:
                players = collections.defaultdict(lambda: [0, 0])
                for a, b, _ in battles:
                    if a[1] != b[1] and (card in a[0]) != (card in b[0]):
                        side, other = (a, b) if card in a[0] else (b, a)
                        players[side[2]][0] += 1
                        players[side[2]][1] += side[1] > other[1]
                n, wins = (sum(p[i] for p in players.values()) for i in (0, 1))
                rate = wins / n if n else 0
                variance = sum((w - rate * k) ** 2 for k, w in players.values()) / max(n, 1) ** 2
                rates.append((100 * rate, 10000 * variance * len(players) / max(len(players) - 1, 1)))
            (before, v1), (after, v2) = rates
            delta = half_up(half_up(after) - half_up(before))
            clear = abs(after - before) > 1.96 * math.sqrt(v1 + v2)
            m = re.search(r"([\d.]+)% in the (?:\d+ )?days? before → ([\d.]+)% in the (?:\d+ )?days? after \((.*?)\)", shown)
            want = (f"{half_up(before):.1f}", f"{half_up(after):.1f}",
                    f"{delta:+.1f} pts" if clear else "within the margin of error")
            checked += 1
            if m.groups() != want:
                wrong.append((section[:10], card, m.groups(), want))
    print(f"\n[調整の前後の勝率] {checked}件中 不一致 {len(wrong)}件")
    for w in wrong[:5]:
        print("    調整の日, カード, 画面, 計算:", w)


def wilson_lower(wins, n, z=1.96):
    p = wins / n
    return (p + z * z / (2 * n) - z * (p * (1 - p) / n + z * z / (4 * n * n)) ** 0.5) / (1 + z * z / n)


def matchups(work, cards):
    """カード詳細画面の「〇〇入りのデッキが得意なカード」「〇〇入りのデッキが苦手なカード」(1.179・1.195)を、
    CardMatchups と同じ規則で数え直す。勝率はどちらも〇〇入りのデッキの側から見たもの。
    数えるのは画面の期間(最も古い〜最も新しい対戦)の、引き分けでない対戦。両方のデッキにあるカードは数えない。"""
    for card in cards:
        page = site(f"/card/{card}?lang=en")
        section = page.split('id="matchups"')
        if len(section) < 2:
            print(f"  {card}: 欄なし")
            continue
        section = section[1].split("</section>")[0]
        since, until = [datetime.datetime.fromisoformat(t.replace("Z", "+00:00"))
                        for t in re.findall(r'<time[^>]*datetime="([^"]+)"', section)[:2]]
        total, pairs = [0, 0], collections.defaultdict(lambda: [0, 0])
        for a, b, _ in top_battles(work, since, until):
            if a[1] == b[1]:
                continue
            for side, other, won in ((a, b, a[1] > b[1]), (b, a, b[1] > a[1])):
                if card in side[0] and card not in other[0]:
                    total[0] += 1
                    total[1] += won
                    for y in other[0] - side[0]:
                        pairs[y][0] += 1
                        pairs[y][1] += won
        rate = lambda w, n: int(100 * w / n + 0.5)
        base = rate(total[1], total[0])
        eligible = [(y, n, w) for y, (n, w) in pairs.items() if n >= 100]
        want = {
            "得意": sorted((t for t in eligible if rate(t[2], t[1]) > base),
                         key=lambda t: (-wilson_lower(t[2], t[1]), -t[1], t[0]))[:5],
            "苦手": sorted((t for t in eligible if rate(t[2], t[1]) < base),
                         key=lambda t: (-wilson_lower(t[1] - t[2], t[1]), -t[1], t[0]))[:5],
        }
        want = {k: [(y, f"{rate(w, n)}% ({n:,} battles)") for y, n, w in v] for k, v in want.items()}
        # 苦手の欄(id="counters")より前が得意の欄。どちらも無い欄は出ない。
        parts = dict(zip(("得意", "苦手"), section.split('id="counters"'))) if 'id="counters"' in section \
            else {"得意": section, "苦手": ""}
        shown = {k: list(zip([int(x) for x in re.findall(r'href="/card/(\d+)"', part)],
                             [text(x) for x in re.findall(r'<div class="card-sub perf-rate">(.*?)</div>', part, re.S)]))
                 for k, part in parts.items()}
        baseline = re.search(r"Overall, decks with .*? had a win rate of (\d+)% \(([\d,]+) battles?\)", text(section))
        want_baseline = (str(base), f"{total[0]:,}")
        ok = shown == want and baseline and baseline.groups() == want_baseline
        print(f"  {card}: {'一致' if ok else '★不一致'} 画面 {shown} {baseline and baseline.groups()} / 計算 {want} {want_baseline}"
              if not ok else f"  {card}: 一致(得意{len(shown['得意'])}枚・苦手{len(shown['苦手'])}枚、"
                             f"全体 {want_baseline[1]}戦 {want_baseline[0]}%)")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    usage_changes(sys.argv[1])
    win_rates(sys.argv[1])
    print("\n[カードの相性] top-battles/ から数え直す")
    matchups(sys.argv[1], [26000010, 26000000, 26000064, 28000011, 26000021, 26000107, 26000049, 27000000])
    balance_win_rates(sys.argv[1])
