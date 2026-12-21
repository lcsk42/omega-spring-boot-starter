package com.lcsk42.frameworks.starter.database.mybatisplus.util;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lcsk42.frameworks.starter.database.core.annotation.Query;
import com.lcsk42.frameworks.starter.database.core.annotation.QueryIgnore;
import com.lcsk42.frameworks.starter.database.core.enums.LogicalRelation;
import com.lcsk42.frameworks.starter.database.core.enums.QueryType;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QueryWrapperHelperTest {

    public static class UserQuery {
        public String name;
        public Integer age;
        @Query(type = QueryType.GE)
        public Integer minAge;
        @Query(type = QueryType.BETWEEN)
        public Integer[] range;
        @Query(type = QueryType.IN)
        public List<Integer> ids;
        @Query(type = QueryType.IS_NULL)
        public String deletedAt;
        @Query(columns = {"name", "nickname"}, type = QueryType.LIKE,
                logicalRelation = LogicalRelation.AND)
        public String keyword;
        @Query(columns = {"name", "nickname"}, type = QueryType.EQ,
                logicalRelation = LogicalRelation.OR)
        public String keywordOr;
        @QueryIgnore
        public String ignored;
    }

    @Test
    void returnsEmptyWrapperForNullQuery() {
        QueryWrapper<Object> wrapper = QueryWrapperHelper.build(null);
        assertThat(wrapper.getSqlSegment()).isEmpty();
        assertThat(wrapper.getParamNameValuePairs()).isEmpty();
    }

    @Test
    void buildsEqualityAndAnnotatedQueryConditions() {
        UserQuery query = new UserQuery();
        query.name = "alice";
        query.age = 18;
        query.minAge = 20;
        query.range = new Integer[] {1, 5};
        query.ids = List.of(1, 2, 3);
        query.deletedAt = "1";
        query.keyword = "abc";
        query.ignored = "must-be-ignored";

        QueryWrapper<Object> wrapper = QueryWrapperHelper.build(query);
        String sql = wrapper.getSqlSegment();
        assertThat(sql).contains("name", "age", "min_age", "BETWEEN", "IN", "IS NULL", "LIKE");
        assertThat(wrapper.getParamNameValuePairs().values()).contains("alice", 18, 20, 1, 5,
                2, 3, "%abc%");
        assertThat(wrapper.getParamNameValuePairs().values()).doesNotContain("must-be-ignored");
    }

    @Test
    void supportsMultiColumnOrConditions() {
        UserQuery query = new UserQuery();
        query.keywordOr = "value";
        QueryWrapper<Object> wrapper = QueryWrapperHelper.build(query);
        String sql = wrapper.getSqlSegment();
        assertThat(sql).contains("name", "nickname", "OR");
        assertThat(wrapper.getParamNameValuePairs().values()).contains("value");
    }

    @Test
    void appliesSortAndConvertsCamelCaseToUnderline() {
        UserQuery query = new UserQuery();
        query.name = "alice";
        QueryWrapper<Object> wrapper = QueryWrapperHelper.build(query,
                Sort.by(Sort.Order.desc("createTime")));
        assertThat(wrapper.getSqlSegment()).contains("ORDER BY create_time DESC");
        assertThat(QueryWrapperHelper.toUnderlineCase("createTime")).isEqualTo("create_time");
        assertThat(QueryWrapperHelper.isArray(new String[] {"a"})).isTrue();
        assertThat(QueryWrapperHelper.isArray("a")).isFalse();
        assertThatThrownBy(() -> QueryWrapperHelper.build(query,
                Sort.by(Sort.Order.asc("x; drop table user"))))
                .isInstanceOf(IllegalStateException.class);
    }
}
