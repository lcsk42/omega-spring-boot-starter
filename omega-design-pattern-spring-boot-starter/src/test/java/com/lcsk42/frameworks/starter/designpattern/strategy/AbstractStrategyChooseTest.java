package com.lcsk42.frameworks.starter.designpattern.strategy;

import com.lcsk42.frameworks.starter.core.ApplicationContextHolder;
import com.lcsk42.frameworks.starter.core.init.ApplicationInitializingEvent;
import com.lcsk42.frameworks.starter.designpattern.exception.DesignPatternException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AbstractStrategyChooseTest {

    private GenericApplicationContext context;

    @AfterEach
    void tearDown() {
        if (context != null) {
            context.close();
        }
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "applicationContext", null);
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "beanFactory", null);
    }

    static class TestStrategy implements AbstractExecuteStrategy<String, String> {
        private final String name;
        private final String pattern;
        private final AtomicReference<String> accepted;

        TestStrategy(String name, String pattern, AtomicReference<String> accepted) {
            this.name = name;
            this.pattern = pattern;
            this.accepted = accepted;
        }

        @Override
        public String getStrategyName() {
            return name;
        }

        @Override
        public String getPatternMatchKey() {
            return pattern;
        }

        @Override
        public void accept(String input) {
            accepted.set(name + ":" + input);
        }

        @Override
        public String apply(String input) {
            return name + ":" + input;
        }
    }

    @Test
    void registersAndChoosesStrategiesByNameAndPattern() {
        AtomicReference<String> accepted = new AtomicReference<>();
        context = new GenericApplicationContext();
        context.registerBean("exact", TestStrategy.class,
                () -> new TestStrategy("exact", null, accepted));
        context.registerBean("pattern", TestStrategy.class,
                () -> new TestStrategy("pattern", "user-.*", accepted));
        context.refresh();
        registerContextHolder(context);

        AbstractStrategyChoose choose = new AbstractStrategyChoose();
        choose.onApplicationEvent(new ApplicationInitializingEvent(this));

        choose.chooseAndAccept("exact", "payload");
        assertThat(accepted).hasValue("exact:payload");
        String applied = choose.chooseAndApply("exact", "x");
        assertThat(applied).isEqualTo("exact:x");
        @SuppressWarnings("rawtypes")
        AbstractExecuteStrategy patternStrategy = choose.chooseStrategy("user-create", true);
        Object patternApplied = patternStrategy.apply("x");
        assertThat(patternApplied).isEqualTo("pattern:x");
        assertThat(choose.chooseStrategy("exact", false).getStrategyName()).isEqualTo("exact");
        assertThatThrownBy(() -> choose.chooseStrategy("missing", false))
                .isInstanceOf(DesignPatternException.class)
                .hasMessageContaining("Strategy Undefined");
    }

    @Test
    void rejectsDuplicateStrategyNames() {
        context = new GenericApplicationContext();
        context.registerBean("one", TestStrategy.class,
                () -> new TestStrategy("dup", null, new AtomicReference<>()));
        context.registerBean("two", TestStrategy.class,
                () -> new TestStrategy("dup", null, new AtomicReference<>()));
        context.refresh();
        registerContextHolder(context);

        AbstractStrategyChoose choose = new AbstractStrategyChoose();
        assertThatThrownBy(() -> choose.onApplicationEvent(new ApplicationInitializingEvent(this)))
                .isInstanceOf(DesignPatternException.class)
                .hasMessageContaining("Duplicate Execution Strategy");
    }

    private static void registerContextHolder(GenericApplicationContext ctx) {
        ApplicationContextHolder holder = new ApplicationContextHolder();
        holder.setApplicationContext(ctx);
        holder.postProcessBeanFactory(ctx.getBeanFactory());
    }
}
