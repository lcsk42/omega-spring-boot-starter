package com.lcsk42.frameworks.starter.common.threadpool.build;

import org.junit.jupiter.api.Test;

import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ThreadPoolBuilderTest {

    @Test
    void buildsAndExecutesTasksWithConfiguredThreadFactory() throws Exception {
        ThreadPoolExecutor executor = ThreadPoolBuilder.builder()
                .threadFactory("omega-test-", true)
                .corePoolSize(1)
                .maximumPoolSize(2)
                .workQueue(new LinkedBlockingQueue<>(4))
                .build();
        try {
            Future<String> future = executor.submit(
                    (java.util.concurrent.Callable<String>) () -> Thread.currentThread().getName());
            assertThat(future.get()).startsWith("omega-test-");
            assertThat(executor.getCorePoolSize()).isEqualTo(1);
            assertThat(executor.getMaximumPoolSize()).isEqualTo(2);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void adjustsCorePoolSizeAndValidatesArguments() {
        ThreadPoolExecutor executor = ThreadPoolBuilder.builder()
                .threadFactory("omega-test-", true)
                .corePoolSize(4)
                .maximumPoolSize(1)
                .build();
        try {
            assertThat(executor.getCorePoolSize()).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }

        assertThatThrownBy(() -> ThreadPoolBuilder.builder().corePoolSize(-1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ThreadPoolBuilder.builder().maximumPoolSize(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ThreadPoolBuilder.builder().build())
                .isInstanceOf(IllegalArgumentException.class);
    }
}
