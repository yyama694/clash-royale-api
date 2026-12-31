package com.example.clashroyaleapi.domain;

import java.time.LocalDate;

/**
 * 無作為に選んだクランで、メンバーを数えた1日分の標本。トロフィーの分布とクラロワの人口の元になる。
 * 人数だけを持ち、誰だったか・どのクランだったかは残さない。
 *
 * @param date          数え始めた日(UTC)
 * @param knownClans    選ぶ元にした、巡回で見つけたクランの数(重複を除いた推計)
 * @param clans         調べたクランの数。解散したクランも、0人のクランとして入れる
 * @param activeInDay   24時間以内にゲームを開いた人数
 * @param activeInMonth 30日以内にゲームを開いた人数
 * @param activeSquares クランごとの「7日以内にゲームを開いた人数」の2乗の合計。標本の誤差を出すのに使う
 * @param members       メンバー全員の、トロフィーごとの人数
 * @param active        そのうち、7日以内にゲームを開いた人
 */
public record ClanSample(LocalDate date, long knownClans, int clans, long activeInDay, long activeInMonth,
        long activeSquares, TrophyHistogram members, TrophyHistogram active) {
}
