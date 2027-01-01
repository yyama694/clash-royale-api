# Redditの初心者が、受け入れられて投稿できるようになるまで

2026-12-29に調べた(ユーザーの依頼)。毎日の手順は[SKILL.md](../SKILL.md)にあり、ここには理由と、送る文を置く。印は裏付けの強さ: 【公式】Redditのヘルプや発表(検索の要約で確認)・【実測】数えた記事や論文・【助言】会社や個人の解説。出どころのリンクは`git show docs-before-cleanup-2026-12-31:.claude/skills/reddit-post/references/beginner-guide.md`。

## 要点

1. **止めているものは2つ**: 書いたコメントが自動で隠れることと、投稿の条件のkarmaが足りないこと
2. 隠れるのは、悪いことをしたからではなく、**新しくて実績が無いから**。コメントで少しkarmaを得ると抜けやすい【公式】
3. **近道は、管理人に「承認済みユーザー」にしてもらうこと**。下の表の2〜4番目にかからなくなる【公式】
4. 目安は、コメントが見えるようになってから2〜4週間、30件くらい【助言】

| 止めるもの | 見ているもの |
|---|---|
| Reddit全体の迷惑投稿の判定 | 新しさ・karmaの少なさ |
| 評判のフィルター(管理人が入れる) | アカウントの点数(CQS。karma・メールアドレスの確認・これまでの行動など。本人には見えない) |
| Crowd Control(管理人が入れる) | そのコミュニティで、まだ信頼されていない人か。先に「参加」を押しておく |
| 投稿の条件(管理人が決める) | karma・アカウントの日数・メールアドレスの確認 |

条件の値は公開しないのが普通で、書いてあった例は、karmaが10〜100超、日数が1〜45日【実測】。何日・何件で外れるかは、どこにも書かれていない。

## 進め方

1. **今**: 数を増やさずに土台を作る。メールアドレスの確認は済み。4つ目のコミュニティには書かない(あちこちに書いて機械とみられた体験談がある)【助言】。自己紹介は、サイトではなく人から始める文にした(1/1に変更済み):

   ```text
   Clash Royale player. I also run a small free fan site with player stats and decks. Not affiliated with Supercell.
   ```

2. **見えるようになってから2〜4週間**: `r/ClashRoyale`を中心に、あと1つまで。そのコミュニティの中のkarmaだけを数える条件もある【公式】。早いコメントほど票が付きやすい【実測】
3. **条件を抜ける**: karmaが増えても「対象外」が消えなければ、見えるコメントが10件くらいたまったところで、`r/ClashRoyale`の管理人に**1回だけ**聞く(何度も聞くと、連絡を止められることがある)【公式】

   ```text
   Hi mods, I run a small fan-made Clash Royale site (free, unofficial). I'd like to post a chart here: what percent of active clan members are at 10,000+ or 14,000 trophies, counted from 2,005 random clans. All the numbers are in the post, with one link to my site at the end. Is this OK under rule 3? My account is new and doesn't have enough karma to post yet, so if it's OK, could you approve me? I can send you the draft first.
   ```

   (訳: クラロワの小さなファンサイト(無料・非公式)を運営しています。無作為に選んだ2,005クランから数えた、遊んでいるメンバーのトロフィーのグラフを投稿したいです。数字は全部投稿の中に入れ、最後に自分のサイトへのリンクを1つ付けます。規約の3番に照らして問題ないでしょうか。アカウントが新しくkarmaが足りないので、問題なければ承認していただけませんか。先に下書きをお見せできます)

4. **最初の投稿**: 出す直前に、`r/test`(試し書き用)に自分のサイトのURLだけを書き、シークレットウィンドウで見えるかを確かめる(`duckdns.org`のリンクが自動で消されるかが分かる)【助言】。出した後も、宣伝1件につき普段のコメントを10〜20件【助言】

## 英語とAI

- **新しいコミュニティに書く前に、規約に「AI」「LLM」「ChatGPT」が無いかを見る**。文までAIを禁じる所がある(`r/opensource`は、AIの訳も断っている)。`r/ClashRoyale`の規約はAIの絵だけ、`r/WindowsHelp`には無い
- 中身はユーザーが日本語で考え、Claudeは訳すだけにする。聞かれたら、英語は母語ではなく翻訳を使っていると正直に答える
- 人かどうかの確認や年齢の確認を求められたら、応じればよい【公式】
- 隠れたままなら、`r/WhatIsMyCQS`に投稿すると点数が分かるという解説がある(今も動くかは未確認)
