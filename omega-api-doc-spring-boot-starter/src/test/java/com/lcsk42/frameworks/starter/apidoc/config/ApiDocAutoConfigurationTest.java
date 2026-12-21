package com.lcsk42.frameworks.starter.apidoc.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.junit.jupiter.api.Test;
import org.springdoc.core.customizers.GlobalOpenApiCustomizer;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;


import static org.assertj.core.api.Assertions.assertThat;

class ApiDocAutoConfigurationTest {

    @Test
    void noLongerEnablesWebMvcDirectly() {
        assertThat(ApiDocAutoConfiguration.class.isAnnotationPresent(EnableWebMvc.class)).isFalse();
    }

    @Test
    void buildsOpenApiMetadataAndSecurityRequirements() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("dev", "prod");
        ApiDocAutoConfiguration configuration = new ApiDocAutoConfiguration(environment);

        ApiDocProperties properties = new ApiDocProperties();
        properties.setName("Omega");
        properties.setVersion("1.0.0");
        properties.setDescription("demo api");
        ApiDocProperties.Contact contact = new ApiDocProperties.Contact();
        contact.setName("tester");
        contact.setEmail("test@example.com");
        properties.setContact(contact);
        ApiDocProperties.License license = new ApiDocProperties.License();
        license.setName("MIT");
        properties.setLicense(license);

        Components components = new Components();
        components.addSecuritySchemes("bearerAuth",
                new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer"));
        properties.setComponents(components);

        OpenAPI openApi = configuration.openApi(properties);
        assertThat(openApi.getInfo().getTitle()).contains("dev", "prod", "Omega", "API 文档");
        assertThat(openApi.getInfo().getVersion()).isEqualTo("1.0.0");
        assertThat(openApi.getInfo().getDescription()).isEqualTo("demo api");
        assertThat(openApi.getInfo().getContact().getName()).isEqualTo("tester");
        assertThat(openApi.getInfo().getLicense().getName()).isEqualTo("MIT");
        assertThat(openApi.getSecurity()).hasSize(1);
        assertThat(openApi.getSecurity().getFirst()).containsKey("bearerAuth");
    }

    @Test
    void globalCustomizerAddsSecurityRequirementToOperations() {
        ApiDocAutoConfiguration configuration = new ApiDocAutoConfiguration(new MockEnvironment());
        ApiDocProperties properties = new ApiDocProperties();
        Components components = new Components();
        components.addSecuritySchemes("bearerAuth",
                new SecurityScheme().type(SecurityScheme.Type.HTTP));
        properties.setComponents(components);
        GlobalOpenApiCustomizer customizer = configuration.globalOpenApiCustomizer(properties);

        OpenAPI openApi = new OpenAPI();
        Paths paths = new Paths();
        PathItem pathItem = new PathItem();
        pathItem.setGet(new Operation().summary("list"));
        paths.addPathItem("/api/items", pathItem);
        openApi.setPaths(paths);

        customizer.customise(openApi);

        assertThat(openApi.getPaths().get("/api/items").getGet().getSecurity()).hasSize(1);
        assertThat(openApi.getPaths().get("/api/items").getGet().getSecurity().getFirst())
                .containsKey("bearerAuth");
    }
}
