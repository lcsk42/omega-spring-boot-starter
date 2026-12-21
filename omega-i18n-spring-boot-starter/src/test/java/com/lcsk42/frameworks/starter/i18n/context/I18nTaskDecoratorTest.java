package com.lcsk42.frameworks.starter.i18n.context;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;

import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class I18nTaskDecoratorTest {

    private ExecutorService executor;

    @AfterEach
    void tearDown() {
        if (executor != null) {
            executor.shutdownNow();
        }
        I18nContext.clear();
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void propagatesCapturedLocaleToWorkerThreadAndRestoresIt() throws Exception {
        executor = Executors.newSingleThreadExecutor();
        CountDownLatch warmup = new CountDownLatch(1);
        executor.submit(warmup::countDown);
        assertThat(warmup.await(2, TimeUnit.SECONDS)).isTrue();

        I18nContext.setLocale(Locale.US);
        AtomicReference<Locale> observed = new AtomicReference<>();
        CountDownLatch executed = new CountDownLatch(1);
        Runnable decorated = new I18nTaskDecorator().decorate(() -> {
            observed.set(I18nContext.getLocale());
            executed.countDown();
        });
        executor.submit(decorated);
        assertThat(executed.await(2, TimeUnit.SECONDS)).isTrue();
        assertThat(observed.get()).isEqualTo(Locale.US);

        AtomicReference<Locale> after = new AtomicReference<>();
        CountDownLatch afterLatch = new CountDownLatch(1);
        executor.submit(() -> {
            after.set(I18nContext.getContextLocale());
            afterLatch.countDown();
        });
        assertThat(afterLatch.await(2, TimeUnit.SECONDS)).isTrue();
        assertThat(after.get()).isNull();
    }

    @Test
    void propagatesLocaleFromLocaleContextHolderWhenNoExplicitContext() throws Exception {
        executor = Executors.newSingleThreadExecutor();
        CountDownLatch warmup = new CountDownLatch(1);
        executor.submit(warmup::countDown);
        assertThat(warmup.await(2, TimeUnit.SECONDS)).isTrue();

        LocaleContextHolder.setLocale(Locale.SIMPLIFIED_CHINESE);
        AtomicReference<Locale> observed = new AtomicReference<>();
        CountDownLatch executed = new CountDownLatch(1);
        executor.submit(new I18nTaskDecorator().decorate(() -> {
            observed.set(I18nContext.getLocale());
            executed.countDown();
        }));
        assertThat(executed.await(2, TimeUnit.SECONDS)).isTrue();
        assertThat(observed.get()).isEqualTo(Locale.SIMPLIFIED_CHINESE);
    }
}
