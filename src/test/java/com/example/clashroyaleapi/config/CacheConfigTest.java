package com.example.clashroyaleapi.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CacheConfigTest {

    /**
     * 一覧に無い名前は黙って既定(200件・2分)になる。対戦履歴(80件。9/21のFull GCを受けて絞った)の名前を片方だけ
     * 変えると上限が200件に戻っても気付けないので、@Cacheable の名前と一覧を突き合わせる。
     */
    @Test
    void Cacheableの名前はすべて個別の設定を持ち_使われない設定も無い() throws ClassNotFoundException {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter((reader, factory) -> true);
        Set<String> used = new TreeSet<>();
        for (BeanDefinition candidate : scanner.findCandidateComponents("com.example.clashroyaleapi")) {
            Class<?> type = Class.forName(candidate.getBeanClassName(), false, getClass().getClassLoader());
            for (Method method : type.getDeclaredMethods()) {
                Cacheable cacheable = AnnotatedElementUtils.findMergedAnnotation(method, Cacheable.class);
                if (cacheable != null) {
                    used.addAll(List.of(cacheable.cacheNames()));
                }
            }
        }
        assertEquals(new TreeSet<>(CacheConfig.SPECS.keySet()), used);
    }
}
