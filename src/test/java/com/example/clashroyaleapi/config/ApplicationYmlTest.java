package com.example.clashroyaleapi.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApplicationYmlTest {

    /** 使えるのに一覧に載っていない設定。画面で効いていることを確かめてから足す。 */
    private static final Set<String> USABLE_BUT_NOT_LISTED = Set.of("server.mime-mappings.webmanifest");

    /**
     * Spring Bootの設定の名前は、版を上げると変わることがある。古い名前は警告も出ずに無視されるだけなので、動かしても
     * 気付けない(公式APIへのタイムアウトが、2026-09-15から12-31まで効いていなかった)。
     */
    @Test
    void SpringBootの設定は_今の版で使える名前だけを使っている() throws IOException {
        Map<String, JsonNode> known = knownProperties();
        List<String> unusable = keys().stream()
                .filter(key -> key.startsWith("spring.") || key.startsWith("server.") || key.startsWith("logging."))
                .filter(key -> !isUsable(key, known))
                .sorted()
                .toList();
        assertEquals(List.of(), unusable);
    }

    private static boolean isUsable(String key, Map<String, JsonNode> known) {
        JsonNode property = known.get(key);
        return USABLE_BUT_NOT_LISTED.contains(key) || (property != null && !property.has("deprecation"));
    }

    private static Set<String> keys() {
        YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource("application.yml"));
        return yaml.getObject().stringPropertyNames();
    }

    /** 使っているjarに入っている、設定の名前の一覧(IDEの補完用)。名前が変わった設定には deprecation が付いている。 */
    private static Map<String, JsonNode> knownProperties() throws IOException {
        Map<String, JsonNode> known = new HashMap<>();
        JsonMapper mapper = new JsonMapper();
        for (URL url : Collections.list(ApplicationYmlTest.class.getClassLoader()
                .getResources("META-INF/spring-configuration-metadata.json"))) {
            try (InputStream in = url.openStream()) {
                for (JsonNode property : mapper.readTree(in).path("properties")) {
                    known.put(property.path("name").asString(), property);
                }
            }
        }
        return known;
    }
}
