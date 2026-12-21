package com.lcsk42.frameworks.starter.file.aws.service;

import com.lcsk42.frameworks.starter.file.core.config.FileUploadProperties;
import com.lcsk42.frameworks.starter.file.core.enums.FileUploadType;
import org.junit.jupiter.api.Test;

import java.net.URL;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class AwsS3FileServiceTest {

    private FileUploadProperties properties() {
        FileUploadProperties properties = new FileUploadProperties();
        properties.setEndpoint("http://localhost:9000");
        properties.setRegion("us-east-1");
        properties.setAccessKeyId("test-access-key");
        properties.setAccessKeySecret("test-secret-key");
        properties.setBucketName("test-bucket");
        return properties;
    }

    @Test
    void exposesTypeAndCreatesConfiguredInstances() {
        AwsS3FileService service = new AwsS3FileService(properties());
        assertThat(service.getFileUploadType()).isEqualTo(FileUploadType.AWS_S3);
        assertThat(service.of(properties())).isInstanceOf(AwsS3FileService.class);
    }

    @Test
    void generatesPreSignedUrlsLocally() {
        AwsS3FileService service = new AwsS3FileService(properties());
        URL download = service.generatePreSignedDownloadUrl("dir/file.txt", "test-bucket",
                Duration.ofMinutes(5));
        assertThat(download.toString()).contains("localhost:9000").contains("file.txt");

        URL upload = service.generatePreSignedUploadUrl("dir/upload.txt", "test-bucket",
                Duration.ofMinutes(5));
        assertThat(upload.toString()).contains("localhost:9000").contains("upload.txt");
    }
}
