package com.rayssa.product_service.application;

import com.rayssa.product_service.domain.Product;
import com.rayssa.product_service.domain.exception.InvalidProductException;
import com.rayssa.product_service.domain.exception.ProductNotFoundException;
import com.rayssa.product_service.infrastructure.persistence.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    @Test
    void createSavesProductBuiltFromInput() {
        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Product created = productService.create("Keyboard", "Mechanical", new BigDecimal("199.90"), 10);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());
        Product saved = captor.getValue();

        assertThat(created).isSameAs(saved);
        assertThat(saved.getName()).isEqualTo("Keyboard");
        assertThat(saved.getDescription()).isEqualTo("Mechanical");
        assertThat(saved.getPrice()).isEqualByComparingTo("199.90");
        assertThat(saved.getStock()).isEqualTo(10);
    }

    @Test
    void createRejectsInvalidInputWithoutSaving() {
        assertThatThrownBy(() -> productService.create("Mouse", null, BigDecimal.ZERO, 1))
                .isInstanceOf(InvalidProductException.class)
                .hasMessage("price must be greater than zero");

        verify(productRepository, never()).save(any());
    }

    @Test
    void findByIdReturnsProductWhenFound() {
        Product product = Product.create("Mouse", null, BigDecimal.TEN, 1);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        Product found = productService.findById(1L);

        assertThat(found).isSameAs(product);
    }

    @Test
    void findByIdThrowsWhenNotFound() {
        when(productRepository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.findById(7L))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessage("Product not found: 7");
    }

    @Test
    void updateChangesExistingProduct() {
        Product product = Product.create("Mouse", "Old", new BigDecimal("10.00"), 1);
        when(productRepository.findById(3L)).thenReturn(Optional.of(product));

        Product updated = productService.update(3L, "Keyboard", "New", new BigDecimal("299.90"), 5);

        assertThat(updated).isSameAs(product);
        assertThat(product.getName()).isEqualTo("Keyboard");
        assertThat(product.getDescription()).isEqualTo("New");
        assertThat(product.getPrice()).isEqualByComparingTo("299.90");
        assertThat(product.getStock()).isEqualTo(5);
        verify(productRepository).findById(3L);
    }

    @Test
    void updateThrowsWhenProductDoesNotExist() {
        when(productRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.update(9L, "Keyboard", null, BigDecimal.TEN, 1))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessage("Product not found: 9");

        verify(productRepository, never()).delete(any());
    }

    @Test
    void deleteRemovesExistingProduct() {
        Product product = Product.create("Mouse", null, BigDecimal.TEN, 1);
        when(productRepository.findById(4L)).thenReturn(Optional.of(product));

        productService.delete(4L);

        verify(productRepository).delete(product);
    }

    @Test
    void deleteThrowsWhenProductDoesNotExist() {
        when(productRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.delete(5L))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessage("Product not found: 5");

        verify(productRepository, never()).delete(any());
    }
}
