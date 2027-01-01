"""collect.sh が取った国別ランキングの表(cc/<国コード>.html)を、順位の記録1つにまとめる。

使い方: python rankings.py <作業ディレクトリ> <取り始めた時刻(2027-01-04T08:50:00Z)>
結果: <作業ディレクトリ>/<シーズン>.tsv.gz
  1行目が「取り始めた時刻 \\t シーズン(公式APIのIDと同じ月)」、2行目以降が「国コード \\t 順位 \\t タグ \\t レーティング \\t 名前」。
  本番VMの ranking-history/global の記録と同じ並びの先頭に、国コードを足したもの。
"""
import datetime
import glob
import gzip
import html
import os
import re
import sys

ROW = re.compile(r'<span class="rank">([\d,]+)</span>.*?href="/player/([0-9A-Z]+)[^>]*>\s*<bdi>(.*?)</bdi>'
                 r'.*?data-label="Rating"[^>]*>\s*([\d,]*)', re.S)


def season(now):
    """今のシーズン。毎月第1月曜の 09:00 UTC(日本時間18:00)に替わる(SeasonCalendar と同じ)。"""
    first = now.replace(day=1, hour=9, minute=0, second=0, microsecond=0)
    start = first + datetime.timedelta(days=(7 - first.weekday()) % 7)
    return (start if start <= now else first - datetime.timedelta(days=1)).strftime("%Y-%m")


def main():
    work, started = sys.argv[1], sys.argv[2]
    name = season(datetime.datetime.strptime(started, "%Y-%m-%dT%H:%M:%SZ"))
    lines, countries, broken = [f"{started}\t{name}"], 0, []
    for path in sorted(glob.glob(os.path.join(work, "cc", "*.html"))):
        country = os.path.basename(path)[:-len(".html")]
        with open(path, encoding="utf-8") as f:
            table = f.read().partition("<tbody>")[2]
        rows = [ROW.search(tr) for tr in table.split("<tr>")[1:]]
        if not rows:
            continue
        countries += 1
        ranks = [int(m[1].replace(",", "")) if m else None for m in rows]
        if ranks != list(range(1, len(rows) + 1)) or not all(m and m[4] for m in rows):
            broken.append(country)
        for m in filter(None, rows):
            player = re.sub(r"[\t\r\n]", " ", html.unescape(m[3]))
            lines.append("\t".join((country, m[1].replace(",", ""), m[2], m[4].replace(",", ""), player)))
    out = os.path.join(work, name + ".tsv.gz")
    with gzip.open(out, "wt", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines) + "\n")
    print(f"  順位の記録: {os.path.basename(out)} に {len(lines) - 1}人 / {countries}カ国"
          f"(順位かレーティングが欠けた国 {len(broken)}{': ' + ' '.join(broken[:10]) if broken else ''})")
    sys.exit(1 if broken or countries == 0 else 0)


main()
