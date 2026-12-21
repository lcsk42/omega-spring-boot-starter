package com.lcsk42.frameworks.starter.message.mail.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MailUtilTest {

    @Test
    void splitsCommaAndSemicolonSeparatedAddresses() {
        assertThat(MailUtil.splitAddress("a@example.com,b@example.com"))
                .containsExactly("a@example.com", "b@example.com");
        assertThat(MailUtil.splitAddress("a@example.com;b@example.com"))
                .containsExactly("a@example.com", "b@example.com");
        assertThat(MailUtil.splitAddress(" a@example.com ")).containsExactly("a@example.com");
        assertThat(MailUtil.splitAddress(" ")).isEmpty();
        assertThat(MailUtil.splitAddress(null)).isEmpty();
    }
}
