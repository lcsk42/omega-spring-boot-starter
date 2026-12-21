package com.lcsk42.frameworks.starter.crypto.core.processor;

import com.lcsk42.frameworks.starter.crypto.core.context.CryptoContext;
import com.lcsk42.frameworks.starter.crypto.core.enums.Algorithm;
import com.lcsk42.frameworks.starter.crypto.core.processor.impl.AesProcessor;
import com.lcsk42.frameworks.starter.crypto.core.processor.impl.Base64Processor;
import com.lcsk42.frameworks.starter.crypto.core.processor.impl.RsaProcessor;
import com.lcsk42.frameworks.starter.crypto.core.util.CryptoUtil;
import org.apache.commons.lang3.tuple.Pair;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CryptoProcessorTest {

    @Test
    void aesProcessorRoundTrip() {
        CryptoContext context = CryptoContext.create();
        context.setPassword(CryptoUtil.generateAesKey(32));
        CryptoProcessor processor = new AesProcessor(context);

        String encrypted = processor.encrypt("hello world");
        assertThat(encrypted).isNotBlank().isNotEqualTo("hello world");
        assertThat(processor.decrypt(encrypted)).isEqualTo("hello world");
    }

    @Test
    void rsaProcessorRoundTrip() {
        Pair<String, String> pair = CryptoUtil.generateRsaKeyPair();
        CryptoContext context = CryptoContext.create();
        context.setPublicKey(pair.getLeft());
        context.setPrivateKey(pair.getRight());
        CryptoProcessor processor = new RsaProcessor(context);

        String encrypted = processor.encrypt("hello rsa");
        assertThat(encrypted).isNotBlank();
        assertThat(processor.decrypt(encrypted)).isEqualTo("hello rsa");
    }

    @Test
    void base64ProcessorRoundTrip() {
        CryptoProcessor processor = new Base64Processor(CryptoContext.create());
        String encrypted = processor.encrypt("hello");
        assertThat(processor.decrypt(encrypted)).isEqualTo("hello");
    }

    @Test
    void algorithmEnumExposesProcessorClasses() {
        assertThat(Algorithm.AES.getCryptoProcessor()).isEqualTo(AesProcessor.class);
        assertThat(Algorithm.RSA.getCryptoProcessor()).isEqualTo(RsaProcessor.class);
        assertThat(Algorithm.BASE64.getCryptoProcessor()).isEqualTo(Base64Processor.class);
        assertThat(Algorithm.DEFAULT.getCryptoProcessor()).isNull();
    }
}
