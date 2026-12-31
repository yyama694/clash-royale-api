"""Mark every card that has rows in <dir>/reads.tsv as checked in <dir>/progress.tsv.

usage: python -I -X utf8 mark.py <dir>
"""
import sys
from pathlib import Path
B = Path(sys.argv[1])
done = {l.split("\t")[1] for l in (B / "reads.tsv").read_text(encoding="utf-8").splitlines()[1:] if l}
lines = (B / "progress.tsv").read_text(encoding="utf-8").splitlines()
out = []
for l in lines:
    f = l.split("\t")
    if len(f) >= 4 and f[1] in done and f[3] == "todo":
        f[3] = "checked"
    out.append("\t".join(f))
(B / "progress.tsv").write_text("\n".join(out) + "\n", encoding="utf-8", newline="\n")
todo = [l.split("\t")[1] for l in out if l.split("\t")[3:4] == ["todo"]]
print(f"todo {len(todo)}")
