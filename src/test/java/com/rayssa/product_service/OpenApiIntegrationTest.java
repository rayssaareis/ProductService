package com.rayssa.product_service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void apiDocsDescribeProductEndpointsAndSchemas() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.openapi").exists())
                .andExpect(jsonPath("$.info.title").value("ProductService API"))
                .andExpect(jsonPath("$.info.version").value("v1"))
                .andExpect(jsonPath("$.info.description").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products'].post.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products'].get.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products'].get.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products'].get.parameters[*].name", hasItems("page", "size")))
                .andExpect(jsonPath("$.paths['/api/v1/products/{id}'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products/{id}'].get.responses['404']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products/{id}'].put").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products/{id}'].delete").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products/{id}'].delete.responses['204']").exists())
                .andExpect(jsonPath("$.components.schemas.ProductResponse").exists())
                .andExpect(jsonPath("$.components.schemas.CreateProductRequest").exists())
                .andExpect(jsonPath("$.components.schemas.UpdateProductRequest").exists())
                .andExpect(jsonPath("$.components.schemas.ProblemDetail").exists())
                .andExpect(jsonPath("$.components.schemas.PageResponseProductResponse").exists())
                .andExpect(jsonPath("$.components.schemas.PageResponseProductResponse.properties.content.items.$ref")
                        .value("#/components/schemas/ProductResponse"));
    }

    @Test
    void apiDocsYamlIsAvailable() throws Exception {
        mockMvc.perform(get("/v3/api-docs.yaml"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("openapi:")))
                .andExpect(content().string(containsString("ProductService API")))
                .andExpect(content().string(containsString("/api/v1/products")));
    }

    @Test
    void swaggerUiIsAvailable() throws Exception {
        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", endsWith("/swagger-ui/index.html")));

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("Swagger UI")));
    }
}
