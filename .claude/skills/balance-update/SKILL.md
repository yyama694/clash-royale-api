---
name: balance-update
description: クラロワの新しいバランス調整を、サイトのバランス調整画面(`/balance`)に載せる(公式の発表を探す→`balance/changes.tsv`に写す→項目名を10言語で裏付ける→テスト・デプロイ→Xの材料)。「バランス調整があった」「バランス調整を画面に載せて」「暫定版が出た」「最終版が出た」など、新しい調整(暫定版と、最終版への差し替えも)の反映を頼まれたら使う。
---

# バランス調整を画面に載せる

画面の仕様は`画面一覧.md`の「バランス調整画面」、訳語の裏付けは`ハマりどころ.md`の「訳語・用語の裏付け」。

## 1. 公式の発表を探す

**写すのは必ず公式から**(RoyaleAPIなどのまとめは、変化率や分類が公式と違うことがあった)。

1. **公式ブログ** `https://supercell.com/en/games/clashroyale/blog/`(WebFetchで読める)。月初めの調整は`release-notes/`の下(題は回によって違う)
2. **各言語版も取る**(独・西・仏・伊・日・韓・葡・露。トルコ語は無い)。URLは`https://supercell.com/en/games/clashroyale/<言語>/blog/release-notes/<その言語の題>/`(先頭の`/en/`は変えない)。英語版のHTMLから正規表現で拾い、Pythonの`urllib`(UAは`Mozilla/5.0`)で保存して読む
3. **ブログに無ければ公式X**(`x.com/ClashRoyale`・`x.com/ClashRoyaleJP`)。シーズン途中の調整は、記事機能(Article。本文は`[data-testid=twitterArticleRichTextView]`)や普通の投稿で先に出る。各国語の公式Xは止まっている
4. **緊急の調整は、その月のブログの記事の先頭に追記される**(一覧に新しい記事として出ない)。追記は英語版だけが先のことがある。その間は、言語別のURLを`ja=<@ClashRoyaleJPの投稿>`だけにし(ほかの言語の版には追記が無い)、日本語の項目名は投稿の表記にする。各言語版に追記されたら合わせ直す(`TODO.md`に残す)
5. 実施日(UTC)は、記事の副題・公開時刻・「すでに適用済み」などの文言から決める。予定(シーズン開始日)とずれることがある

### 暫定版と、最終版への差し替え

月初めの調整は、開始の約2週間前の日本時間0:00に、公式クリエイターから**暫定版**が出る。暫定版も載せ、最終版が出たら同じURLのまま差し替える(ユーザーが決定)。

- **写す元はkabutom氏のnote**(`note.com/kabutom`。「バランス調整の暫定版(Season 〇〇)」。WebFetchで読める。数値の形が公式と同じ)。RoyaleAPIのブログ(`royaleapi.com/blog/tags/balance`。Chromeの自分のタブで。人間確認は待つと自動で通る)で数値を突き合わせる
- `update`の代わりに`tentative<TAB>予定の実施日<TAB>RoyaleAPIのURL<TAB>ja=noteのURL`。予定の実施日はシーズンの開始日(毎月第1月曜)
- **最終版が出たら**: 公式から写し直し、`tentative`を`update`に、URLを公式(各言語版も)に変え、項目名も公式に合わせる。変わった項目は`アップデート情報.md`にも残す。**実施日がずれたら**、日付を実施日にし、行の最後に`planned=<予定の日>`を足す(予定の日のURLから301で転送する)

## 2. `changes.tsv`に写す

`src/main/resources/balance/changes.tsv`(書式はファイルの先頭)。**コードの変更なのでworktreeで作業する**。

- `update<TAB>実施日<TAB>英語版のURL`に、各言語版を`<TAB>ja=<URL><TAB>de=<URL>…`で足す
- `change`は記事の順(弱体化→強化→リワーク→不具合の修正の中で、出てくる順)。カード名は公式APIの英語名、形は`normal`/`evolution`/`hero`。タワーユニットも書ける
- 数値・変化率・単位は**公式の表記のまま**(計算し直さない。変化率が無ければ空)。秒は`5s`(記事が分けたときだけ`1m33s`)、マスは`0.5tiles`、割合は`15%`、2回当たる攻撃は`179x2`。数でない値(移動速度など)はゲームの文言のID(`TID_SPEED_2`。`messages`に`stat.<ID>`があるもの)。数値の無い変更は項目名だけの5列

## 3. 新しい項目名を10言語で足す

`messages*.properties`の`balance.stat.<項目>`。英語に無いと`MessagesConsistencyTest`が落ちる。

1. 公式の記事のその言語版の表記を使う。文の形なら名詞の部分を取る。訳の誤りは写さない。ダメージ・ヒットポイントなど共通の項目は、今の`balance.stat.*`のまま。フランス語・イタリア語のアポストロフィは`’`
2. トルコ語と、記事から取れない項目は、ゲームデータの`texts.csv`(`HastyarSeamand/csv_logic-for-CR`。`TID_SPELL_ATTRIBUTE_*`・`TID_ABILITY_STAT_*`・`TID_BUFF_*`)で、英語と日本語の両方が一致する行を探す
3. それでも無ければ、公式の語を組み合わせて訳す。**英語のままにはしない**(ユーザー指示)
4. 新しい単位が要るときは`ViewMapper.balanceValue`に足す

## 4. 確かめてデプロイ

1. `mvn test`
2. ローカルで実描画を見る: `CARD_USAGE_ENABLED=false RANKING_HISTORY_ENABLED=false SERVER_PORT=18080 mvn -q spring-boot:run`(集計で公式APIを1000回呼ばないように止める)。使用率も見たいときは、手元のバックアップ(`..\03_backup\clash-royale-api\player-index-*.tar.gz`の`card-usage/`)をscratchpadに取り出して`PLAYER_INDEX_DIR`に渡す。止めるときは、子のjavaも止める
3. masterにマージ → テスト → push → デプロイ(`CLAUDE.md`)
4. 本番の`/balance/<実施日>`を数言語で開き、項目名・単位・「公式の発表」のリンク先・使用率を確かめる。当日は「今」の集計がまだ調整前で、使用率の行が出ないことがある(次の集計で出る)。勝率の前後は、実施日の翌日からの対戦が100戦・10人を超えたカードから出て、7日後まで集計のたびに変わる。カード詳細画面の「バランス調整」にも出る
5. **カード詳細の「ステータス」は調整前の値のまま**。撮り直すか(`card-stats-capture`スキル。ゲームの起動が要る)をユーザーに確認する。値を直したら、手書きの解説(`cards/guides`)の数字も照合する

## 5. 記録とXの材料

- `進捗ログ.md`に1フェーズ、ハマりは`ハマりどころ.md`、仕様が変わったら`画面一覧.md`
- 画面の「まとめ」と、1日後・3日後・7日後の推移がXのネタになる(`Xポスト案.md`の案34)。案が要るかはユーザーに確認する
