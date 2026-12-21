package com.lcsk42.frameworks.starter.database.core.enums;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class QueryAnnotationTest {

    @Test
    void enumValuesCoverSupportedQueryTypes() {
        assertThat(QueryType.values()).contains(QueryType.EQ, QueryType.NE, QueryType.BETWEEN,
                QueryType.LIKE, QueryType.IN, QueryType.NOT_IN, QueryType.IS_NULL,
                QueryType.IS_NOT_NULL);
        assertThat(LogicalRelation.values()).containsExactly(LogicalRelation.AND,
                LogicalRelation.OR, LogicalRelation.NOT);
    }
}
