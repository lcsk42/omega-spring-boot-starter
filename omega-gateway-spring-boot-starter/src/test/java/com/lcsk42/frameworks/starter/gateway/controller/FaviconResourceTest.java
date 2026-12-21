package com.lcsk42.frameworks.starter.gateway.controller;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;

class FaviconResourceTest {

    @Test
    void exposesMultiSizeIcoAndSvgResources() throws IOException {
        ClassPathResource ico = new ClassPathResource("static/favicon.ico");
        assertThat(ico.exists()).isTrue();
        byte[] content = ico.getContentAsByteArray();
        assertThat(content.length).isGreaterThan(22);
        assertThat(content[0]).isEqualTo((byte) 0);
        assertThat(content[1]).isEqualTo((byte) 0);
        assertThat(content[2]).isEqualTo((byte) 1);
        assertThat(content[3]).isEqualTo((byte) 0);

        int count = (content[4] & 0xff) | ((content[5] & 0xff) << 8);
        Set<Integer> sizes = new TreeSet<>();
        for (int i = 0; i < count; i++) {
            int offset = 6 + i * 16;
            sizes.add(content[offset] & 0xff);
        }
        assertThat(sizes).containsExactly(16, 32, 48, 64);
        assertThat(new ClassPathResource("static/favicon.svg").exists()).isTrue();
    }

    @Test
    void exposesAllPngVariantsWithExpectedDimensions() throws IOException {
        Map<String, Integer> variants = new LinkedHashMap<>();
        variants.put("favicon-16x16.png", 16);
        variants.put("favicon-32x32.png", 32);
        variants.put("favicon-48x48.png", 48);
        variants.put("favicon-64x64.png", 64);
        variants.put("favicon-96x96.png", 96);
        variants.put("favicon-128x128.png", 128);
        variants.put("favicon-144x144.png", 144);
        variants.put("favicon-180x180.png", 180);
        variants.put("favicon-192x192.png", 192);
        variants.put("favicon-256x256.png", 256);
        variants.put("favicon-512x512.png", 512);
        variants.put("apple-touch-icon.png", 180);
        variants.put("android-chrome-192x192.png", 192);
        variants.put("android-chrome-512x512.png", 512);

        for (Map.Entry<String, Integer> variant : variants.entrySet()) {
            ClassPathResource resource = new ClassPathResource("static/" + variant.getKey());
            assertThat(resource.exists()).as(variant.getKey()).isTrue();
            try (InputStream inputStream = resource.getInputStream()) {
                BufferedImage image = ImageIO.read(inputStream);
                assertThat(image).as(variant.getKey()).isNotNull();
                assertThat(image.getWidth()).as(variant.getKey()).isEqualTo(variant.getValue());
                assertThat(image.getHeight()).as(variant.getKey()).isEqualTo(variant.getValue());
            }
        }
    }
}
