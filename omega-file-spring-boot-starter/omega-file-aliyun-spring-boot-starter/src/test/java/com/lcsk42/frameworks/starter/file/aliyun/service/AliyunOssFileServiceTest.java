package com.lcsk42.frameworks.starter.file.aliyun.service;

import com.lcsk42.frameworks.starter.file.core.config.FileUploadProperties;
import com.lcsk42.frameworks.starter.file.core.enums.FileUploadType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AliyunOssFileServiceTest {

    @Test
    void exposesTypeAndCreatesConfiguredInstances() {
        FileUploadProperties properties = new FileUploadProperties();
        properties.setEndpoint("http://localhost:9000");
        properties.setRegion("cn-hangzhou");
        properties.setAccessKeyId("test-access-key");
        properties.setAccessKeySecret("test-secret-key");
        properties.setBucketName("test-bucket");

        AliyunOssFileService service = new AliyunOssFileService(properties);
        assertThat(service.getFileUploadType()).isEqualTo(FileUploadType.ALIYUN_OSS);
        assertThat(service.of(properties)).isInstanceOf(AliyunOssFileService.class);
        assertThat(service.getUploadProperties()).isSameAs(properties);
    }
}
