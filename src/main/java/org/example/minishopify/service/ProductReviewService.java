package org.example.minishopify.service;

import org.example.minishopify.model.ProductReview;
import org.example.minishopify.repository.ProductReviewRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductReviewService {

    private static final Logger log = LoggerFactory.getLogger(ProductReviewService.class);

    private final ProductReviewRepository reviews;
    private final ProductService products;

    public ProductReviewService(ProductReviewRepository reviews,
                                ProductService products) {
        this.reviews = reviews;
        this.products = products;
    }

    public List<ProductReview> getReviews(Long productId) {
        products.getProduct(productId);
        try {
            return reviews.findByProductIdOrderByCreatedAtDesc(productId);
        } catch (DataAccessException ex) {
            log.warn("Could not load reviews for product {}.", productId);
            throw new ReviewStorageUnavailableException(ex);
        }
    }

    public Long getShopIdForProduct(Long productId) {
        return products.getProduct(productId).getShop().getId();
    }

    public ProductReview addReview(Long productId, String customerName,
                                   int rating, String comment) {

        products.getProduct(productId);

        if (customerName == null || customerName.isBlank()) {
            throw new IllegalArgumentException("Please enter your name.");
        }

        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5.");
        }

        if (comment == null || comment.isBlank()) {
            throw new IllegalArgumentException("Please enter a comment.");
        }

        if (customerName.trim().length() > 100) {
            throw new IllegalArgumentException("Name must be 100 characters or fewer.");
        }

        if (comment.trim().length() > 1000) {
            throw new IllegalArgumentException("Comment must be 1000 characters or fewer.");
        }

        ProductReview review = new ProductReview(
                productId,
                customerName.trim(),
                rating,
                comment.trim()
        );

        try {
            return reviews.save(review);
        } catch (DataAccessException ex) {
            log.warn("Could not confirm review submission for product {}.", productId);
            throw new ReviewStorageUnavailableException(ex);
        }
    }
}
