package com.lcsk42.frameworks.starter.i18n.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class I18nBundleScannerTest {

    @Test
    void scansNamespaceMessageBundlesFromClasspath() {
        List<String> basenames = I18nBundleScanner.scan();
        assertThat(basenames).contains("i18n/omega/test/messages",
                "i18n/omega/convention/messages");
        assertThat(basenames).doesNotContain("messages");
        assertThat(basenames).isSorted();
    }

    @Test
    void validatesBasename() {
        assertThat(I18nBundleScanner.isValidBasename("i18n/omega/test/messages")).isTrue();
        assertThat(I18nBundleScanner.isValidBasename(" ")).isFalse();
    }
}
