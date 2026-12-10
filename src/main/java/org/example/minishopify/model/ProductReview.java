package org.example.minishopify.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "product_reviews")
public class ProductReview {

    @Id
    private String id;

    private Long productId;
    private String customerName;
    private int rating;
    private String comment;
    private LocalDateTime createdAt;

    public ProductReview() {
    }

    public ProductReview(Long productId, String customerName,
                         int rating, String comment) {
        this.productId = productId;
        this.customerName = customerName;
        this.rating = rating;
        this.comment = comment;
        this.createdAt = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public int getRating() {
        return rating;
    }

    public String getComment() {
        return comment;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}