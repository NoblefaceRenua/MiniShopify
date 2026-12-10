
package org.example.minishopify.web;

import org.example.minishopify.model.Product;
import org.example.minishopify.service.ProductReviewService;
import org.example.minishopify.service.ProductService;
import org.example.minishopify.service.ReviewStorageUnavailableException;
import org.example.minishopify.service.ShopService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.List;

@Controller
public class ProductReviewController {

    private final ProductReviewService reviews;
    private final ProductService products;
    private final ShopService shops;

    public ProductReviewController(
            ProductReviewService reviews,
            ProductService products,
            ShopService shops) {
        this.reviews = reviews;
        this.products = products;
        this.shops = shops;
    }

    @GetMapping("/merchant/shops/{id}/product-review/{productId}")
    public String showProductReviews(
            @PathVariable Long id,
            @PathVariable Long productId,
            Model model) {

        Product product = products.getProductInShop(id, productId);

        model.addAttribute("shop", shops.getShop(id));
        model.addAttribute("product", product);
        try {
            model.addAttribute("reviews", reviews.getReviews(productId));
            model.addAttribute("reviewsAvailable", true);
        } catch (ReviewStorageUnavailableException ex) {
            model.addAttribute("reviews", List.of());
            model.addAttribute("reviewsAvailable", false);
        }

        return "merchant/product-review";
    }

    @PostMapping("/merchant/shops/{id}/product-review/{productId}/reviews")
    public String addReview(
            @PathVariable Long id,
            @PathVariable Long productId,
            @RequestParam String customerName,
            @RequestParam int rating,
            @RequestParam String comment,
            RedirectAttributes redirect) {

        products.getProductInShop(id, productId);

        try {
            reviews.addReview(productId, customerName, rating, comment);
            redirect.addFlashAttribute(
                    "reviewMessage", "Your review has been submitted!");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("reviewError", ex.getMessage());
            retainReview(redirect, customerName, rating, comment);
        } catch (ReviewStorageUnavailableException ex) {
            redirect.addFlashAttribute("reviewError",
                    "We could not confirm your review was saved. Please check the reviews before submitting again.");
            retainReview(redirect, customerName, rating, comment);
        }

        return "redirect:/merchant/shops/" + id
                + "/product-review/" + productId;
    }

    private void retainReview(RedirectAttributes redirect, String customerName,
                              int rating, String comment) {
        redirect.addFlashAttribute("reviewCustomerName", customerName);
        redirect.addFlashAttribute("reviewRating", rating);
        redirect.addFlashAttribute("reviewComment", comment);
    }
}
