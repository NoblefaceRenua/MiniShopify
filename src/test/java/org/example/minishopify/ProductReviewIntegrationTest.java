package org.example.minishopify;

import java.math.BigDecimal;
import java.util.List;

import org.example.minishopify.model.Product;
import org.example.minishopify.model.ProductReview;
import org.example.minishopify.model.Shop;
import org.example.minishopify.repository.ProductRepository;
import org.example.minishopify.repository.ProductReviewRepository;
import org.example.minishopify.repository.ShopRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductReviewIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ShopRepository shops;
    @Autowired ProductRepository products;

    @MockitoBean
    ProductReviewRepository reviews;

    private static final byte[] PNG = {
            (byte) 137, 80, 78, 71, 13, 10, 26, 10
    };

    private Shop shop;
    private Product product;
    private String productUrl;

    @BeforeEach
    void setUp() {
        products.deleteAll();
        shops.deleteAll();

        shop = shops.save(
                new Shop("Clothing Store", "Clothes and accessories", "clothes")
        );

        product = products.save(
                new Product(
                        "Green Shirt",
                        "Cotton shirt",
                        new BigDecimal("19.95"),
                        8,
                        PNG,
                        "image/png",
                        shop
                )
        );

        productUrl = "/merchant/shops/" + shop.getId()
                + "/product-review/" + product.getId();

        when(reviews.findByProductIdOrderByCreatedAtDesc(product.getId()))
                .thenReturn(List.of());
    }

    @Test
    void productPageLoads() throws Exception {
        mvc.perform(get(productUrl))
                .andExpect(status().isOk())
                .andExpect(model().attribute("reviewsAvailable", true))
                .andExpect(view().name("merchant/product-review"))
                .andExpect(content().string(containsString("Green Shirt")))
                .andExpect(content().string(containsString("Customer Reviews")))
                .andExpect(content().string(containsString("Leave a Review")))
                .andExpect(content().string(containsString("No reviews yet")));
    }

    @Test
    void shopDisplaysProductLink() throws Exception {
        mvc.perform(get("/merchant/shops/" + shop.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(productUrl)))
                .andExpect(content().string(containsString("Green Shirt")));
    }

    @Test
    void existingReviewsAreDisplayed() throws Exception {
        ProductReview review = new ProductReview(
                product.getId(),
                "John",
                5,
                "Excellent product!"
        );

        when(reviews.findByProductIdOrderByCreatedAtDesc(product.getId()))
                .thenReturn(List.of(review));

        mvc.perform(get(productUrl))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("John")))
                .andExpect(content().string(containsString("Excellent product!")))
                .andExpect(content().string(containsString("5 / 5")));

        verify(reviews).findByProductIdOrderByCreatedAtDesc(product.getId());
    }

    @Test
    void validReviewIsSubmitted() throws Exception {
        when(reviews.save(any(ProductReview.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        mvc.perform(post(productUrl + "/reviews")
                        .param("customerName", " John ")
                        .param("rating", "5")
                        .param("comment", " Great product! "))
                .andExpect(redirectedUrl(productUrl))
                .andExpect(flash().attribute(
                        "reviewMessage",
                        "Your review has been submitted!"
                ));

        ArgumentCaptor<ProductReview> captor =
                ArgumentCaptor.forClass(ProductReview.class);

        verify(reviews).save(captor.capture());

        ProductReview saved = captor.getValue();

        assertEquals(product.getId(), saved.getProductId());
        assertEquals("John", saved.getCustomerName());
        assertEquals(5, saved.getRating());
        assertEquals("Great product!", saved.getComment());
        assertNotNull(saved.getCreatedAt());
    }

    @Test
    void invalidRatingIsRejected() throws Exception {
        mvc.perform(post(productUrl + "/reviews")
                        .param("customerName", "John")
                        .param("rating", "6")
                        .param("comment", "Great product!"))
                .andExpect(redirectedUrl(productUrl))
                .andExpect(flash().attribute(
                        "reviewError",
                        "Rating must be between 1 and 5."
                ));

        verify(reviews, never()).save(any(ProductReview.class));
    }

    @Test
    void blankCustomerNameIsRejected() throws Exception {
        mvc.perform(post(productUrl + "/reviews")
                        .param("customerName", " ")
                        .param("rating", "5")
                        .param("comment", "Great product!"))
                .andExpect(redirectedUrl(productUrl))
                .andExpect(flash().attribute(
                        "reviewError",
                        "Please enter your name."
                ));

        verify(reviews, never()).save(any(ProductReview.class));
    }

    @Test
    void blankCommentIsRejected() throws Exception {
        mvc.perform(post(productUrl + "/reviews")
                        .param("customerName", "John")
                        .param("rating", "5")
                        .param("comment", " "))
                .andExpect(redirectedUrl(productUrl))
                .andExpect(flash().attribute(
                        "reviewError",
                        "Please enter a comment."
                ));

        verify(reviews, never()).save(any(ProductReview.class));
    }

    @Test
    void missingProductReturns404() throws Exception {
        mvc.perform(get("/merchant/shops/" + shop.getId()
                        + "/product-review/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void cannotAccessProductThroughAnotherShop() throws Exception {
        Shop other = shops.save(
                new Shop("Other Shop", "Another store", "shoes")
        );

        mvc.perform(get("/merchant/shops/" + other.getId()
                        + "/product-review/" + product.getId()))
                .andExpect(status().isNotFound());

        verify(reviews, never())
                .findByProductIdOrderByCreatedAtDesc(anyLong());
    }

    @Test
    void cannotReviewProductThroughAnotherShop() throws Exception {
        Shop other = shops.save(
                new Shop("Other Shop", "Another store", "shoes")
        );

        mvc.perform(post("/merchant/shops/" + other.getId()
                        + "/product-review/" + product.getId() + "/reviews")
                        .param("customerName", "John")
                        .param("rating", "5")
                        .param("comment", "Great product!"))
                .andExpect(status().isNotFound());

        verify(reviews, never()).save(any(ProductReview.class));
    }

    @Test
    void productDetailsRemainUsableWhenReviewsAreUnavailableAndRecoverOnRetry() throws Exception {
        when(reviews.findByProductIdOrderByCreatedAtDesc(product.getId()))
                .thenThrow(new DataAccessResourceFailureException("private connection details"))
                .thenReturn(List.of());

        mvc.perform(get(productUrl))
                .andExpect(status().isOk())
                .andExpect(model().attribute("reviewsAvailable", false))
                .andExpect(content().string(containsString("Green Shirt")))
                .andExpect(content().string(containsString("19.95")))
                .andExpect(content().string(containsString("Edit Product")))
                .andExpect(content().string(containsString("Delete Product")))
                .andExpect(content().string(containsString("Reviews are temporarily unavailable")))
                .andExpect(content().string(containsString("href=\"" + productUrl + "\"")))
                .andExpect(content().string(not(containsString("No reviews yet"))))
                .andExpect(content().string(matchesPattern("(?s).*<fieldset[^>]*disabled[^>]*>.*")))
                .andExpect(content().string(not(containsString("private connection details"))));

        mvc.perform(get(productUrl))
                .andExpect(status().isOk())
                .andExpect(model().attribute("reviewsAvailable", true))
                .andExpect(content().string(containsString("Submit Review")))
                .andExpect(content().string(not(matchesPattern("(?s).*<fieldset[^>]*disabled[^>]*>.*"))))
                .andExpect(content().string(not(containsString("Reviews are temporarily unavailable"))));
    }

    @Test
    void failedReviewSubmissionShowsHelpfulMessageAndPreservesInput() throws Exception {
        when(reviews.save(any(ProductReview.class)))
                .thenThrow(new DataAccessResourceFailureException("private connection details"));

        var result = mvc.perform(post(productUrl + "/reviews")
                        .param("customerName", "Avery")
                        .param("rating", "4")
                        .param("comment", "Comfortable shirt"))
                .andExpect(redirectedUrl(productUrl))
                .andExpect(flash().attribute("reviewCustomerName", "Avery"))
                .andExpect(flash().attribute("reviewRating", 4))
                .andExpect(flash().attribute("reviewComment", "Comfortable shirt"))
                .andExpect(flash().attribute("reviewError", containsString("could not confirm")))
                .andReturn();

        assertFalse(result.getFlashMap().containsKey("reviewMessage"));
        mvc.perform(get(productUrl).flashAttrs(result.getFlashMap()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("could not confirm")))
                .andExpect(content().string(containsString("value=\"Avery\"")))
                .andExpect(content().string(matchesPattern(
                        "(?s).*<option value=\"4\"[^>]*selected[^>]*>4 - Good</option>.*")))
                .andExpect(content().string(matchesPattern(
                        "(?s).*<textarea[^>]*>Comfortable shirt</textarea>.*")))
                .andExpect(content().string(not(containsString("private connection details"))));

        when(reviews.findByProductIdOrderByCreatedAtDesc(product.getId()))
                .thenThrow(new DataAccessResourceFailureException("private connection details"));
        mvc.perform(get(productUrl).flashAttrs(result.getFlashMap()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"Avery\"")))
                .andExpect(content().string(containsString("Comfortable shirt")))
                .andExpect(content().string(matchesPattern("(?s).*<fieldset[^>]*disabled[^>]*>.*")));
    }
}
