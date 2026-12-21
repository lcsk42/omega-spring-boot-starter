package com.lcsk42.frameworks.starter.message.mail.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class MailAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(MailAutoConfiguration.class);

    @Test
    void onlyCreatesSenderWhenHostIsConfigured() {
        runner.run(context -> assertThat(context).doesNotHaveBean(JavaMailSenderImpl.class));

        runner.withPropertyValues(
                "framework.message.mail.host=smtp.example.com",
                "framework.message.mail.username=user",
                "framework.message.mail.password=pass",
                "framework.message.mail.from=from@example.com")
                .run(context -> {
                    assertThat(context).hasSingleBean(JavaMailSenderImpl.class);
                    JavaMailSenderImpl sender = context.getBean(JavaMailSenderImpl.class);
                    assertThat(sender.getHost()).isEqualTo("smtp.example.com");
                    assertThat(sender.getUsername()).isEqualTo("user");
                    assertThat(sender.getJavaMailProperties().getProperty("mail.smtp.auth"))
                            .isEqualTo("true");
                    assertThat(sender.getJavaMailProperties().getProperty("mail.from"))
                            .isEqualTo("from@example.com");
                });
    }

    @Test
    void buildsSenderFromProperties() {
        MailConfiguration properties = new MailConfiguration();
        properties.setHost("smtp.example.com");
        properties.setPort(465);
        properties.setUsername("user");
        properties.setPassword("pass");
        properties.setFrom("from@example.com");
        properties.setSslEnabled(false);
        properties.setDefaultEncoding(StandardCharsets.UTF_8);

        JavaMailSenderImpl sender = new MailAutoConfiguration().mailSender(properties);
        assertThat(sender.getHost()).isEqualTo("smtp.example.com");
        assertThat(sender.getPort()).isEqualTo(465);
        assertThat(sender.getUsername()).isEqualTo("user");
        assertThat(sender.getPassword()).isEqualTo("pass");
        assertThat(sender.getDefaultEncoding()).isEqualTo("UTF-8");
        assertThat(sender.getJavaMailProperties().getProperty("mail.smtp.auth"))
                .isEqualTo("true");
        assertThat(sender.getJavaMailProperties().getProperty("mail.smtp.ssl.enable"))
                .isEqualTo("false");
        assertThat(properties.getProtocol()).isEqualTo("smtp");
    }
}
