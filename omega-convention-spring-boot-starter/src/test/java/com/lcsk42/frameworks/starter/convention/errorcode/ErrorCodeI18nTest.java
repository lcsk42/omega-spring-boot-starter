package com.lcsk42.frameworks.starter.convention.errorcode;

import com.lcsk42.frameworks.starter.convention.enums.ErrorSourceEnum;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorCodeI18nTest {

    @Test
    void generatesUniqueMessageKeysAndProvidesTranslations() {
        List<ErrorCode> codes = new java.util.ArrayList<>();
        codes.addAll(List.of(BaseErrorCode.values()));
        codes.addAll(List.of(FileErrorCode.values()));
        codes.addAll(List.of(SqlErrorCode.values()));

        Set<String> keys = new HashSet<>();
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("i18n/omega/convention/messages");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setFallbackToSystemLocale(false);
        messageSource.setUseCodeAsDefaultMessage(false);

        for (ErrorCode code : codes) {
            String key = code.getMessageKey();
            assertThat(key).isNotBlank().startsWith("error.");
            assertThat(keys.add(key)).as("duplicate key %s", key).isTrue();
            assertThat(messageSource.getMessage(key, null, Locale.US))
                    .as("missing English message for %s", key).isNotBlank();
            assertThat(messageSource.getMessage(key, null, Locale.SIMPLIFIED_CHINESE))
                    .as("missing Chinese message for %s", key).isNotBlank();
        }
    }

    @Test
    void resolvesExceptionsFromErrorCodeWithMessageKey() {
        assertThat(BaseErrorCode.CLIENT_ERROR.toException().getErrorSourceEnum())
                .isEqualTo(ErrorSourceEnum.CLIENT);
        assertThat(BaseErrorCode.CLIENT_ERROR.toException().getMessageKey())
                .isEqualTo("error.common.client-error");
    }
}
