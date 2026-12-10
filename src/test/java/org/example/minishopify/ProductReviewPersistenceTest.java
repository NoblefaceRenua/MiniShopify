package org.example.minishopify;

import java.util.Date;
import java.util.List;
import java.util.UUID;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.example.minishopify.config.MongoClientConfiguration;
import org.example.minishopify.model.ProductReview;
import org.example.minishopify.repository.ProductReviewRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.mongo.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.junit.jupiter.api.Assertions.*;

@DataMongoTest
@Import(MongoClientConfiguration.class)
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "MONGODB_TEST_URI", matches = ".+")
class ProductReviewPersistenceTest {
    private static final String DATABASE = "minishopify_test_" + UUID.randomUUID().toString().replace("-", "");

    @Autowired ProductReviewRepository reviews;
    @Autowired MongoTemplate mongo;

    @DynamicPropertySource
    static void mongoProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", () -> System.getenv("MONGODB_TEST_URI"));
        registry.add("spring.data.mongodb.database", () -> DATABASE);
    }

    @AfterEach
    void dropIsolatedTestDatabase() {
        mongo.getDb().drop();
    }

    @Test
    void reviewsRoundTripSortAndDeleteOnlyForTheirProduct() {
        ProductReview older = reviews.save(new ProductReview(101L, "Avery", 4, "Good shirt"));
        ProductReview newer = reviews.save(new ProductReview(101L, "Sam", 5, "Great shirt"));
        ProductReview other = reviews.save(new ProductReview(202L, "Alex", 3, "Different product"));
        mongo.updateFirst(Query.query(Criteria.where("id").is(older.getId())),
                Update.update("createdAt", new Date(1000)), ProductReview.class);
        mongo.updateFirst(Query.query(Criteria.where("id").is(newer.getId())),
                Update.update("createdAt", new Date(2000)), ProductReview.class);

        List<ProductReview> found = reviews.findByProductIdOrderByCreatedAtDesc(101L);
        assertEquals(List.of(newer.getId(), older.getId()),
                found.stream().map(ProductReview::getId).toList());
        assertEquals("Sam", found.get(0).getCustomerName());
        assertEquals(5, found.get(0).getRating());
        assertEquals("Great shirt", found.get(0).getComment());
        assertNotNull(found.get(0).getCreatedAt());

        Document stored = mongo.getCollection("product_reviews")
                .find(new Document("_id", new ObjectId(newer.getId()))).first();
        assertNotNull(stored);
        assertInstanceOf(ObjectId.class, stored.get("_id"));
        assertInstanceOf(Long.class, stored.get("productId"));
        assertInstanceOf(Integer.class, stored.get("rating"));
        assertInstanceOf(Date.class, stored.get("createdAt"));
        assertEquals(ProductReview.class.getName(), stored.getString("_class"));

        assertEquals(2, reviews.deleteByProductId(101L));
        assertTrue(reviews.findByProductIdOrderByCreatedAtDesc(101L).isEmpty());
        assertTrue(reviews.findById(other.getId()).isPresent());
        assertEquals(0, reviews.deleteByProductId(101L));
    }
}
