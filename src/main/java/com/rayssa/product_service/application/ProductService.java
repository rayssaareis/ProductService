package com.rayssa.product_service.application;

import com.rayssa.product_service.domain.Product;
import com.rayssa.product_service.domain.exception.ProductNotFoundException;
import com.rayssa.product_service.infrastructure.persistence.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class ProductService {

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
}
