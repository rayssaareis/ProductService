package com.rayssa.product_service.api;

import com.rayssa.product_service.application.ProductService;
import com.rayssa.product_service.application.exception.InvalidPaginationException;
import com.rayssa.product_service.domain.Product;
import com.rayssa.product_service.domain.exception.InvalidProductException;
import com.rayssa.product_service.domain.exception.ProductNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@AutoConfigureMockMvc
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    private static Product productWithId(long id, String name, String description, String price, int stock) {
        Product product = Product.create(name, description, new BigDecimal(price), stock);
        ReflectionTestUtils.setField(product, "id", id);
        return product;
    }

    @Test
    void createReturnsCreatedWithLocationAndBody() throws Exception {
        Product created = productWithId(1L, "Keyboard", "Mechanical keyboard", "199.90", 10);
        when(productService.create("Keyboard", "Mechanical keyboard", new BigDecimal("199.90"), 10))
                .thenReturn(created);

        mockMvc.perform(post("/api/v1/products")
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
                .andExpect(header().string("Location", "http://localhost/api/v1/products/1"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Keyboard"))
                .andExpect(jsonPath("$.description").value("Mechanical keyboard"))
                .andExpect(jsonPath("$.price").value(199.90))
                .andExpect(jsonPath("$.stock").value(10));
    }

    @Test
    void createRejectsInvalidFieldsWithProblemDetail() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "   ",
                                  "price": 0,
                                  "stock": -1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.instance").value("/api/v1/products"))
                .andExpect(jsonPath("$.errors.length()").value(3))
                .andExpect(jsonPath("$.errors[0].field").value("name"))
                .andExpect(jsonPath("$.errors[1].field").value("price"))
                .andExpect(jsonPath("$.errors[2].field").value("stock"));

        verifyNoInteractions(productService);
    }

    @Test
    void createRejectsMalformedJson() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Keyboard\", \"price\": "))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Malformed request"))
                .andExpect(jsonPath("$.detail").value("Request body is missing or malformed"));

        verifyNoInteractions(productService);
    }

    @Test
    void createRejectsUnknownField() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Keyboard",
                                  "price": 199.90,
                                  "stock": 10,
                                  "internalCost": 50
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Malformed request"));

        verifyNoInteractions(productService);
    }

    @Test
    void listReturnsDefaultPage() throws Exception {
        Product first = productWithId(1L, "Keyboard", "Mechanical keyboard", "199.90", 10);
        Product second = productWithId(2L, "Mouse", null, "50.00", 3);
        when(productService.list(0, 20))
                .thenReturn(new PageImpl<>(List.of(first, second), PageRequest.of(0, 20), 2));

        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Keyboard"))
                .andExpect(jsonPath("$.content[1].id").value(2))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1));

        verify(productService).list(0, 20);
    }

    @Test
    void listReturnsRequestedPageMetadata() throws Exception {
        Product first = productWithId(5L, "Monitor", "27-inch", "1200.00", 4);
        Product second = productWithId(6L, "Headset", "Stereo", "89.90", 6);
        when(productService.list(1, 2))
                .thenReturn(new PageImpl<>(List.of(first, second), PageRequest.of(1, 2), 5));

        mockMvc.perform(get("/api/v1/products")
                        .param("page", "1")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value(5))
                .andExpect(jsonPath("$.content[0].name").value("Monitor"))
                .andExpect(jsonPath("$.content[1].id").value(6))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3));

        verify(productService).list(1, 2);
    }

    @Test
    void listReturnsEmptyPageWhenBeyondLastPage() throws Exception {
        when(productService.list(5, 10))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(5, 10), 25));

        mockMvc.perform(get("/api/v1/products")
                        .param("page", "5")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page").value(5))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(25))
                .andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void listRejectsInvalidPaginationWithProblemDetail() throws Exception {
        when(productService.list(-1, 20))
                .thenThrow(new InvalidPaginationException("Parameter 'page' must be greater than or equal to 0"));

        mockMvc.perform(get("/api/v1/products").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Invalid pagination parameters"))
                .andExpect(jsonPath("$.detail").value("Parameter 'page' must be greater than or equal to 0"))
                .andExpect(jsonPath("$.instance").value("/api/v1/products"));
    }

    @Test
    void listRejectsOversizedPageWithProblemDetail() throws Exception {
        when(productService.list(0, 101))
                .thenThrow(new InvalidPaginationException("Parameter 'size' must be between 1 and 100"));

        mockMvc.perform(get("/api/v1/products").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Invalid pagination parameters"))
                .andExpect(jsonPath("$.detail").value("Parameter 'size' must be between 1 and 100"));
    }

    @Test
    void listReturnsBadRequestWhenPaginationParameterIsNotNumeric() throws Exception {
        mockMvc.perform(get("/api/v1/products").param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Invalid request parameter"))
                .andExpect(jsonPath("$.detail").value("Parameter 'page' has an invalid value"));

        verifyNoInteractions(productService);
    }

    @Test
    void getByIdReturnsProductWhenFound() throws Exception {
        when(productService.findById(1L))
                .thenReturn(productWithId(1L, "Mouse", "Wireless mouse", "50.00", 3));

        mockMvc.perform(get("/api/v1/products/1"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Mouse"))
                .andExpect(jsonPath("$.description").value("Wireless mouse"))
                .andExpect(jsonPath("$.price").value(50.00))
                .andExpect(jsonPath("$.stock").value(3));
    }

    @Test
    void getByIdReturnsNotFoundWhenProductDoesNotExist() throws Exception {
        when(productService.findById(99L)).thenThrow(new ProductNotFoundException(99L));

        mockMvc.perform(get("/api/v1/products/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Product not found"))
                .andExpect(jsonPath("$.detail").value("Product not found: 99"))
                .andExpect(jsonPath("$.instance").value("/api/v1/products/99"));
    }

    @Test
    void getByIdReturnsBadRequestWhenIdIsNotNumeric() throws Exception {
        mockMvc.perform(get("/api/v1/products/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Invalid request parameter"))
                .andExpect(jsonPath("$.detail").value("Parameter 'id' has an invalid value"));

        verifyNoInteractions(productService);
    }

    @Test
    void updateReturnsUpdatedProduct() throws Exception {
        Product updated = productWithId(1L, "Keyboard", "Mechanical keyboard", "299.90", 5);
        when(productService.update(1L, "Keyboard", "Mechanical keyboard", new BigDecimal("299.90"), 5))
                .thenReturn(updated);

        mockMvc.perform(put("/api/v1/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Keyboard",
                                  "description": "Mechanical keyboard",
                                  "price": 299.90,
                                  "stock": 5
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Keyboard"))
                .andExpect(jsonPath("$.price").value(299.90))
                .andExpect(jsonPath("$.stock").value(5));
    }

    @Test
    void updateRejectsInvalidBodyWithoutCallingService() throws Exception {
        mockMvc.perform(put("/api/v1/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "price": 10.123,
                                  "stock": 1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Validation failed"));

        verifyNoInteractions(productService);
    }

    @Test
    void updateReturnsNotFoundWhenProductDoesNotExist() throws Exception {
        when(productService.update(9L, "Keyboard", null, new BigDecimal("10.00"), 1))
                .thenThrow(new ProductNotFoundException(9L));

        mockMvc.perform(put("/api/v1/products/9")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Keyboard",
                                  "price": 10.00,
                                  "stock": 1
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Product not found"));
    }

    @Test
    void deleteReturnsNoContentWhenProductExists() throws Exception {
        mockMvc.perform(delete("/api/v1/products/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(productService).delete(1L);
    }

    @Test
    void deleteReturnsNotFoundWhenProductDoesNotExist() throws Exception {
        doThrow(new ProductNotFoundException(5L)).when(productService).delete(5L);

        mockMvc.perform(delete("/api/v1/products/5"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Product not found"));
    }

    @Test
    void invalidDomainProductReturnsUnprocessableContent() throws Exception {
        when(productService.create("Keyboard", null, new BigDecimal("10.00"), 1))
                .thenThrow(new InvalidProductException("price must be greater than zero"));

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Keyboard",
                                  "price": 10.00,
                                  "stock": 1
                                }
                                """))
                .andExpect(status().is(422))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Invalid product"))
                .andExpect(jsonPath("$.detail").value("price must be greater than zero"));
    }

    @Test
    void dataIntegrityViolationReturnsConflictWithoutLeakingDetails() throws Exception {
        when(productService.create("Keyboard", null, new BigDecimal("10.00"), 1))
                .thenThrow(new DataIntegrityViolationException("duplicate key value violates unique constraint"));

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Keyboard",
                                  "price": 10.00,
                                  "stock": 1
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Data conflict"))
                .andExpect(jsonPath("$.detail").value("The request conflicts with data integrity constraints"))
                .andExpect(content().string(not(containsString("unique constraint"))));
    }

    @Test
    void unexpectedErrorReturnsGenericProblemWithoutLeakingDetails() throws Exception {
        when(productService.findById(1L)).thenThrow(new RuntimeException("SQL secret detail"));

        mockMvc.perform(get("/api/v1/products/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Internal server error"))
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred"))
                .andExpect(content().string(not(containsString("SQL secret detail"))));

        verify(productService).findById(1L);
    }

    @Test
    void unsupportedHttpMethodReturnsMethodNotAllowedAsProblemDetail() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/v1/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(405));

        verifyNoInteractions(productService);
    }

    @Test
    void unsupportedMediaTypeReturnsUnsupportedMediaTypeAsProblemDetail() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("name=Keyboard"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(415));

        verifyNoInteractions(productService);
    }

    @Test
    void unknownRouteReturnsNotFoundAsProblemDetail() throws Exception {
        mockMvc.perform(get("/api/v1/unknown"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));

        verifyNoInteractions(productService);
    }
}
