package com.lcsk42.frameworks.starter.file.sftp.service;

import com.jcraft.jsch.Channel;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.SftpException;
import com.lcsk42.frameworks.starter.convention.errorcode.FileErrorCode;
import com.lcsk42.frameworks.starter.convention.exception.ServiceException;
import com.lcsk42.frameworks.starter.core.constant.StringConstant;
import com.lcsk42.frameworks.starter.file.core.config.FileUploadProperties;
import com.lcsk42.frameworks.starter.file.core.enums.FileUploadType;
import com.lcsk42.frameworks.starter.file.core.service.FileService;
import lombok.NoArgsConstructor;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.lang3.StringUtils;

import java.io.InputStream;
import java.util.Objects;
import java.util.Properties;

@NoArgsConstructor
public class SftpFileService implements FileService {

    private FileUploadProperties properties;

    private ChannelSftp channelSftp;

    public SftpFileService(FileUploadProperties properties) {
        this.properties = properties;
    }

    @Override
    public FileService of(FileUploadProperties properties) {
        return new SftpFileService(properties);
    }

    @Override
    public FileUploadType getFileUploadType() {
        return FileUploadType.SFTP;
    }

    @Override
    public FileUploadProperties getUploadProperties() {
        return properties;
    }

    @Override
    public String uploadFile(InputStream inputStream, String fileName, String bucketName,
            boolean temporary) {
        String key = buildKey(fileName, temporary);
        channelSftp = getFtpClient();

        String path = StringUtils.substringBeforeLast(key, StringConstant.SLASH);
        String filename = StringUtils.substringAfterLast(key, StringConstant.SLASH);

        try {
            if (createDirectoryAndChangeToIt(bucketName + StringConstant.SLASH + path)) {
                channelSftp.put(inputStream, filename);
            }
        } catch (Exception e) {
            throw ServiceException.of("error.file.upload-failed-detail",
                    new Object[] {bucketName + "/" + key}, FileErrorCode.FILE_UPLOAD_FAILED);
        }

        return key;
    }

    @Override
    public void deleteFile(String key, String bucketName) {
        channelSftp = getFtpClient();
        try {
            if (!StringUtils.startsWith(key, bucketName)) {
                channelSftp.cd(bucketName);
            }
            channelSftp.rm(key);
        } catch (Exception e) {
            throw ServiceException.of("error.file.delete-failed-detail",
                    new Object[] {bucketName + "/" + key}, FileErrorCode.FILE_DELETE_FAILED);
        }
    }

    @Override
    public void renameFile(String oldKey, String newFileName, String bucketName) {
        channelSftp = getFtpClient();
        String newPath = StringUtils.replace(oldKey, FilenameUtils.getName(oldKey), newFileName);

        try {
            if (!StringUtils.startsWith(oldKey, bucketName)) {
                channelSftp.cd(bucketName);
            }
            channelSftp.rename(oldKey, newPath);
        } catch (Exception e) {
            throw ServiceException.of("error.file.rename-failed-detail",
                    new Object[] {bucketName + "/" + oldKey}, FileErrorCode.FILE_MOVE_FAILED);
        }
    }

    @Override
    public InputStream downloadFile(String key, String bucketName) {
        channelSftp = getFtpClient();

        try {
            if (!StringUtils.startsWith(key, bucketName)) {
                channelSftp.cd(bucketName);
            }
            return channelSftp.get(key);
        } catch (Exception e) {
            throw ServiceException.of("error.file.download-failed-detail",
                    new Object[] {bucketName + "/" + key}, FileErrorCode.FILE_DOWNLOAD_FAILED);
        }
    }

    private ChannelSftp getFtpClient() {
        if (Objects.nonNull(channelSftp) && channelSftp.isConnected()) {
            return channelSftp;
        }

        String[] endpoint = parseEndpoint(properties.getEndpoint());
        String hostname = endpoint[0];
        int port = Integer.parseInt(endpoint[1]);
        JSch jsch = new JSch();
        Session newSession = null;
        Channel channel = null;
        try {
            // 清理旧连接，避免反复重连导致会话泄漏
            if (channelSftp != null) {
                channelSftp.disconnect();
            }
            newSession = jsch.getSession(properties.getAccessKeyId(), hostname, port);
            newSession.setPassword(properties.getAccessKeySecret());
            Properties config = new Properties();
            config.put("StrictHostKeyChecking", "no");
            newSession.setConfig(config);
            newSession.setTimeout(60_000);
            newSession.connect();

            channel = newSession.openChannel("sftp");
            channel.connect();
            return (ChannelSftp) channel;
        } catch (Exception e) {
            if (channel != null) {
                channel.disconnect();
            }
            if (newSession != null) {
                newSession.disconnect();
            }
            throw ServiceException.of("error.file.connection-failed",
                    new Object[] {properties.getAccessKeyId() + "@" + hostname + ":" + port}, e,
                    FileErrorCode.SFTP_OPERATION_FAILED);
        }
    }

    /**
     * 解析 endpoint（支持 host、host:port、host:非数字端口回退 22）
     *
     * @return [host, port]
     */
    static String[] parseEndpoint(String endpoint) {
        if (StringUtils.isBlank(endpoint)) {
            throw ServiceException.of("error.file.endpoint-blank", null,
                    FileErrorCode.FILE_PATH_ILLEGAL);
        }
        String trimmed = endpoint.trim();
        int firstColon = trimmed.indexOf(StringConstant.COLON);
        int lastColon = trimmed.lastIndexOf(StringConstant.COLON);
        if (firstColon > 0 && firstColon == lastColon && lastColon < trimmed.length() - 1) {
            String host = trimmed.substring(0, lastColon);
            String portPart = trimmed.substring(lastColon + 1);
            return new String[] {host, StringUtils.isNumeric(portPart) ? portPart : "22"};
        }
        return new String[] {trimmed, "22"};
    }

    private boolean isDirectoryExist(String directoryPath) {
        try {
            channelSftp = getFtpClient();
            channelSftp.lstat(directoryPath);
            return true;
        } catch (SftpException e) {
            if (e.id == ChannelSftp.SSH_FX_NO_SUCH_FILE) {
                return false;
            }
            throw ServiceException.of("error.file.directory-check-failed",
                    new Object[] {directoryPath}, FileErrorCode.FILE_IO_EXCEPTION);
        }
    }

    private boolean createDirectoryAndChangeToIt(String directoryPath) {
        channelSftp = getFtpClient();
        String[] directories = directoryPath.split(StringConstant.SLASH);
        StringBuilder currentPath = new StringBuilder();
        try {
            for (String dir : directories) {
                if (dir.isEmpty()) {
                    continue;
                }
                currentPath.append(dir).append(StringConstant.SLASH);
                String path = currentPath.toString();

                if (!isDirectoryExist(path)) {
                    channelSftp.mkdir(path);
                }
                channelSftp.cd(path);
            }
            return true;
        } catch (SftpException ignored) {
            throw ServiceException.of("error.file.create-directory-failed",
                    new Object[] {directoryPath}, FileErrorCode.FILE_IO_EXCEPTION);
        }
    }

}
