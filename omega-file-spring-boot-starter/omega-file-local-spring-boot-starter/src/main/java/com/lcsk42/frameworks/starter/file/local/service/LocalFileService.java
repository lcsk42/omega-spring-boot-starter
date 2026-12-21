package com.lcsk42.frameworks.starter.file.local.service;

import com.lcsk42.frameworks.starter.convention.errorcode.FileErrorCode;
import com.lcsk42.frameworks.starter.convention.exception.ServiceException;
import com.lcsk42.frameworks.starter.core.constant.StringConstant;
import com.lcsk42.frameworks.starter.file.core.config.FileUploadProperties;
import com.lcsk42.frameworks.starter.file.core.enums.FileUploadType;
import com.lcsk42.frameworks.starter.file.core.service.FileService;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.StringUtils;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.InputStream;

@NoArgsConstructor
public class LocalFileService implements FileService {

    private FileUploadProperties properties;

    public LocalFileService(FileUploadProperties properties) {
        this.properties = properties;
    }

    @Override
    public FileService of(FileUploadProperties properties) {
        return new LocalFileService(properties);
    }

    @Override
    public FileUploadType getFileUploadType() {
        return FileUploadType.LOCAL;
    }

    @Override
    public FileUploadProperties getUploadProperties() {
        return properties;
    }

    @Override
    public String uploadFile(InputStream inputStream, String fileName, String bucketName,
            boolean temporary) {
        String key = buildKey(fileName, temporary);
        File target = resolveFile(bucketName, key);
        ensureParentDirectory(target);

        try (inputStream; FileOutputStream out = new FileOutputStream(target)) {
            byte[] bytes = new byte[1024];
            int len;
            while ((len = inputStream.read(bytes)) != -1) {
                out.write(bytes, 0, len);
            }
        } catch (Exception e) {
            throw ServiceException.of("error.file.upload-failed-detail", new Object[] {key}, e,
                    FileErrorCode.FILE_UPLOAD_FAILED);
        }

        return key;
    }

    @Override
    public void deleteFile(String key, String bucketName) {
        File file = resolveFile(bucketName, key);
        if (file.exists()) {
            boolean delete = file.delete();
            if (!delete) {
                throw ServiceException.of("error.file.delete-failed-detail", new Object[] {key},
                        FileErrorCode.FILE_DELETE_FAILED);
            }
        }
    }

    @Override
    public void renameFile(String oldKey, String newFileName, String bucketName) {
        File file = resolveFile(bucketName, oldKey);
        if (!file.exists()) {
            return;
        }
        File target = resolveFile(bucketName, buildKey(newFileName, false));
        ensureParentDirectory(target);
        boolean rename = file.renameTo(target);
        if (!rename) {
            throw ServiceException.of("error.file.rename-failed-detail", new Object[] {oldKey},
                    FileErrorCode.FILE_MOVE_FAILED);
        }
    }

    @Override
    public InputStream downloadFile(String key, String bucketName) {
        File file = resolveFile(bucketName, key);
        if (!file.exists()) {
            throw ServiceException.of("error.file.not-found-detail", new Object[] {key},
                    FileErrorCode.FILE_NOT_FOUND);
        }
        try {
            return new FileInputStream(file);
        } catch (FileNotFoundException e) {
            throw ServiceException.of("error.file.not-found-detail", new Object[] {key}, e,
                    FileErrorCode.FILE_NOT_FOUND);
        }
    }

    /**
     * 解析完整文件路径，兼容传入的 key 已包含 bucket 前缀的场景
     */
    private File resolveFile(String bucketName, String key) {
        if (StringUtils.isBlank(bucketName)) {
            return new File(key);
        }
        String normalizedBucket = bucketName.replace('\\', '/').replaceAll("/+$", "");
        String normalizedKey = key.replace('\\', '/');
        String prefix = normalizedBucket + StringConstant.SLASH;
        if (normalizedKey.equals(normalizedBucket) || normalizedKey.startsWith(prefix)) {
            return new File(key);
        }
        return new File(bucketName, key);
    }

    private void ensureParentDirectory(File file) {
        File parent = file.getParentFile();
        if (parent == null || parent.exists()) {
            return;
        }
        if (!parent.mkdirs() && !parent.exists()) {
            throw ServiceException.of("error.file.create-directory-failed",
                    new Object[] {parent.getPath()}, FileErrorCode.FILE_IO_EXCEPTION);
        }
    }
}
