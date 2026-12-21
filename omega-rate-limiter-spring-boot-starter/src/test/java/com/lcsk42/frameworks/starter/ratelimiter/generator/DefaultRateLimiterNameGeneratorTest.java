package com.lcsk42.frameworks.starter.ratelimiter.generator;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

class DefaultRateLimiterNameGeneratorTest {

    static class Target {
        public void primitive(int value) {}

        public void reference(String value, int[] numbers) {}
    }

    @Test
    void generatesMethodSignatureNameAndCachesIt() throws Exception {
        DefaultRateLimiterNameGenerator generator = new DefaultRateLimiterNameGenerator();
        Method primitive = Target.class.getDeclaredMethod("primitive", int.class);
        Method reference = Target.class.getDeclaredMethod("reference", String.class, int[].class);

        String primitiveName = generator.generate(new Target(), primitive);
        assertThat(primitiveName).contains(Target.class.getName(), ".primitive(")
                .endsWith(")");
        assertThat(generator.generate(new Target(), primitive)).isEqualTo(primitiveName);

        String referenceName = generator.generate(new Target(), reference);
        assertThat(referenceName).contains(".reference(")
                .contains("java.lang.String;", "[");
        assertThat(generator.nameMap).containsKey(primitive);
    }
}
