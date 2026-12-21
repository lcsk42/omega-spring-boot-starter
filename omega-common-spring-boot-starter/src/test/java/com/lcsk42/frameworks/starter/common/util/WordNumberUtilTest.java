package com.lcsk42.frameworks.starter.common.util;

import com.lcsk42.frameworks.starter.common.word.ChineseSimplified;
import com.lcsk42.frameworks.starter.common.word.WordList;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WordNumberUtilTest {

    private final WordList wordList = ChineseSimplified.INSTANCE;

    @Test
    void encodesAndDecodesValues() {
        assertThat(WordNumberUtil.encode(wordList, 0)).isEqualTo(wordList.getWord(0));
        assertThat(WordNumberUtil.decode(wordList, WordNumberUtil.encode(wordList, 0))).isZero();

        long[] values = {1L, 2047L, 2048L, 2049L, 123456789L, Long.MAX_VALUE};
        for (long value : values) {
            String encoded = WordNumberUtil.encode(wordList, value);
            assertThat(WordNumberUtil.decode(wordList, encoded)).isEqualTo(value);
        }

        String custom = WordNumberUtil.encode(wordList, 2048, "|");
        assertThat(custom).contains("|");
        assertThat(WordNumberUtil.decode(wordList, custom, "|")).isEqualTo(2048);
    }

    @Test
    void rejectsInvalidInputs() {
        assertThatThrownBy(() -> WordNumberUtil.encode(wordList, -1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> WordNumberUtil.encode(wordList, 1, ""))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> WordNumberUtil.decode(wordList, " -"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> WordNumberUtil.decode(wordList, ""))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
