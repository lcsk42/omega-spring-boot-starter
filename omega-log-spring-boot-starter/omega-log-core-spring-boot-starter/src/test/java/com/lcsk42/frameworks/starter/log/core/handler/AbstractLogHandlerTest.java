package com.lcsk42.frameworks.starter.log.core.handler;

import com.lcsk42.frameworks.starter.log.core.annotation.Log;
import com.lcsk42.frameworks.starter.log.core.enums.Include;
import com.lcsk42.frameworks.starter.log.core.model.LogRecord;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class AbstractLogHandlerTest {

    private final AbstractLogHandler handler = new AbstractLogHandler() {};

    @Log("create user")
    @Tag(name = "用户管理")
    static class SampleController {
        @Log(value = "create", module = "user", includes = {Include.DESCRIPTION, Include.MODULE})
        public void create() {}

        @Operation(summary = "operation summary")
        public void operation() {}

        public void plain() {}

        @Hidden
        public void hidden() {}

        @Log(ignore = true)
        public void ignored() {}

        @Log
        public void defaultLog() {}
    }

    static class OverriddenController {
        @Log(value = "method module", module = "method")
        public void method() {}
    }

    private LogRecord emptyRecord() {
        return new LogRecord(Instant.now(), null, null, Duration.ZERO);
    }

    @Test
    void decidesWhetherToRecordBasedOnAnnotations() throws Exception {
        assertThat(handler.isRecord(SampleController.class.getDeclaredMethod("create"),
                SampleController.class)).isTrue();
        assertThat(handler.isRecord(SampleController.class.getDeclaredMethod("plain"),
                SampleController.class)).isFalse();
        assertThat(handler.isRecord(SampleController.class.getDeclaredMethod("hidden"),
                SampleController.class)).isFalse();
        assertThat(handler.isRecord(SampleController.class.getDeclaredMethod("ignored"),
                SampleController.class)).isFalse();
    }

    @Test
    void mergesMethodAndClassLevelIncludesAndExcludes() throws Exception {
        Method create = SampleController.class.getDeclaredMethod("create");
        Set<Include> includes = handler.getIncludes(Set.of(Include.REQUEST_HEADERS),
                create, SampleController.class);
        assertThat(includes).contains(Include.REQUEST_HEADERS, Include.DESCRIPTION,
                Include.MODULE);

        @Log(excludes = Include.REQUEST_PARAM)
        class Excluding {
        }
        Set<Include> excluded = handler.getIncludes(
                Set.of(Include.REQUEST_PARAM, Include.REQUEST_BODY),
                SampleController.class.getDeclaredMethod("defaultLog"), Excluding.class);
        assertThat(excluded).doesNotContain(Include.REQUEST_PARAM);
    }

    @Test
    void fillsDescriptionAndModuleFromAnnotationOrSwagger() throws Exception {
        Method create = SampleController.class.getDeclaredMethod("create");
        LogRecord record = emptyRecord();
        handler.logDescription(record, create);
        handler.logModule(record, create, SampleController.class);
        assertThat(record.getDescription()).isEqualTo("create");
        assertThat(record.getModule()).isEqualTo("user");

        Method operation = SampleController.class.getDeclaredMethod("operation");
        LogRecord operationRecord = emptyRecord();
        handler.logDescription(operationRecord, operation);
        handler.logModule(operationRecord, operation, SampleController.class);
        assertThat(operationRecord.getDescription()).isEqualTo("operation summary");
        assertThat(operationRecord.getModule()).isEqualTo("用户管理");

        Method defaultLog = SampleController.class.getDeclaredMethod("defaultLog");
        LogRecord fallback = emptyRecord();
        handler.logDescription(fallback, defaultLog);
        handler.logModule(fallback, defaultLog, SampleController.class);
        assertThat(fallback.getDescription()).isNotBlank();
        assertThat(fallback.getModule()).isEqualTo("用户管理");

        Method method = OverriddenController.class.getDeclaredMethod("method");
        LogRecord methodRecord = emptyRecord();
        handler.logModule(methodRecord, method, OverriddenController.class);
        assertThat(methodRecord.getModule()).isEqualTo("method");
    }
}
