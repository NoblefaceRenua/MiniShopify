# Application integration contract

The final milestone delivers a shared shop catalog and review application.
See [README.md](README.md) for scope, setup, diagrams, and the demo checklist.

## Shared models and persistence

Package root: `org.example.minishopify`.

- `model.Shop`: JPA entity with id, name, description, and normalized tags.
- `model.Product`: JPA entity with id, name, description, BigDecimal price,
  inventoryQuantity, imageData, imageContentType, and shop.
- `model.ProductReview`: MongoDB document with id, productId, customerName,
  rating, comment, and createdAt.
- PostgreSQL stores shops/products/images. MongoDB stores reviews.
- The product-to-shop relationship is unidirectional. There is no
  `shop.getProducts()`; query `ProductRepository.findByShopIdOrderByIdAsc(id)`.
- A review's `productId` is a logical cross-database reference, not a foreign key.
- Tags are lowercase comma-separated strings. Dashboard search matches
  substrings in shop names or tags, ignoring case.
- Inventory stores available quantity, not a SKU or purchase record.

Reuse the existing models. Update the UML, schema diagrams, versioned
PostgreSQL DDL, and affected tests when fields or relationships change.

## Implemented HTML routes

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/` | Redirect to dashboard |
| GET | `/merchant?q=...` | Browse/search shops |
| GET | `/merchant/shops/new` | New shop form |
| POST | `/merchant/shops` | Create shop |
| GET | `/merchant/shops/{id}` | Shop catalog |
| GET | `/merchant/shops/{id}/edit` | Prefilled shop edit form |
| POST | `/merchant/shops/{id}/edit` | Update shop |
| GET | `/merchant/shops/{id}/products/new` | New product form |
| POST | `/merchant/shops/{id}/products` | Create product |
| GET | `/merchant/shops/{id}/products/{productId}/edit` | Prefilled product edit form |
| POST | `/merchant/shops/{id}/products/{productId}` | Update product |
| POST | `/merchant/shops/{id}/products/{productId}/delete` | Remove reviews, then delete product |
| GET | `/merchant/shops/{id}/product-review/{productId}` | Product details and reviews |
| POST | `/merchant/shops/{id}/product-review/{productId}/reviews` | Submit review |
| GET | `/products/{id}/image` | Stored PNG/JPEG bytes |

POST routes accept form fields, not JSON. Product create/update use multipart
forms with `name`, `description`, `price`, `inventoryQuantity`, and `image`.
Pictures are required on creation and optional on edit. Shop forms use `name`,
`description`, and `tags`; reviews use `customerName`, `rating`, and `comment`.

Successful saves redirect to the relevant shop/product page. Shop/product
validation errors redisplay the form. Review validation/storage failures redirect
back with a message and submitted values. Missing products or a product ID
paired with the wrong shop return 404 before review operations run. These checks
verify the product/shop relationship; there is no user authentication or
merchant ownership verification.

## Review availability and deletion policy

Review reads/writes translate Spring Data storage failures into a dedicated
service exception. Product pages catch that exception, retain product details,
and display an unavailable message and retry link. The review form stays visible
but is disabled while reads are unavailable. Failed submissions retain input and do not claim
success; users are advised to check reviews before resubmitting because a timeout
can occur after a write reaches the server.

MongoDB selection, connection, and socket read timeouts each default to 3000 ms
and can be adjusted with `REVIEW_TIMEOUT_MS`.

`ProductService.deleteProduct` verifies the product's shop, removes reviews
with `ProductReviewRepository.deleteByProductId`, then deletes the JPA product.
If review cleanup fails, SQL deletion is not attempted, and the user returns to
the product with an error. Cleanup can be retried when no reviews remain.

PostgreSQL and MongoDB do not share a transaction. A SQL deletion failure after
review cleanup can leave reviews already removed. Concurrent review submission
can also race with deletion. This policy covers ordinary deletion and
MongoDB-outage paths; it does not provide distributed atomicity.

## Integration and release checks

1. Retain the package root, application entry point, and compatible JDK settings.
2. Use the existing database configuration and keep production credentials in
   environment variables.
3. Run `clean verify`. The H2/MVC suite does not require a live MongoDB server.
4. Run the opt-in `ProductReviewPersistenceTest` against local MongoDB to
   verify document mappings, ordering, and cleanup; see the README command.
5. Update diagrams/DDL with the models and review the demo checklist.
6. Open a PR, follow the team's review process, and deploy integrated main
   through the existing Azure workflow.

Accounts, checkout, orders, payments, shop deletion, and review moderation are
outside the final milestone. There are no customer `/shops` routes in this build;
customer browsing uses the implemented catalog routes above.
