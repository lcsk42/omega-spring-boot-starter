package com.lcsk42.frameworks.starter.file.sftp.service;

import com.lcsk42.frameworks.starter.convention.exception.ServiceException;
import com.lcsk42.frameworks.starter.file.core.config.FileUploadProperties;
import com.lcsk42.frameworks.starter.file.core.enums.FileUploadType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SftpFileServiceTest {

    @Test
    void parsesHostAndPortVariants() {
        assertThat(SftpFileService.parseEndpoint("sftp.example.com"))
                .containsExactly("sftp.example.com", "22");
        assertThat(SftpFileService.parseEndpoint("sftp.example.com:2222"))
                .containsExactly("sftp.example.com", "2222");
        assertThat(SftpFileService.parseEndpoint("sftp.example.com:invalid"))
                .containsExactly("sftp.example.com", "22");
        assertThat(SftpFileService.parseEndpoint(" sftp.example.com:22 "))
                .containsExactly("sftp.example.com", "22");
    }

    @Test
    void rejectsBlankEndpoint() {
        assertThatThrownBy(() -> SftpFileService.parseEndpoint(" "))
                .isInstanceOf(ServiceException.class);
    }

    @Test
    void exposesTypeAndCreatesConfiguredInstances() {
        FileUploadProperties properties = new FileUploadProperties();
        SftpFileService service = new SftpFileService(properties);
        assertThat(service.getFileUploadType()).isEqualTo(FileUploadType.SFTP);
        assertThat(service.of(properties)).isInstanceOf(SftpFileService.class);
        assertThat(service.getUploadProperties()).isSameAs(properties);
    }
}
