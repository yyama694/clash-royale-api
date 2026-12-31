package com.example.clashroyaleapi.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.time.LocalTime;

/**
 * トロフィーの分布とクラロワの人口のために、クランを無作為に選んで数える処理(ClanSampler)の設定。
 *
 * @param interval 1クランを取得する間隔。巡回(Crawler)とは別に公式APIを呼ぶので、詰めすぎない
 * @param startAt  毎日この時刻(UTC)に数え始める
 * @param clans    1日に調べるクランの数
 */
@Validated
@ConfigurationProperties(prefix = "clan-sample")
public record ClanSampleProperties(boolean enabled, @NotNull Duration interval, @NotNull LocalTime startAt,
                                   @Min(1) int clans) {
}
