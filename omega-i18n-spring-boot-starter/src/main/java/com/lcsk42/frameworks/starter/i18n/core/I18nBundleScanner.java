package com.lcsk42.frameworks.starter.i18n.core;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 框架消息包扫描器。
 * <p>
 * 扫描 classpath 中符合 {@code i18n/omega/<module>/messages.properties} 约定的资源， 并转换为
 * {@link org.springframework.context.support.ResourceBundleMessageSource} 使用的 basename。
 * </p>
 */
@Slf4j
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class I18nBundleScanner {

    public static final String MESSAGE_PATTERN = "classpath*:i18n/omega/*/messages.properties";

    private static final Pattern BASENAME_PATTERN =
            Pattern.compile("/i18n/omega/([^/]+)/messages\\.properties$");

    /**
     * 使用当前线程上下文类加载器扫描消息包。
     *
     * @return basename 列表（已排序、去重）
     */
    public static List<String> scan() {
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        if (classLoader == null) {
            classLoader = I18nBundleScanner.class.getClassLoader();
        }
        return scan(classLoader);
    }

    /**
     * 使用指定类加载器扫描消息包。
     *
     * @param classLoader 类加载器
     * @return basename 列表（已排序、去重）
     */
    public static List<String> scan(ClassLoader classLoader) {
        ResourcePatternResolver resolver = new PathMatchingResourcePatternResolver(classLoader);
        List<String> basenames = new ArrayList<>();
        try {
            Resource[] resources = resolver.getResources(MESSAGE_PATTERN);
            for (Resource resource : resources) {
                if (!resource.isReadable()) {
                    continue;
                }
                String path = resource.getURL().getPath();
                Matcher matcher = BASENAME_PATTERN.matcher(path);
                if (matcher.find()) {
                    String module = matcher.group(1);
                    String basename = "i18n/omega/" + module + "/messages";
                    if (!basenames.contains(basename)) {
                        basenames.add(basename);
                    }
                }
            }
        } catch (IOException ex) {
            log.warn("Failed to scan Omega i18n message bundles", ex);
        }
        basenames.sort(String::compareTo);
        return basenames;
    }

    /**
     * 是否可作为有效的消息包 basename。
     *
     * @param basename basename
     * @return true 表示非空
     */
    public static boolean isValidBasename(String basename) {
        return StringUtils.isNotBlank(basename);
    }
}
