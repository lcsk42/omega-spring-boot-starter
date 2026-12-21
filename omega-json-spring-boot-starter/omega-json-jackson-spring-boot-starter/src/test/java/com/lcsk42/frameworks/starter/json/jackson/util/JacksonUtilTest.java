package com.lcsk42.frameworks.starter.json.jackson.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lcsk42.frameworks.starter.core.ApplicationContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JacksonUtilTest {

    private GenericApplicationContext context;

    static class Demo {
        public String name;
        public int count;

        Demo() {}

        Demo(String name, int count) {
            this.name = name;
            this.count = count;
        }
    }

    @BeforeEach
    void setUp() {
        context = new GenericApplicationContext();
        context.getBeanFactory().registerSingleton("objectMapper", new ObjectMapper());
        context.refresh();
        ApplicationContextHolder holder = new ApplicationContextHolder();
        holder.setApplicationContext(context);
        holder.postProcessBeanFactory(context.getBeanFactory());
    }

    @AfterEach
    void tearDown() {
        context.close();
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "applicationContext", null);
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "beanFactory", null);
    }

    @Test
    void supportsSerializationAndDeserialization() {
        assertThat(JacksonUtil.toJSON(null)).isNull();
        assertThat(JacksonUtil.toJSON("plain")).isEqualTo("plain");

        String json = JacksonUtil.toJSON(new Demo("omega", 2));
        assertThat(json).contains("\"name\":\"omega\"").contains("\"count\":2");
        Demo demo = JacksonUtil.toBean(json, Demo.class);
        assertThat(demo.name).isEqualTo("omega");
        assertThat(demo.count).isEqualTo(2);

        assertThat(JacksonUtil.toBean("", Demo.class)).isNull();
        Map<String, Integer> map = JacksonUtil.toBean("{\"a\":1}",
                new TypeReference<>() {});
        assertThat(map).containsEntry("a", 1);
    }

    @Test
    void supportsJsonChecksSearchAndConversion() {
        assertThat(JacksonUtil.isJson("{\"a\":1}")).isTrue();
        assertThat(JacksonUtil.isJson("not-json")).isFalse();
        assertThat(JacksonUtil.isJsonArray("[1,2]")).isTrue();
        assertThat(JacksonUtil.isJsonArray("{\"a\":1}")).isFalse();

        String json = "{\"items\":[{\"name\":\"a\"},{\"name\":\"b\"}]}";
        assertThat(JacksonUtil.findText(json, "name")).containsExactly("a", "b");
        assertThat(JacksonUtil.find(json, "name")).isEqualTo("a");
        assertThat(JacksonUtil.toTree(json).get("items").isArray()).isTrue();
        assertThat(JacksonUtil.toPrettyJson(json)).contains("\n");
        assertThat(JacksonUtil.convert(Map.of("name", "x", "count", 3), Demo.class).name)
                .isEqualTo("x");
        assertThat(JacksonUtil.getObjectMapper()).isNotNull();
    }

    @Test
    void jsonBuilderCreatesObjectNodes() {
        JsonNode node = JSONBuilder.builder()
                .put("name", "omega")
                .put("count", 3)
                .put("enabled", true)
                .build();
        assertThat(node.get("name").asText()).isEqualTo("omega");
        assertThat(node.get("count").asInt()).isEqualTo(3);
        assertThat(node.get("enabled").asBoolean()).isTrue();
        assertThat(JSONBuilder.builder().put("list", (JsonNode) null).build().has("list"))
                .isFalse();
    }
}
