package com.lcsk42.frameworks.starter.database.mybatisplus.config;

import com.baomidou.mybatisplus.core.incrementer.IdentifierGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MyBatisPlusIdGeneratorConfigurationTest {

    @Test
    void defaultGeneratorCreatesIdentifiers() {
        IdentifierGenerator generator =
                new MyBatisPlusIdGeneratorConfiguration.Default().identifierGenerator();
        assertThat(generator.nextId(new Object())).isNotNull();
    }

    @Test
    void customGeneratorFailsFastWhenNoBeanProvided() {
        assertThatThrownBy(
                () -> new MyBatisPlusIdGeneratorConfiguration.Custom().identifierGenerator())
                .isInstanceOf(NoSuchBeanDefinitionException.class);
    }

    @Test
    void propertiesDefineExpectedKeysAndDefaults() {
        assertThat(MybatisPlusProperties.PREFIX).isEqualTo("framework.database.mybatis-plus");
        assertThat(MybatisPlusProperties.MAPPER_PACKAGE)
                .isEqualTo("framework.database.mybatis-plus.mapper-package");
        assertThat(MybatisPlusProperties.ID_GENERATOR_TYPE)
                .isEqualTo("framework.database.mybatis-plus.id-generator.type");

        MybatisPlusProperties properties = new MybatisPlusProperties();
        assertThat(properties.isBlockAttackPluginEnabled()).isTrue();
        assertThat(properties.isOptimisticLockerEnabled()).isFalse();
        assertThat(properties.getPagination().getMaxLimit()).isEqualTo(-1L);
    }
}
