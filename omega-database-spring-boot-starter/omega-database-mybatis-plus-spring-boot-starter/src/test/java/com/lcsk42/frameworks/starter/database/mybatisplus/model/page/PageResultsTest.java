package com.lcsk42.frameworks.starter.database.mybatisplus.model.page;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lcsk42.frameworks.starter.convention.model.response.PageResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PageResultsTest {

    @Test
    void convertsMybatisPlusPageIntoPageResult() {
        Page<String> page = new Page<>(2, 20, 100);
        page.setRecords(List.of("a", "b"));

        PageResult<String> result = PageResults.of(page);
        assertThat(result.getCurrent()).isEqualTo(2);
        assertThat(result.getSize()).isEqualTo(20);
        assertThat(result.getTotal()).isEqualTo(100);
        assertThat(result.getRecords()).containsExactly("a", "b");

        PageResult<Integer> converted = PageResults.of(page, String::length);
        assertThat(converted.getRecords()).containsExactly(1, 1);
    }

    @Test
    void returnsEmptyPageResultForNullPage() {
        PageResult<String> result = PageResults.of((Page<String>) null);
        assertThat(result.getTotal()).isZero();
        assertThat(result.getRecords()).isEmpty();
    }
}
