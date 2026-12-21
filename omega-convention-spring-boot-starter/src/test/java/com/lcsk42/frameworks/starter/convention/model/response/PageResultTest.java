package com.lcsk42.frameworks.starter.convention.model.response;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PageResultTest {

    @Test
    void threeArgConstructorPreservesFirstPageNumber() {
        PageResult<String> firstPage = new PageResult<>(1, 20, 100);
        assertThat(firstPage.getCurrent()).isEqualTo(1);
        assertThat(firstPage.getSize()).isEqualTo(20);
        assertThat(firstPage.getTotal()).isEqualTo(100);
        assertThat(firstPage.getRecords()).isEmpty();

        PageResult<String> thirdPage = new PageResult<>(3, 10);
        assertThat(thirdPage.getCurrent()).isEqualTo(3);
        assertThat(thirdPage.getSize()).isEqualTo(10);
        assertThat(thirdPage.getTotal()).isZero();
    }

    @Test
    void totalAndRecordsConstructorAndBuilderDefaults() {
        List<String> records = List.of("a", "b");
        PageResult<String> result = new PageResult<>(2, records);
        assertThat(result.getTotal()).isEqualTo(2);
        assertThat(result.getRecords()).containsExactly("a", "b");

        PageResult<String> built = PageResult.<String>builder().current(2).total(5).build();
        assertThat(built.getSize()).isEqualTo(10);
        assertThat(built.getRecords()).isEmpty();
    }
}
