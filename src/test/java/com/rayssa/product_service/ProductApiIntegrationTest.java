package com.rayssa.product_service;

import com.jayway.jsonpath.JsonPath;
import com.rayssa.product_service.infrastructure.persistence.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @BeforeEach
    void cleanDatabase() {
        productRepository.deleteAll();
    }

    @Test
    void fullCrudFlowPersistsThroughPostgreSqlAndFlyway() throws Exception {
        MvcResult createResult = mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Keyboard",
                                  "description": "Mechanical keyboard",
                                  "price": 199.90,
                                  "stock": 10
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Keyboard"))
                .andExpect(jsonPath("$.description").value("Mechanical keyboard"))
                .andExpect(jsonPath("$.price").value(199.90))
                .andExpect(jsonPath("$.stock").value(10))
                .andReturn();

        long id = ((Number) JsonPath.read(createResult.getResponse().getContentAsString(), "$.id")).longValue();
        assertThat(createResult.getResponse().getHeader("Location")).endsWith("/api/v1/products/" + id);
        assertThat(productRepository.findById(id)).isPresent();

        mockMvc.perform(get("/api/v1/products/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Keyboard"))
                .andExpect(jsonPath("$.price").value(199.90))
                .andExpect(jsonPath("$.stock").value(10));

        mockMvc.perform(put("/api/v1/products/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Mechanical Keyboard",
                                  "description": "Updated description",
                                  "price": 249.50,
                                  "stock": 7
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Mechanical Keyboard"))
                .andExpect(jsonPath("$.description").value("Updated description"))
                .andExpect(jsonPath("$.price").value(249.50))
                .andExpect(jsonPath("$.stock").value(7));

        mockMvc.perform(get("/api/v1/products/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Mechanical Keyboard"))
                .andExpect(jsonPath("$.price").value(249.50))
                .andExpect(jsonPath("$.stock").value(7));

        mockMvc.perform(delete("/api/v1/products/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/products/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Product not found"));

        assertThat(productRepository.findById(id)).isEmpty();
    }

    @Test
    void invalidInputDoesNotPersistAnything() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Keyboard",
                                  "price": 0,
                                  "stock": -5
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Validation failed"));

        assertThat(productRepository.count()).isZero();
    }

    @Test
    void missingProductReturnsNotFoundForGetUpdateAndDelete() throws Exception {
        long missingId = 999999L;

        mockMvc.perform(get("/api/v1/products/{id}", missingId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Product not found: " + missingId));

        mockMvc.perform(put("/api/v1/products/{id}", missingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Keyboard",
                                  "price": 10.00,
                                  "stock": 1
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Product not found: " + missingId));

        mockMvc.perform(delete("/api/v1/products/{id}", missingId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Product not found: " + missingId));

        assertThat(productRepository.count()).isZero();
    }

    @Test
    void productIsPersistedWithNormalizedValuesAndLocationHeader() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "  Mouse  ",
                                  "description": "  Wireless  ",
                                  "price": 50.5,
                                  "stock": 0
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();

        long id = ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();

        assertThat(productRepository.findById(id)).get()
                .satisfies(product -> {
                    assertThat(product.getName()).isEqualTo("Mouse");
                    assertThat(product.getDescription()).isEqualTo("Wireless");
                    assertThat(product.getPrice()).isEqualByComparingTo("50.50");
                    assertThat(product.getStock()).isZero();
                });
    }
}
