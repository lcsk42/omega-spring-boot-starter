package com.lcsk42.frameworks.starter.core;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApplicationContextHolderTest {

    private GenericApplicationContext context;

    @AfterEach
    void tearDown() {
        if (context != null) {
            context.close();
        }
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "applicationContext", null);
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "beanFactory", null);
    }

    private void initContext() {
        context = new GenericApplicationContext();
        context.getEnvironment().getPropertySources()
                .addFirst(new MapPropertySource("test", Map.of("demo.key", "value",
                        "demo.number", "42")));
        context.registerBean("demoBean", String.class, () -> "hello");
        context.refresh();
        ApplicationContextHolder holder = new ApplicationContextHolder();
        holder.setApplicationContext(context);
        holder.postProcessBeanFactory(context.getBeanFactory());
    }

    @Test
    void getPropertyReturnsDefaultsWhenContextIsMissing() {
        assertThat(ApplicationContextHolder.getProperty("demo.key")).isNull();
        assertThat(ApplicationContextHolder.getProperty("demo.key", "default"))
                .isEqualTo("default");
        assertThat(ApplicationContextHolder.getProperty("demo.number", Integer.class, 7))
                .isEqualTo(7);
        assertThat(ApplicationContextHolder.getInstance()).isNull();
        assertThatThrownBy(ApplicationContextHolder::getBeanFactory)
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    void resolvesBeansAndPropertiesAfterContextInitialized() {
        initContext();

        assertThat(ApplicationContextHolder.getBean(String.class)).isEqualTo("hello");
        assertThat(ApplicationContextHolder.getBean("demoBean", String.class)).isEqualTo("hello");
        assertThat(ApplicationContextHolder.getBeansOfType(String.class))
                .containsEntry("demoBean", "hello");
        assertThat(ApplicationContextHolder.getProperty("demo.key")).isEqualTo("value");
        assertThat(ApplicationContextHolder.getProperty("missing", "fallback"))
                .isEqualTo("fallback");
        assertThat(ApplicationContextHolder.getProperty("demo.number", Integer.class, 0))
                .isEqualTo(42);
        assertThat(ApplicationContextHolder.getInstance()).isSameAs(context);
    }
}
