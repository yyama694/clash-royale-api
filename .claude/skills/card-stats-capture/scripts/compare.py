"""Compare what was read from the game (reads.tsv) with the site's cards/stats.tsv.

usage: python -I -X utf8 compare.py <dir> [card ...]
<dir>/reads.tsv columns: no card form ability level item value plus
  form: n=normal, e=evolution tab, h=hero tab body, hs=hero ability, cs=champion skill
"""
import csv
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import to_level16 as L  # noqa: E402

BASE = Path(sys.argv[1])
RES = Path(__file__).resolve().parents[4] / "src/main/resources"
FORM = {"n": "normal", "e": "evolution", "h": "normal", "hs": "hero", "cs": "champion"}


def norm(s):
    s = s.replace("／", "/").replace(" ", "").replace("　", "")
    s = s.replace("（", "(").replace("）", ")")
    return s


def load_msgs():
    m = {}
    for line in (RES / "messages_ja.properties").read_text(encoding="utf-8").splitlines():
        if line.startswith("stat.") and "=" in line:
            k, v = line.split("=", 1)
            m[k] = v.replace("''", "'")
    return m


def render(text, msgs):
    def rep(mt):
        kind, arg = mt.group(1), mt.group(2)
        if kind == "s":
            return arg + "秒"
        return msgs.get(arg, arg)
    return re.sub(r"\{([st]):([^}]*)\}", rep, text)


def label_of(key, msgs):
    if key.startswith("="):
        return key[1:]
    if key in msgs:
        return msgs[key]
    if key.endswith(".level"):
        return msgs.get(key[:-6], key) + "レベル"
    return msgs.get(key, key)


def site_rows(msgs):
    rows = {}
    for line in (RES / "cards/stats.tsv").read_text(encoding="utf-8").splitlines():
        if not line or line[0] in "#@":
            continue
        f = line.split("\t")
        rows.setdefault((f[0], f[1]), []).append((norm(label_of(f[2], msgs)), norm(render(f[3], msgs)), f[2], norm(render(f[4], msgs))))
    return rows


def game_rows():
    tmp = BASE / "reads_l16.tsv"
    with open(BASE / "reads.tsv", encoding="utf-8") as f:
        raw = list(csv.DictReader(f, delimiter="\t"))
    # to_level16 groups by 'no'; make it unique per card
    for r in raw:
        r["no"] = r["card"]
    src = BASE / "_reads_tmp.tsv"
    with open(src, "w", encoding="utf-8", newline="") as f:
        w = csv.DictWriter(f, fieldnames=list(raw[0].keys()), delimiter="\t", lineterminator="\n")
        w.writeheader()
        w.writerows(raw)
    import io, contextlib
    buf = io.StringIO()
    with contextlib.redirect_stdout(buf):
        L.main(str(src), str(tmp))
    src.unlink()
    with open(tmp, encoding="utf-8") as f:
        return list(csv.DictReader(f, delimiter="\t")), buf.getvalue()


def main(only):
    msgs = load_msgs()
    site = site_rows(msgs)
    game, log = game_rows()
    cards = []
    for r in game:
        if r["card"] not in cards and (not only or r["card"] in only):
            cards.append(r["card"])
    for card in cards:
        out = []
        forms_read = {}
        for r in game:
            if r["card"] == card:
                forms_read.setdefault(r["form"], []).append(r)
        for gf, rs in forms_read.items():
            sf = FORM[gf]
            srows = site.get((card, sf), [])
            nrows = site.get((card, "normal"), [])
            seen = set()
            for r in rs:
                lab = norm(r["item"])
                v16 = r["value16"] or "?"
                cand = [s for s in srows if s[0] == lab]
                if not cand and gf == "e":
                    cand = [s for s in nrows if s[0] == lab]
                if not cand:
                    out.append(f"  [{gf}] サイトに無い: {r['item']} = {v16}  (画面 L{r['level']} {r['value']} +{r['plus']})  {r['note']}")
                    continue
                seen.add(lab)
                if r["level"] == "11" and not r["plus"]:
                    # read at level 11 with no increment shown (a card not owned): compare the level-11 column
                    if norm(r["value"]) != cand[0][3]:
                        out.append(f"  [{gf}] 値が違う(L11): {r['item']} 画面 {r['value']} / サイトのL11 {cand[0][3]}")
                    continue
                if norm(v16) != cand[0][1]:
                    out.append(f"  [{gf}] 値が違う: {r['item']} 画面→L16 {v16} / サイト {cand[0][1]}  (画面 L{r['level']} {r['value']} +{r['plus']}; {r['note']})")
            for s in srows:
                if s[0] not in seen:
                    out.append(f"  [{gf}] 画面に無い(サイトだけ): {s[0]} = {s[1]} (L11 {s[3]})  ({s[2]})")
        print(f"{card}: " + ("一致" if not out else f"{len(out)}件"))
        for o in out:
            print(o)
    probs = [l for l in log.splitlines() if "NO BASE" in l or "ambiguous" in l or "check by hand" in l]
    if probs:
        print("--- 換算で決まらなかった行 ---")
        print("\n".join(probs))


if __name__ == "__main__":
    main(sys.argv[2:])
