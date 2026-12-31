"""Make <dir>/progress.tsv, the list of every card on the site: the cards changed by a balance update on or
after <since> first (group A), then the rest (group B).

usage: python -I -X utf8 make_progress.py <dir> <since yyyy-mm-dd>
"""
import re
import sys
from pathlib import Path

repo = Path(__file__).resolve().parents[4] / "src/main/resources"
out = Path(sys.argv[1]) / "progress.tsv"
since = sys.argv[2]
if out.exists():
    raise SystemExit(f"{out} already exists")

cards = []
for line in (repo / "cards/stats.tsv").read_text(encoding="utf-8").splitlines():
    if not line or line.startswith("#") or line.startswith("@"):
        continue
    c = line.split("\t")[0]
    if c not in cards:
        cards.append(c)

ja = {}
for line in (repo / "messages_ja.properties").read_text(encoding="utf-8").splitlines():
    m = re.match(r"card\.(.+?)=(.*)", line)
    if m:
        ja[m.group(1).replace("\\ ", " ")] = m.group(2)

changed, d = [], None
for line in (repo / "balance/changes.tsv").read_text(encoding="utf-8").splitlines():
    f = line.split("\t")
    if f[0] in ("update", "tentative"):
        d = f[1]
    elif f[0] == "change" and d and d >= since:
        if f[1] not in changed:
            changed.append(f[1])

rest = [c for c in cards if c not in changed]
rows = ["#group\tcard\tja\tstatus\tnote"]
for c in changed:
    rows.append(f"A\t{c}\t{ja.get(c, '?')}\ttodo\t")
for c in rest:
    rows.append(f"B\t{c}\t{ja.get(c, '?')}\ttodo\t")
out.write_text("\n".join(rows) + "\n", encoding="utf-8", newline="\n")
print(len(changed), len(rest))
