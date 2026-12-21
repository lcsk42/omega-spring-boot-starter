package com.lcsk42.frameworks.starter.i18n.config;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * 国际化配置属性。
 */
@Getter
@Setter
@NoArgsConstructor
@ConfigurationProperties(prefix = I18nProperties.PREFIX)
public class I18nProperties {

    public static final String PREFIX = "framework.i18n";

    /**
     * 是否启用国际化支持。
     */
    private boolean enabled = true;

    /**
     * 默认 Locale，格式可为 zh_CN、zh-CN、en_US 等。
     */
    private String defaultLocale = "zh_CN";

    /**
     * 支持的 Locale 列表，请求 Locale 不在此列表中时回退到默认 Locale。
     */
    private List<String> supportedLocales = new ArrayList<>(List.of("zh_CN", "en_US"));

    /**
     * 额外追加的消息包 basename（不带 locale 后缀）。
     */
    private List<String> basenames = new ArrayList<>();

    /**
     * 是否自动扫描 classpath 下的 i18n/omega/* /messages.properties 消息包。
     */
    private boolean scanModules = true;

    /**
     * 未预期异常是否直接向客户端暴露异常消息，默认关闭以避免泄露内部实现细节。
     */
    private boolean exposeInternalMessage = false;
}
