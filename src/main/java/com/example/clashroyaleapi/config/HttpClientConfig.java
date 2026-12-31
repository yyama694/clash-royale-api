package com.example.clashroyaleapi.config;

import org.springframework.boot.http.client.JdkClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.autoconfigure.ClientHttpRequestFactoryBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.http.HttpClient;

/**
 * 外への通信をHTTP/1.1にする。JDKのHttpClientは既定でHTTP/2を使い、同じ相手への通信を1本の接続にまとめるが、
 * 公式APIが1本で同時に受け付けるのは128件まで。応答が遅れて溜まると、超えた分は送る前に "too many concurrent streams" で失敗し、
 * 公式APIが動いていても「接続できませんでした」の画面になる(2026-12-26〜30に11回起きた)。
 */
@Configuration
public class HttpClientConfig {

    @Bean
    ClientHttpRequestFactoryBuilderCustomizer<JdkClientHttpRequestFactoryBuilder> http11() {
        return builder -> builder.withHttpClientCustomizer(client -> client.version(HttpClient.Version.HTTP_1_1));
    }
}
