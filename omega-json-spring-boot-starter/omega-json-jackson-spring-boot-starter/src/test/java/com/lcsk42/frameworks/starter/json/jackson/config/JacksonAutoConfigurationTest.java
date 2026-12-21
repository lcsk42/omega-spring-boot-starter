package com.lcsk42.frameworks.starter.json.jackson.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lcsk42.frameworks.starter.convention.enums.BaseEnum;
import com.lcsk42.frameworks.starter.json.core.enums.BigNumberSerializeMode;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.math.BigInteger;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JacksonAutoConfigurationTest {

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

    static class Holder {
        public Status status;
        public List<Status> statuses;
        public LocalDateTime time;
    }

    private ObjectMapper mapper(BigNumberSerializeMode mode) {
        JsonJacksonProperties properties = new JsonJacksonProperties();
        properties.setBigNumberSerializeMode(mode);
        JacksonAutoConfiguration configuration = new JacksonAutoConfiguration(properties);
        Jackson2ObjectMapperBuilder builder = Jackson2ObjectMapperBuilder.json();
        configuration.jackson2ObjectMapperBuilderCustomizer().customize(builder);
        return builder.build();
    }

    @Test
    void serializesAndDeserializesBaseEnumInFieldsCollectionsAndTopLevel() throws Exception {
        ObjectMapper objectMapper = mapper(BigNumberSerializeMode.FLEXIBLE);
        Holder holder = new Holder();
        holder.status = Status.ACTIVE;
        holder.statuses = List.of(Status.ACTIVE, Status.DISABLED);
        holder.time = LocalDateTime.of(2024, 1, 2, 3, 4, 5);

        JsonNode json = objectMapper.readTree(objectMapper.writeValueAsString(holder));
        assertThat(json.get("status").asInt()).isEqualTo(1);
        assertThat(json.get("statuses").get(0).asInt()).isEqualTo(1);
        assertThat(json.get("statuses").get(1).asInt()).isZero();
        assertThat(json.get("time").asText()).isEqualTo("2024-01-02T03:04:05");

        Holder parsed = objectMapper.readValue(
                "{\"status\":1,\"statuses\":[1,0],\"time\":\"2024-01-02T03:04:05\"}",
                Holder.class);
        assertThat(parsed.status).isEqualTo(Status.ACTIVE);
        assertThat(parsed.statuses).containsExactly(Status.ACTIVE, Status.DISABLED);
        assertThat(parsed.time).isEqualTo(LocalDateTime.of(2024, 1, 2, 3, 4, 5));
        assertThat(objectMapper.readValue("1", Status.class)).isEqualTo(Status.ACTIVE);
        assertThat(objectMapper.readValue("9", Status.class)).isNull();
    }

    @Test
    void flexibleBigNumberSerializationProtectsUnsafeValues() throws Exception {
        ObjectMapper objectMapper = mapper(BigNumberSerializeMode.FLEXIBLE);
        assertThat(objectMapper.writeValueAsString(42L)).isEqualTo("42");
        assertThat(objectMapper.writeValueAsString(9007199254740991L))
                .isEqualTo("9007199254740991");
        assertThat(objectMapper.writeValueAsString(9007199254740992L))
                .isEqualTo("\"9007199254740992\"");
        assertThat(objectMapper.writeValueAsString(Long.MAX_VALUE))
                .isEqualTo("\"9223372036854775807\"");
        assertThat(objectMapper.writeValueAsString(new BigInteger("9007199254740992")))
                .isEqualTo("\"9007199254740992\"");
        assertThat(objectMapper.writeValueAsString(BigInteger.TEN)).isEqualTo("10");
    }

    @Test
    void toStringAndNoOperationModesRespectConfiguration() throws Exception {
        ObjectMapper toStringMapper = mapper(BigNumberSerializeMode.TO_STRING);
        assertThat(toStringMapper.writeValueAsString(42L)).isEqualTo("\"42\"");

        ObjectMapper noOperationMapper = mapper(BigNumberSerializeMode.NO_OPERATION);
        assertThat(noOperationMapper.writeValueAsString(42L)).isEqualTo("42");
        assertThat(noOperationMapper.writeValueAsString(Long.MAX_VALUE))
                .isEqualTo("9223372036854775807");
    }
}
