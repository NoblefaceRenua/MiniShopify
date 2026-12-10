package org.example.minishopify.service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import javax.imageio.ImageIO;
import org.example.minishopify.model.Product;
import org.example.minishopify.model.Shop;
import org.example.minishopify.repository.ProductRepository;
import org.example.minishopify.repository.ProductReviewRepository;
import org.example.minishopify.web.ProductForm;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProductService {
    private static final Logger log = LoggerFactory.getLogger(ProductService.class);
    private final ProductRepository products;
    private final ShopService shops;
    private final ProductReviewRepository reviews;

    public ProductService(ProductRepository products, ShopService shops,
                          ProductReviewRepository reviews) {
        this.products = products;
        this.shops = shops;
        this.reviews = reviews;
    }

    public List<Product> listProducts(Long shopId) {
        return products.findByShopIdOrderByIdAsc(shopId);
    }

    public Product getProduct(Long id) {
        return products.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    public Product addProduct(Long shopId, ProductForm form) {
        Shop shop = shops.getShop(shopId);
        MultipartFile file = form.getImage();
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Choose a PNG or JPEG picture.");
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new IllegalArgumentException("Picture must be 5 MB or smaller.");
        }
        try {
            byte[] bytes = file.getBytes();
            // Check the actual file content instead of trusting its filename.
            String type = imageType(bytes);
            if (ImageIO.read(new ByteArrayInputStream(bytes)) == null) {
                throw new IllegalArgumentException("The picture could not be read.");
            }
            return products.save(new Product(form.getName().trim(),
                    form.getDescription().trim(), form.getPrice(),
                    form.getInventoryQuantity(), bytes, type, shop));
        } catch (IOException ex) {
            throw new IllegalArgumentException("The picture could not be read.");
        }
    }

    private String imageType(byte[] data) {
        byte[] png = {(byte) 137, 80, 78, 71, 13, 10, 26, 10};
        if (data.length >= 8 && java.util.Arrays.equals(png,
                java.util.Arrays.copyOf(data, 8))) return "image/png";
        if (data.length >= 3 && (data[0] & 255) == 255 &&
                (data[1] & 255) == 216 && (data[2] & 255) == 255) return "image/jpeg";
        throw new IllegalArgumentException("Only PNG and JPEG pictures are supported.");
    }

    public Product getProductInShop(Long shopId, Long productId) {
        Product product = getProduct(productId);               // 404 if the product doesn't exist
        if (!product.getShop().getId().equals(shopId)) {       // wrong shop in the URL
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found");
        }
        return product;
    }

    public Product updateProduct(Long shopId, Long productId, ProductForm form) {
        Product product = getProductInShop(shopId, productId);
        MultipartFile file = form.getImage();
        if (file != null && !file.isEmpty()) {
            if (file.getSize() > 5 * 1024 * 1024) {
                throw new IllegalArgumentException("Picture must be 5 MB or smaller.");
            }
            try {
                byte[] bytes = file.getBytes();
                String type = imageType(bytes);
                if (ImageIO.read(new ByteArrayInputStream(bytes)) == null) {
                    throw new IllegalArgumentException("The picture could not be read.");
                }
                product.replaceImage(bytes, type);
            } catch (IOException ex) {
                throw new IllegalArgumentException("The picture could not be read.");
            }
        }
        product.update(form.getName().trim(), form.getDescription().trim(),
                form.getPrice(), form.getInventoryQuantity());
        return products.save(product);
    }

    public void deleteProduct(Long shopId, Long productId) {
        Product product = getProductInShop(shopId, productId);
        // MongoDB and PostgreSQL do not share a transaction. Keep the product if
        // review cleanup fails so the user can retry rather than orphan reviews.
        try {
            reviews.deleteByProductId(productId);
        } catch (DataAccessException ex) {
            log.warn("Review cleanup failed; retaining product {}.", productId);
            throw new ReviewStorageUnavailableException(ex);
        }
        products.delete(product);
    }


}
