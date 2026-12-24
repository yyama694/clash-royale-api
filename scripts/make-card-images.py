"""カード画像を縮めたWebPにして、サイトの静的ファイル(static/images/cards/<幅>/<フォルダ>/)に置く。

公式の画像は幅285pxのPNGだけで1枚約170KBあり、幅56pxで見せるデッキや一覧には大きすぎるため(CardImageService)。
縮めた画像が無いカードは、サイトが公式の画像のURLのまま出している。そこで、サイトの画面に残っている公式のURLを
「まだ縮めていない画像」として集める。新しいカード・限界突破・ヒーローが出たら、もう一度動かしてデプロイする。
static/images/cards/ の直下に手で置いた代わりの画像(PNG)も、同じように縮める(フォルダは local)。

使い方(リポジトリの先頭で。Pillow が要る):
    python -I -X utf8 scripts/make-card-images.py [サイトのURL]
"""
import io
import re
import sys
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

from PIL import Image

SITE = "https://princess-tower.duckdns.org"
# この名前で始まるUAは、ボットの確かめ(HumanCheckInterceptor)とアクセス集計から外れる
SITE_HEADERS = {"User-Agent": "princess-tower-card-images/1.0", "Accept": "text/html"}
CARD_PAGE = re.compile(r'"/card/(\d+)')
OFFICIAL_URL = re.compile(r"https://api-assets\.clashroyale\.com/([a-z]+)/300/([A-Za-z0-9_-]+)\.png")
IMAGES = Path("src/main/resources/static/images/cards")
ORIGINAL_SIZE = (285, 420)
# 幅ごとの (高さ, 画質)。285:420 = 19:28 ちょうどになる幅にして、読み込みの前後で枠の高さが変わらないようにする
SIZES = {95: (140, 80), 190: (280, 80), 285: (420, 85)}


def fetch(url, headers=None):
    for attempt in range(3):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers=headers or {}), timeout=30) as response:
                return response.read()
        except urllib.error.HTTPError as e:
            if e.code < 500 or attempt == 2:
                raise
        except OSError:
            if attempt == 2:
                raise
        time.sleep(2)


def official_images(site):
    """画面に残っている公式のURL。限界突破とヒーローの画像はカード詳細にだけ出る。"""
    def page(path):
        return fetch(site + path, SITE_HEADERS).decode("utf-8")

    cards = sorted(set(CARD_PAGE.findall(page("/cards"))))
    with ThreadPoolExecutor(4) as pool:
        pages = list(pool.map(lambda card: page("/card/" + card), cards))
    print(f"カード {len(cards)}枚の画面を見た")
    return sorted({match for html in pages for match in OFFICIAL_URL.findall(html)})


def targets(folder, name):
    return {width: IMAGES / str(width) / folder / f"{name}.webp" for width in SIZES}


def shrink(png, folder, name):
    with Image.open(io.BytesIO(png)) as source:
        image = source.convert("RGBA")
    if image.size != ORIGINAL_SIZE:
        print(f"注意: {folder}/{name} の大きさが {image.size}(ふだんは {ORIGINAL_SIZE})")
    for width, path in targets(folder, name).items():
        height, quality = SIZES[width]
        path.parent.mkdir(parents=True, exist_ok=True)
        scaled = image if image.size == (width, height) else image.resize((width, height), Image.Resampling.LANCZOS)
        scaled.save(path, "WEBP", quality=quality)


def make_official(image):
    folder, name = image
    try:
        shrink(fetch(f"https://api-assets.clashroyale.com/{folder}/300/{name}.png"), folder, name)
        return None
    except urllib.error.HTTPError as e:
        # 公式APIにURLだけ先に載り、画像がまだ無いことがある(CardImageService)。置かれてから動かし直す
        return f"{folder}/{name}: HTTP {e.code}"


def main():
    if not IMAGES.is_dir():
        sys.exit(f"{IMAGES} が無い。リポジトリの先頭で動かす")
    site = sys.argv[1].rstrip("/") if len(sys.argv) > 1 else SITE
    official = official_images(site)
    with ThreadPoolExecutor(8) as pool:
        failed = [error for error in pool.map(make_official, official) if error]
    local = sorted(IMAGES.glob("*.png"))
    for path in local:
        shrink(path.read_bytes(), "local", path.stem)
    print(f"縮めた画像: 公式 {len(official) - len(failed)}枚、手元の代わりの画像 {len(local)}枚")
    for error in failed:
        print("取れなかった:", error)
    for width in SIZES:
        files = list((IMAGES / str(width)).rglob("*.webp"))
        total = sum(file.stat().st_size for file in files)
        print(f"幅{width}px: {len(files)}枚 計{total / 1024 / 1024:.2f}MB 平均{total / max(len(files), 1) / 1024:.1f}KB")


if __name__ == "__main__":
    main()
