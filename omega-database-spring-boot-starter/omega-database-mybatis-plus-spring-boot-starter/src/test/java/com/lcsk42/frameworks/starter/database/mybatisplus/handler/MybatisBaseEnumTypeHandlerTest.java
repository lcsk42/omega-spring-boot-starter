package com.lcsk42.frameworks.starter.database.mybatisplus.handler;

import com.lcsk42.frameworks.starter.convention.enums.BaseEnum;
import org.apache.ibatis.type.JdbcType;
import org.junit.jupiter.api.Test;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MybatisBaseEnumTypeHandlerTest {

    enum Status implements BaseEnum<Integer> {
        DISABLED(0, "禁用"),
        ACTIVE(1, "启用");

        private final Integer value;
        private final String description;

        Status(Integer value, String description) {
            this.value = value;
            this.description = description;
        }

        @Override
        public Integer getValue() {
            return value;
        }

        @Override
        public String getDescription() {
            return description;
        }
    }

    enum Plain {
        A, B
    }

    @Test
    void identifiesSupportedEnumTypes() {
        assertThat(MybatisBaseEnumTypeHandler.isMpEnums(Status.class)).isTrue();
        assertThat(MybatisBaseEnumTypeHandler.isMpEnums(Plain.class)).isFalse();
        assertThat(MybatisBaseEnumTypeHandler.isMpEnums(String.class)).isFalse();
        assertThat(MybatisBaseEnumTypeHandler.findEnumValueFieldName(Status.class)).isEmpty();
    }

    @Test
    void writesEnumValueAndReadsFromResultSet() throws Exception {
        MybatisBaseEnumTypeHandler<Status> handler =
                new MybatisBaseEnumTypeHandler<>(Status.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        handler.setNonNullParameter(ps, 1, Status.ACTIVE, null);
        verify(ps).setObject(1, 1);

        handler.setNonNullParameter(ps, 1, Status.DISABLED, JdbcType.VARCHAR);
        verify(ps).setObject(1, 0, JdbcType.VARCHAR.TYPE_CODE);

        ResultSet rs = mock(ResultSet.class);
        when(rs.getObject("status", Integer.class)).thenReturn(1);
        when(rs.wasNull()).thenReturn(false);
        assertThat(handler.getNullableResult(rs, "status")).isEqualTo(Status.ACTIVE);

        when(rs.getObject(2, Integer.class)).thenReturn(9);
        assertThat(handler.getNullableResult(rs, 2)).isNull();

        when(rs.getObject(3, Integer.class)).thenReturn(null);
        assertThat(handler.getNullableResult(rs, 3)).isNull();

        CallableStatement cs = mock(CallableStatement.class);
        when(cs.getObject(1, Integer.class)).thenReturn(0);
        when(cs.wasNull()).thenReturn(false);
        assertThat(handler.getNullableResult(cs, 1)).isEqualTo(Status.DISABLED);
    }

    @Test
    void compositeHandlerDelegatesToBaseEnumOrDefaultEnumHandler() throws Exception {
        CompositeBaseEnumTypeHandler<Status> baseHandler =
                new CompositeBaseEnumTypeHandler<>(Status.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        baseHandler.setParameter(ps, 1, Status.ACTIVE, null);
        verify(ps).setObject(1, 1);

        ResultSet rs = mock(ResultSet.class);
        when(rs.getObject("status", Integer.class)).thenReturn(1);
        when(rs.wasNull()).thenReturn(false);
        assertThat(baseHandler.getResult(rs, "status")).isEqualTo(Status.ACTIVE);

        CompositeBaseEnumTypeHandler<Plain> plainHandler =
                new CompositeBaseEnumTypeHandler<>(Plain.class);
        PreparedStatement plainPs = mock(PreparedStatement.class);
        plainHandler.setParameter(plainPs, 1, Plain.A, null);
        verify(plainPs).setString(1, "A");
    }
}
