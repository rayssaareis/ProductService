package com.rayssa.product_service.domain;

import com.rayssa.product_service.domain.exception.InvalidProductException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

import java.math.BigDecimal;

@Entity
@Table(name = "products")
@Getter
public class Product {

    private static final int NAME_MAX_LENGTH = 100;
    private static final int DESCRIPTION_MAX_LENGTH = 500;
    private static final int PRICE_INTEGER_DIGITS = 8;
    private static final int PRICE_SCALE = 2;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = NAME_MAX_LENGTH)
    private String name;

    @Column(length = DESCRIPTION_MAX_LENGTH)
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private Integer stock;

    protected Product() {
        // Exigido pelo Hibernate; invariantes são aplicadas em create/update.
    }

    private Product(String name, String description, BigDecimal price, Integer stock) {
        apply(name, description, price, stock);
    }

    public static Product create(String name, String description, BigDecimal price, Integer stock) {
        return new Product(name, description, price, stock);
    }

    public void update(String name, String description, BigDecimal price, Integer stock) {
        apply(name, description, price, stock);
    }

    private void apply(String name, String description, BigDecimal price, Integer stock) {
        validate(name, description, price, stock);
        this.name = name.trim();
        this.description = description == null ? null : description.trim();
        this.price = normalizePrice(price);
        this.stock = stock;
    }

    private static void validate(String name, String description, BigDecimal price, Integer stock) {
        if (name == null || name.isBlank()) {
            throw new InvalidProductException("name is required");
        }
        if (name.trim().length() > NAME_MAX_LENGTH) {
            throw new InvalidProductException("name must have at most " + NAME_MAX_LENGTH + " characters");
        }
        if (description != null && description.trim().length() > DESCRIPTION_MAX_LENGTH) {
            throw new InvalidProductException("description must have at most " + DESCRIPTION_MAX_LENGTH + " characters");
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidProductException("price must be greater than zero");
        }
        BigDecimal strippedPrice = price.stripTrailingZeros();
        int integerDigits = strippedPrice.precision() - strippedPrice.scale();
        if (strippedPrice.scale() > PRICE_SCALE) {
            throw new InvalidProductException("price must have at most " + PRICE_SCALE + " decimal places");
        }
        if (integerDigits > PRICE_INTEGER_DIGITS) {
            throw new InvalidProductException("price must be less than 100000000");
        }
        if (stock == null || stock < 0) {
            throw new InvalidProductException("stock must not be negative");
        }
    }

    private static BigDecimal normalizePrice(BigDecimal price) {
        return price.setScale(PRICE_SCALE);
    }
}
