package com.rayssa.product_service.infrastructure.persistence;

import com.rayssa.product_service.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
}
