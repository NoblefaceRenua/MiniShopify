# Mini-Shopify

Mini-Shopify is a simplified e-commerce application developed for SYSC 4806.
Merchants create and edit shops, manage products and inventory, and upload
pictures. Customers browse/search shops, view product details, and submit
ratings and reviews. The final product is a catalog and review application.

The application uses Java 17, Spring Boot, Thymeleaf, PostgreSQL for
shops/products/images, and MongoDB for reviews. Java 21 is also supported by
the Java 17 build target.

[Deployed application](https://minishopify4806-aygwdka8gyhag3bg.northcentralus-01.azurewebsites.net/merchant)
| [Team Kanban board](https://github.com/users/NoblefaceRenua/projects/4/views/1)

## Final milestone scope

Implemented:

- Create and edit shops with names, descriptions, and categories/tags.
- Normalize tags to lowercase and remove duplicates.
- Browse shops and search names/tags using case-insensitive substring matching.
- Create, edit, and delete products; manage CAD prices and inventory quantities.
- Upload real PNG/JPEG pictures up to 5 MB, check their contents, and store
  them in PostgreSQL. Product edits can retain the existing picture.
- Browse shop catalogs and product details with pictures, descriptions,
  prices, and available stock.
- Submit customer names, ratings from 1 to 5, and reviews; display newest first.
- Validate forms and review content on the server.
- Keep product details available when reviews cannot load, with a retry link.
  Review submission is disabled during the outage. Failed submissions show a
  message and keep the entered text visible, including during an ongoing outage.
- Remove reviews before deleting their product. If review cleanup fails, retain
  the product and show an error so deletion can be retried.
- Automated unit/MVC integration tests, an ORM schema check, and an optional
  real MongoDB persistence test.
- GitHub Actions build/test workflows and Azure App Service deployment.

Outside the final scope: accounts/login, merchant ownership permissions, carts,
checkout, orders, payments, shop deletion, and review moderation. The UI exposes
the implemented catalog and review flows.

This is an academic prototype. Anyone who can access it can use merchant actions,
and reviews do not require a verified customer account.

## Run locally

Prerequisites: JDK 17 or 21 and Docker Compose for the local databases. The Maven
wrapper is included; a separate Maven installation is optional.

1. Start PostgreSQL and MongoDB from the repository root:

   ```bash
   docker compose up -d
   docker compose ps
   ```

   Wait for both services to be healthy. Data persists in named volumes.
   PostgreSQL uses the local development credentials in `docker-compose.yml`;
   the MongoDB port is bound to `127.0.0.1`.

2. Set the review connection in the same terminal that will run the application.

   PowerShell:

   ```powershell
   $env:MONGODB_URI = 'mongodb://localhost:27017'
   ```

   macOS/Linux:

   ```bash
   export MONGODB_URI='mongodb://localhost:27017'
   ```

   For MongoDB Atlas, use your Atlas connection string instead. The application
   does not automatically load a `.env` file.

3. Build, test, and run.

   Windows PowerShell:

   ```powershell
   .\mvnw.cmd clean verify
   java -jar target/mini-shopify.jar
   ```

   macOS/Linux:

   ```bash
   chmod +x mvnw
   ./mvnw clean verify
   java -jar target/mini-shopify.jar
   ```

   With Maven installed, `mvn clean verify` also works.

4. Visit http://localhost:8080, which redirects to `/merchant`.

In IntelliJ, import `pom.xml`, select JDK 17 or 21, set `MONGODB_URI` in the
`MiniShopifyApplication` run configuration, start the databases, and run that
class. Stop the local databases with `docker compose stop` when finished.

## Configuration

| Environment variable | Default / purpose |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/minishopify` |
| `DB_USERNAME` | `minishopify` for local development |
| `DB_PASSWORD` | `minishopify` for local development |
| `MONGODB_URI` | Required application connection string |
| `MONGODB_DATABASE` | `minishopify_reviews` |
| `REVIEW_TIMEOUT_MS` | `3000`; server selection, connection, and socket read timeout, each in milliseconds |
| `PORT` | `8080` |

Azure App Service supplies production database credentials and connection strings
through environment variables. The committed credentials are for local Compose
development only. Hibernate uses `ddl-auto=update` for the application and
`create-drop` for the isolated H2 test database.

## Testing

`clean verify` runs the default tests and packages the executable JAR. Relational
tests use a separate in-memory H2 database. Review MVC tests mock the MongoDB
repository to check success, validation, outages, and deletion retries without
a running MongoDB server.

The real MongoDB persistence test is opt-in. It verifies BSON mappings, review
round trips, newest-first ordering, product-specific cleanup, and preservation
of another product's reviews. Start local Compose MongoDB, then run:

```powershell
$env:MONGODB_TEST_URI = 'mongodb://localhost:27017'
.\mvnw.cmd '-Dtest=ProductReviewPersistenceTest' test
Remove-Item Env:MONGODB_TEST_URI
```

On macOS/Linux:

```bash
MONGODB_TEST_URI='mongodb://localhost:27017' ./mvnw -Dtest=ProductReviewPersistenceTest test
```

The test creates a randomly named `minishopify_test_...` database and drops it
afterward. It is skipped when `MONGODB_TEST_URI` is unset. The default suite alone
does not verify persistence against a live MongoDB server.

## Model UML

Only the three model classes appear here. All fields and public access/update
methods are shown; constructors are omitted for readability. The dotted review
dependency represents its scalar `productId`, not a Java `Product` field or a
JPA association.

Editable source: [models.mmd](schema%20and%20uml/models.mmd).

```mermaid
classDiagram
    class Shop {
        <<Entity>>
        -Long id
        -String name
        -String description
        -String tags
        +getId() Long
        +getName() String
        +getDescription() String
        +getTags() String
        +update(String name, String description, String tags) void
    }
    class Product {
        <<Entity>>
        -Long id
        -String name
        -String description
        -BigDecimal price
        -int inventoryQuantity
        -byte[] imageData
        -String imageContentType
        -Shop shop
        +getId() Long
        +getName() String
        +getDescription() String
        +getPrice() BigDecimal
        +getInventoryQuantity() int
        +getImageData() byte[]
        +getImageContentType() String
        +getShop() Shop
        +update(String name, String description, BigDecimal price, int inventoryQuantity) void
        +replaceImage(byte[] imageData, String imageContentType) void
    }
    class ProductReview {
        <<Document>>
        -String id
        -Long productId
        -String customerName
        -int rating
        -String comment
        -LocalDateTime createdAt
        +getId() String
        +getProductId() Long
        +getCustomerName() String
        +getRating() int
        +getComment() String
        +getCreatedAt() LocalDateTime
    }
    Product "0..*" --> "1" Shop : shop
    ProductReview ..> Product : productId logical reference
```

## PostgreSQL schema generated by Hibernate

[Generated PostgreSQL DDL](schema%20and%20uml/postgresql-schema.sql) is exported
from the actual `Shop` and `Product` mappings using Hibernate's PostgreSQL
dialect and Spring Boot's default physical naming strategy. It describes a fresh
schema, rather than a migration of an existing deployment.

Editable source: [postgresql-schema.mmd](schema%20and%20uml/postgresql-schema.mmd).

```mermaid
erDiagram
    SHOPS ||--o{ PRODUCTS : contains
    SHOPS {
        bigint id PK "generated identity; NOT NULL"
        varchar(100) name "NOT NULL"
        varchar(1000) description "NOT NULL"
        varchar(250) tags "NOT NULL"
    }
    PRODUCTS {
        bigint id PK "generated identity; NOT NULL"
        varchar(100) name "NOT NULL"
        varchar(1000) description "NOT NULL"
        numeric price "precision 12, scale 2; NOT NULL"
        integer inventory_quantity "NOT NULL"
        bytea image_data "NOT NULL"
        varchar(30) image_content_type "NOT NULL"
        bigint shop_id FK "NOT NULL"
    }
```

Mapping patterns used by the ORM:

- `@Entity` and `@Table` map the relational models to `shops` and `products`.
  Camel-case fields become snake-case columns, such as `inventoryQuantity`
  to `inventory_quantity`.
- `GenerationType.IDENTITY` produces `bigint generated by default as identity`
  primary keys. There is no separate ID table.
- The unidirectional `@ManyToOne` on `Product.shop` puts the non-null
  `shop_id` foreign key in `products`. Each product has one shop; each shop
  can have zero or more products. No join table is needed. `Shop` has no
  product collection; use `ProductRepository` to retrieve its products.
- `BigDecimal` with precision 12 and scale 2 becomes `numeric(12,2)`.
  Plain `byte[]` images become PostgreSQL `bytea`, rather than a BLOB/OID
  large-object mapping.
- Every persistent field in these two models is non-null, including primary
  keys. Length limits are reflected in the `varchar` columns.
- Tags remain a comma-separated `varchar(250)` field; there is no tag table.
- No ORM cascade or database `ON DELETE CASCADE` removes MongoDB reviews;
  cleanup is explicitly performed by the application.

## MongoDB document schema

Spring Data MongoDB maps `ProductReview` to `product_reviews`. Hibernate
does not create a review table. This diagram describes the stored document
shape, rather than a MongoDB collection validator.

Editable source: [mongodb-schema.mmd](schema%20and%20uml/mongodb-schema.mmd).

```mermaid
erDiagram
    PRODUCT_REVIEWS {
        ObjectId _id PK "Java String id; generated by MongoDB driver"
        long productId "logical reference to PostgreSQL products.id"
        string customerName "required; at most 100 characters"
        int rating "1 to 5"
        string comment "required; at most 1000 characters"
        date createdAt "Java LocalDateTime"
        string _class "Spring Data type metadata"
    }
```

For generated reviews, Java `String id` represents the BSON `ObjectId` stored in
`_id`. Spring Data also stores `_class` type metadata. `LocalDateTime` is
converted to a BSON date using the application's default time zone; BSON dates
have millisecond precision and do not retain a time-zone identifier. Required
content, length, and rating rules are enforced by the service rather than a
MongoDB validator.

`productId` is a logical reference to PostgreSQL `products.id`; neither database
enforces this cross-database relationship. Deletion removes matching reviews
first, then the relational product. A review-cleanup failure retains the product
for retry. The operations are not atomic: a later PostgreSQL failure can leave
the product without its former reviews, and concurrent review submission can
race with deletion. Distributed transactions and reconciliation of those races
are outside this milestone's scope.

## Keeping documentation in sync

When a model changes:

1. Run `mvn -Dtest=ModelSchemaTest test` or the wrapper equivalent. This exports
   PostgreSQL DDL to `target/generated-postgresql-schema.sql` without a database
   connection and compares it to the versioned SQL.
2. Inspect the differences. After accepting the mapping change, regenerate the
   snapshot with `mvn -Dtest=ModelSchemaTest -Dschema.update=true test`.
3. Update the Mermaid blocks above and their matching `.mmd` sources. Keep
   controllers, forms, services, and repositories out of the model UML.
4. Run `clean verify` and commit the models, diagrams, SQL, and tests together.

## Final demo and acceptance checks

1. Create a shop, search its name/tag, edit its description/tags, and confirm
   the new values appear.
2. Add a product with a PNG/JPEG, open its details, and follow its edit/back links.
3. Edit price and inventory without a new picture; confirm the picture remains.
   Try invalid price/stock values and confirm validation errors appear.
4. Submit a review and refresh to confirm persistence. Check newest-first order.
5. With local Compose, run `docker compose stop mongodb` and reload the product.
   Details and merchant actions remain available; reviews show an unavailable
   message instead of claiming that no reviews exist.
6. Attempt deletion while MongoDB is stopped. Confirm the product is retained
   and an error appears. Run `docker compose start mongodb`, reload, and retry;
   confirm the product and its review documents are removed.
7. Follow visible navigation links/forms and verify missing resources show
   the application's 404 page.
8. Show the UML, generated DDL, passing build, and completed Kanban tasks.

See [integration.md](integration.md) for the implemented routes and persistence
contracts. The existing GitHub Actions workflows test/package changes and deploy
the main branch to the team's Azure App Service.
