"""Append rows to <dir>/reads.tsv. Input: one row per line, fields separated by '|':
no|card|form|ability|level|item|value|plus   (plus may be omitted)
The card may be written in Japanese. Replaces earlier rows of the same card+form so a card can be read again.

usage: python -I -X utf8 add.py <dir> <in.txt>
"""
import sys
from pathlib import Path

HEADER = "no\tcard\tform\tability\tlevel\titem\tvalue\tplus"
reads = Path(sys.argv[1]) / "reads.tsv"
new = []
for line in Path(sys.argv[2]).read_text(encoding="utf-8").splitlines():
    if not line.strip():
        continue
    f = [x.strip() for x in line.split("|")]
    f += [""] * (8 - len(f))
    new.append(f[:8])
ja2en = {}
for l in (reads.parent / "progress.tsv").read_text(encoding="utf-8").splitlines()[1:]:
    g = l.split("\t")
    if len(g) >= 3:
        ja2en[g[2]] = g[1]
for f in new:
    if f[1] in ja2en:
        f[1] = ja2en[f[1]]
    elif f[1] not in ja2en.values():
        raise SystemExit(f"unknown card {f[1]}")
keys = {(f[1], f[2]) for f in new}
old = reads.read_text(encoding="utf-8").splitlines() if reads.exists() else [HEADER]
kept = [old[0]] + [l for l in old[1:] if l and tuple(l.split("\t")[1:3]) not in keys]
reads.write_text("\n".join(kept + ["\t".join(f) for f in new]) + "\n", encoding="utf-8", newline="\n")
print(f"added {len(new)} rows for {sorted({k[0] for k in keys})}")
