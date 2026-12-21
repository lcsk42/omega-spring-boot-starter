package com.lcsk42.frameworks.starter.database.mybatisflex.config;

import com.lcsk42.frameworks.starter.core.YamlPropertySourceFactory;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.EncodedResource;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class MybatisFlexConfigurationTest {

    @Test
    void registersAutoConfigurationInImportsFile() throws Exception {
        try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream(
                "META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports")) {
            assertThat(inputStream).isNotNull();
            String content = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            assertThat(content).contains(MyBatisFlexAutoConfiguration.class.getName());
            assertThat(content).doesNotContain(MybatisFlexProperties.class.getName());
        }
        assertThat(MyBatisFlexAutoConfiguration.class.isAnnotationPresent(AutoConfiguration.class))
                .isTrue();
    }

    @Test
    void loadsDefaultYamlConfiguration() throws Exception {
        YamlPropertySourceFactory factory = new YamlPropertySourceFactory();
        PropertySource<?> source = factory.createPropertySource("mybatis-flex",
                new EncodedResource(new ClassPathResource("default-data-mybatis-flex.yml")));
        assertThat(source.getProperty("mybatis-flex.global-config.print-banner"))
                .isEqualTo(false);
    }

    @Test
    void propertiesCarryExpectedPrefix() {
        assertThat(MybatisFlexProperties.PREFIX).isEqualTo("framework.database.mybatis-flex");
        assertThat(MybatisFlexProperties.MAPPER_PACKAGE)
                .isEqualTo("framework.database.mybatis-flex.mapper-package");
        assertThat(MybatisFlexProperties.ID_GENERATOR_TYPE)
                .isEqualTo("framework.database.mybatis-flex.id-generator.type");
    }
}
