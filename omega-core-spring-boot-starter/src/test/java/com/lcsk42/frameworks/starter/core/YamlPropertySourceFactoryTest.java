package com.lcsk42.frameworks.starter.core;

import org.junit.jupiter.api.Test;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.support.EncodedResource;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class YamlPropertySourceFactoryTest {

    private static EncodedResource yamlResource(String content) {
        ByteArrayResource resource =
                new ByteArrayResource(content.getBytes(StandardCharsets.UTF_8)) {
                    @Override
                    public String getFilename() {
                        return "test.yml";
                    }
                };
        return new EncodedResource(resource);
    }

    @Test
    void loadsFirstYamlDocument() throws Exception {
        YamlPropertySourceFactory factory = new YamlPropertySourceFactory();
        PropertySource<?> source = factory.createPropertySource("test",
                yamlResource("demo:\n  value: 42\n  name: omega\n"));
        assertThat(source.getProperty("demo.value")).isEqualTo(42);
        assertThat(source.getProperty("demo.name")).isEqualTo("omega");
    }

    @Test
    void onlyUsesFirstDocumentWhenMultipleDocumentsExist() throws Exception {
        YamlPropertySourceFactory factory = new YamlPropertySourceFactory();
        PropertySource<?> source = factory.createPropertySource("test",
                yamlResource("first: 1\n---\nsecond: 2\n"));
        assertThat(source.getProperty("first")).isEqualTo(1);
        assertThat(source.getProperty("second")).isNull();
    }

    @Test
    void throwsWhenYamlHasNoPropertySources() {
        YamlPropertySourceFactory factory = new YamlPropertySourceFactory();
        assertThatThrownBy(
                () -> factory.createPropertySource("test", yamlResource("")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No YAML property sources loaded");
    }
}
