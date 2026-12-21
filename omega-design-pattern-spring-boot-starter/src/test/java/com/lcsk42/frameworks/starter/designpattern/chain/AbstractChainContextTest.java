package com.lcsk42.frameworks.starter.designpattern.chain;

import com.lcsk42.frameworks.starter.core.ApplicationContextHolder;
import com.lcsk42.frameworks.starter.designpattern.exception.DesignPatternException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AbstractChainContextTest {

    private GenericApplicationContext context;

    @AfterEach
    void tearDown() {
        if (context != null) {
            context.close();
        }
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "applicationContext", null);
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "beanFactory", null);
    }

    static class RecordingHandler implements AbstractChainHandler<String> {
        private final String label;
        private final String handlerName;
        private final int order;
        private final List<String> records;

        RecordingHandler(String label, String handlerName, int order, List<String> records) {
            this.label = label;
            this.handlerName = handlerName;
            this.order = order;
            this.records = records;
        }

        @Override
        public void accept(String input) {
            records.add(label + ":" + input);
        }

        @Override
        public String getHandlerName() {
            return handlerName;
        }

        @Override
        public int getOrder() {
            return order;
        }
    }

    @Test
    void runsHandlersInOrderForMatchingName() throws Exception {
        List<String> records = new ArrayList<>();
        context = new GenericApplicationContext();
        context.registerBean("second", RecordingHandler.class,
                () -> new RecordingHandler("second", "chain", 2, records));
        context.registerBean("first", RecordingHandler.class,
                () -> new RecordingHandler("first", "chain", 1, records));
        context.refresh();
        ApplicationContextHolder holder = new ApplicationContextHolder();
        holder.setApplicationContext(context);
        holder.postProcessBeanFactory(context.getBeanFactory());

        AbstractChainContext<String> chainContext = new AbstractChainContext<>();
        chainContext.run();
        chainContext.accept("chain", "input");

        assertThat(records).containsExactly("first:input", "second:input");
        assertThatThrownBy(() -> chainContext.accept("missing", "input"))
                .isInstanceOf(DesignPatternException.class);
    }
}
