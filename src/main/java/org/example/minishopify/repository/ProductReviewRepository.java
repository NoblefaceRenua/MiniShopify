package org.example.minishopify.repository;

import org.example.minishopify.model.ProductReview;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ProductReviewRepository
        extends MongoRepository<ProductReview, String> {

    List<ProductReview> findByProductIdOrderByCreatedAtDesc(Long productId);

    long deleteByProductId(Long productId);
}
