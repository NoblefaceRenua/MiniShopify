package org.example.minishopify.web;

import org.example.minishopify.model.ProductReview;
import org.example.minishopify.service.ProductReviewService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ProductReviewController {

    private final ProductReviewService reviews;

    public ProductReviewController(ProductReviewService reviews) {
        this.reviews = reviews;
    }

    @PostMapping("/products/{productId}/reviews")
    public String addReview(
            @PathVariable Long productId,
            @RequestParam String customerName,
            @RequestParam int rating,
            @RequestParam String comment,
            RedirectAttributes redirect) {

        try {
            reviews.addReview(productId, customerName, rating, comment);
            redirect.addFlashAttribute("reviewMessage", "Your review has been submitted!");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("reviewError", ex.getMessage());
        }

        return "redirect:/merchant/shops/" +
                reviews.getShopIdForProduct(productId);
    }
}