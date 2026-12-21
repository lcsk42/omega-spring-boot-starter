package com.lcsk42.frameworks.starter.core.init;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationContext;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class ApplicationContentPostProcessorTest {

    @Test
    void publishesInitializingEventOnlyOnce() {
        ApplicationContext context = mock(ApplicationContext.class);
        ApplicationContentPostProcessor processor =
                new ApplicationContentPostProcessor(context);
        ApplicationReadyEvent event = mock(ApplicationReadyEvent.class);

        processor.onApplicationEvent(event);
        processor.onApplicationEvent(event);

        verify(context, times(1)).publishEvent(any(ApplicationInitializingEvent.class));
    }
}
