package com.rayssa.product_service.application;

import com.rayssa.product_service.application.exception.InvalidPaginationException;
import com.rayssa.product_service.domain.Product;
import com.rayssa.product_service.domain.exception.ProductNotFoundException;
import com.rayssa.product_service.infrastructure.persistence.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class ProductService {

    private static final int MAX_PAGE_SIZE = 100;

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public Product create(String name, String description, BigDecimal price, Integer stock) {
        Product product = Product.create(name, description, price, stock);
        return productRepository.save(product);
    }

    @Transactional(readOnly = true)
    public Page<Product> list(int page, int size) {
        validatePagination(page, size);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        return productRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Product findById(Long id) {
        return getProductOrThrow(id);
    }

    @Transactional
    public Product update(Long id, String name, String description, BigDecimal price, Integer stock) {
        Product product = getProductOrThrow(id);
        product.update(name, description, price, stock);
        return product;
    }

    @Transactional
    public void delete(Long id) {
        Product product = getProductOrThrow(id);
        productRepository.delete(product);
    }

    private Product getProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    private static void validatePagination(int page, int size) {
        if (page < 0) {
            throw new InvalidPaginationException("Parameter 'page' must be greater than or equal to 0");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidPaginationException("Parameter 'size' must be between 1 and " + MAX_PAGE_SIZE);
        }
    }
}
