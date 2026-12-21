package com.lcsk42.frameworks.starter.database.core.enums;

import com.lcsk42.frameworks.starter.database.core.annotation.Query;
import com.lcsk42.frameworks.starter.database.core.annotation.QueryIgnore;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DatabaseTypeTest {

    static class QueryHolder {
        @Query
        private String name;
        @Query(columns = {"a", "b"})
        @QueryIgnore
        private String ignored;
    }

    @Test
    void resolvesDatabaseTypeIgnoringCase() {
        assertThat(DatabaseType.from("MySQL")).isEqualTo(DatabaseType.MYSQL);
        assertThat(DatabaseType.from("postgresql")).isEqualTo(DatabaseType.POSTGRE_SQL);
        assertThat(DatabaseType.from("oracle")).isNull();
    }

    @Test
    void rendersFindInSetFunctionPerDatabase() {
        assertThat(DatabaseType.MYSQL.findInSet(1, "tags"))
                .isEqualTo("find_in_set('1', tags) <> 0");
        assertThat(DatabaseType.POSTGRE_SQL.findInSet(1, "tags"))
                .isEqualTo("(select position(',1,' in ','||tags||',')) <> 0");
    }

    @Test
    void queryAnnotationHasSensibleDefaults() throws Exception {
        Query query = QueryHolder.class.getDeclaredField("name").getAnnotation(Query.class);
        assertThat(query.columns()).isEmpty();
        assertThat(query.type()).isEqualTo(QueryType.EQ);
        assertThat(query.logicalRelation()).isEqualTo(LogicalRelation.OR);
        assertThat(QueryHolder.class.getDeclaredField("ignored")
                .isAnnotationPresent(QueryIgnore.class)).isTrue();
    }
}
