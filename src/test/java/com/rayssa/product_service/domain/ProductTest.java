package com.rayssa.product_service.domain;

import com.rayssa.product_service.domain.exception.InvalidProductException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductTest {

    @Test
    void createStoresValidFieldsAndNormalizesInput() {
        Product product = Product.create("  Keyboard  ", "  Mechanical keyboard  ", new BigDecimal("199.9"), 10);

        assertThat(product.getId()).isNull();
        assertThat(product.getName()).isEqualTo("Keyboard");
        assertThat(product.getDescription()).isEqualTo("Mechanical keyboard");
        assertThat(product.getPrice()).isEqualByComparingTo("199.90");
        assertThat(product.getPrice().scale()).isEqualTo(2);
        assertThat(product.getStock()).isEqualTo(10);
    }

    @Test
    void createAllowsNullDescriptionAndZeroStock() {
        Product product = Product.create("Mouse", null, new BigDecimal("50.00"), 0);

        assertThat(product.getDescription()).isNull();
        assertThat(product.getStock()).isZero();
    }

    @Test
    void createRejectsBlankOrNullName() {
        assertThatThrownBy(() -> Product.create("   ", null, BigDecimal.TEN, 1))
                .isInstanceOf(InvalidProductException.class)
                .hasMessage("name is required");
        assertThatThrownBy(() -> Product.create(null, null, BigDecimal.TEN, 1))
                .isInstanceOf(InvalidProductException.class)
                .hasMessage("name is required");
    }

    @Test
    void createRejectsNameTooLong() {
        String name = "a".repeat(101);

        assertThatThrownBy(() -> Product.create(name, null, BigDecimal.TEN, 1))
                .isInstanceOf(InvalidProductException.class)
                .hasMessage("name must have at most 100 characters");
    }

    @Test
    void createRejectsDescriptionTooLong() {
        String description = "a".repeat(501);

        assertThatThrownBy(() -> Product.create("Mouse", description, BigDecimal.TEN, 1))
                .isInstanceOf(InvalidProductException.class)
                .hasMessage("description must have at most 500 characters");
    }

    @Test
    void createRejectsNullOrNonPositivePrice() {
        assertThatThrownBy(() -> Product.create("Mouse", null, null, 1))
                .isInstanceOf(InvalidProductException.class)
                .hasMessage("price must be greater than zero");
        assertThatThrownBy(() -> Product.create("Mouse", null, BigDecimal.ZERO, 1))
                .isInstanceOf(InvalidProductException.class)
                .hasMessage("price must be greater than zero");
        assertThatThrownBy(() -> Product.create("Mouse", null, new BigDecimal("-0.01"), 1))
                .isInstanceOf(InvalidProductException.class)
                .hasMessage("price must be greater than zero");
    }

    @Test
    void createRejectsPriceWithMoreThanTwoDecimalPlacesOrTooLarge() {
        assertThatThrownBy(() -> Product.create("Mouse", null, new BigDecimal("10.123"), 1))
                .isInstanceOf(InvalidProductException.class)
                .hasMessage("price must have at most 2 decimal places");
        assertThatThrownBy(() -> Product.create("Mouse", null, new BigDecimal("100000000.00"), 1))
                .isInstanceOf(InvalidProductException.class)
                .hasMessage("price must be less than 100000000");
    }

    @Test
    void createAcceptsMaximumBoundaries() {
        Product product = Product.create(
                "a".repeat(100),
                "b".repeat(500),
                new BigDecimal("99999999.99"),
                0
        );

        assertThat(product.getName()).hasSize(100);
        assertThat(product.getDescription()).hasSize(500);
        assertThat(product.getPrice()).isEqualByComparingTo("99999999.99");
    }

    @Test
    void createRejectsNullAndNegativeStock() {
        assertThatThrownBy(() -> Product.create("Mouse", null, BigDecimal.TEN, null))
                .isInstanceOf(InvalidProductException.class)
                .hasMessage("stock must not be negative");
        assertThatThrownBy(() -> Product.create("Mouse", null, BigDecimal.TEN, -1))
                .isInstanceOf(InvalidProductException.class)
                .hasMessage("stock must not be negative");
    }

    @Test
    void updateChangesFieldsWhenInputIsValid() {
        Product product = Product.create("Mouse", "Old", new BigDecimal("10.00"), 1);

        product.update("  Keyboard  ", "  New  ", new BigDecimal("199.9"), 5);

        assertThat(product.getName()).isEqualTo("Keyboard");
        assertThat(product.getDescription()).isEqualTo("New");
        assertThat(product.getPrice()).isEqualByComparingTo("199.90");
        assertThat(product.getStock()).isEqualTo(5);
    }

    @Test
    void updatePreservesPreviousStateWhenInputIsInvalid() {
        Product product = Product.create("Mouse", "Old", new BigDecimal("10.00"), 1);

        assertThatThrownBy(() -> product.update("", "New", new BigDecimal("20.00"), 2))
                .isInstanceOf(InvalidProductException.class);

        assertThat(product.getName()).isEqualTo("Mouse");
        assertThat(product.getDescription()).isEqualTo("Old");
        assertThat(product.getPrice()).isEqualByComparingTo("10.00");
        assertThat(product.getStock()).isEqualTo(1);
    }
}
