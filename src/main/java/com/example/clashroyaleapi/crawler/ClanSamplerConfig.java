package com.example.clashroyaleapi.crawler;

import com.example.clashroyaleapi.client.ClashRoyaleApiClient;
import com.example.clashroyaleapi.config.ClanSampleProperties;
import com.example.clashroyaleapi.config.PlayerIndexProperties;
import com.example.clashroyaleapi.service.PlayerCensusService;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

import java.nio.file.Path;
import java.time.Clock;

/**
 * clan-sample.enabled=true のときだけ、クランを無作為に選んで数える。
 * 巡回と同じ共通のスレッドで動くので、一覧のファイルを読んでいる間に巡回が書き換えることはない。
 */
@Configuration
@ConditionalOnProperty(name = "clan-sample.enabled", havingValue = "true")
class ClanSamplerConfig implements SchedulingConfigurer {

    private final ClanSampler sampler;
    private final ClanSampleProperties properties;

    ClanSamplerConfig(ClashRoyaleApiClient apiClient, PlayerCensusService censusService,
            PlayerIndexProperties indexProperties, ClanSampleProperties properties) {
        this.properties = properties;
        this.sampler = new ClanSampler(apiClient, censusService,
                CrawlerConfig.clanQueueDir(Path.of(indexProperties.dir())), properties, Clock.systemUTC());
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        registrar.addFixedDelayTask(sampler::sampleNext, properties.interval());
    }
}
