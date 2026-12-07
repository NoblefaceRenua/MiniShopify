# Mini-Shopify

Mini-Shopify is a simplified e-commerce application developed
as part of the SYSC 4806 course. The application allows
merchants to create and manage shops, list products, and
manage their inventory. Customers can browse shops, explore
products, and submit product reviews.

The application is built using Spring Boot and Thymeleaf,
with PostgreSQL for relational data and MongoDB Atlas for
product reviews. It is deployed on Microsoft Azure.

### Here is the link to the MiniShopify application 
[Minishopify](https://minishopify4806-aygwdka8gyhag3bg.northcentralus-01.azurewebsites.net/merchant)

## Project Management

The team uses GitHub Projects to track development tasks,
weekly scrums, feature implementations, and project progress
across all three milestones.

[GitHub Kanban Board](https://github.com/users/NoblefaceRenua/projects/4/views/1)

## Run in IntelliJ

1. Extract the ZIP and open the folder containing `pom.xml` in IntelliJ.
2. Import it as a Maven project and choose JDK 17 or 21.
3. Run `MiniShopifyApplication`.
4. Visit http://localhost:8080 (redirects to `/merchant`).

The project targets Java 17 bytecode, which also runs on Java 21. Keep the CI,
Maven compiler settings, and Azure runtime compatible when integrating with your
team's project. This is a standalone contribution; do not overwrite your team's
existing `pom.xml`, application entry point, or workflow without integrating them.

## Build, test, package, and run

With Maven installed:

```bash
mvn clean verify
java -jar target/mini-shopify.jar
```

With the included wrapper on macOS/Linux:

```bash
chmod +x mvnw
./mvnw clean verify
java -jar target/mini-shopify.jar
```

Windows: `mvnw.cmd clean verify`.

IntelliJ's Maven panel can also run Lifecycle -> verify. The tests use a separate
in-memory H2 database and do not erase your application's saved data.

## Implemented

- Shop form: name, description, and comma-separated categories/tags.
- Normalized lowercase tags, with duplicate tags removed.
- Merchant dashboard showing stored shops.
- Product form: name, description, price in CAD, inventory quantity, picture.
- Actual PNG/JPEG upload (up to 5 MB), stored in the database.
- Product picture endpoint; pictures are checked using their content.
- Shop catalog with picture, description, price, and stock quantity.
- Server-side form validation for required fields, positive prices, and
  nonnegative inventory.
- MVC integration tests and a service unit test.
- GitHub Actions workflow to test and package on pushes and pull requests.
- Shop search by name and category/tags.
- Dedicated product details page.
- Customer product reviews and ratings.
- MongoDB Atlas integration for product review storage.
- PostgreSQL integration for shop and product persistence.
- Automated unit and integration testing.
- Application deployment on Microsoft Azure.

## Known Limitations

Mini-Shopify is an academic e-commerce application with a
limited scope. The application does not currently implement
user authentication, merchant ownership verification, or
role-based access control.

Real-world payment processing is outside the scope of
the project. Product reviews can be submitted without
a verified customer account.

See [INTEGRATION.md](INTEGRATION.md) before combining contributions.

## Data Persistence

Mini-Shopify uses two database technologies:

- PostgreSQL: Stores shops, products, product images,
  and associated relational data.
- MongoDB Atlas: Stores customer product reviews and ratings.

The application uses a separate in-memory H2 database
for relational database testing.

Database credentials and connection strings are configured
through environment variables and are not committed to
the repository.

## Azure Deployment

Mini-Shopify is deployed on Microsoft Azure App Service.

The deployed application uses PostgreSQL for relational
data and MongoDB Atlas for product reviews. Database
connections and application settings are configured
through Azure App Service environment variables.

GitHub Actions is used to automate application builds
and testing.

No database credentials or deployment secrets are
committed to the repository.

## Demo

1. Open the deployed Mini-Shopify application.
2. Create a shop with a name, description, and tags.
3. Add products with images, prices, and inventory quantities.
4. Browse the available shops and product catalogs.
5. Search for shops using names or tags.
6. Open a product's details page.
7. Submit a product review and rating.
8. Verify that the review persists after refreshing the page.
9. Demonstrate automated tests, GitHub Actions, and
   the Kanban board.

## Model UML

Only model classes appear here. Forms, services, controllers, and repositories are
intentionally omitted.

```mermaid
classDiagram
    class Shop {
        Long id
        String name
        String description
        String tags
    }
    class Product {
        Long id
        String name
        String description
        BigDecimal price
        int inventoryQuantity
        byte[] imageData
        String imageContentType
        Shop shop
    }
    Shop "1" <-- "0..*" Product : belongs to
```

## PostgreSQL database schema

Hibernate generates these tables from the entities. Physical column names use
Spring Boot's default naming strategy.

```mermaid
erDiagram
    SHOPS ||--o{ PRODUCTS : contains
    SHOPS {
        bigint id PK
        varchar100 name
        varchar1000 description
        varchar250 tags
    }
    PRODUCTS {
        bigint id PK
        varchar100 name
        varchar1000 description
        decimal12_2 price
        integer inventory_quantity
        blob image_data
        varchar30 image_content_type
        bigint shop_id FK
    }
```

All listed columns are non-null. IDs are generated by the database. A product
holds the foreign key `shop_id`; `Shop` has no collection field in this version.
Fetch a shop's products through `ProductRepository`.

## MongoDB Database

MongoDB Atlas is used to store customer product reviews.

Each review contains a product identifier, customer name,
rating, review content, and submission timestamp.

The product identifier associates each review with its
corresponding product stored in PostgreSQL.

## Next Steps

Although Mini-Shopify has reached its final milestone,
several improvements could be considered for future development:

- Introduce user authentication and role-based access control
  for merchants and customers.
- Implement merchant ownership and shop-specific permissions.
- Enhance product search with advanced filtering and sorting.
- Introduce verified customer reviews and review moderation.
- Integrate a secure payment gateway to support real-world
  transactions.
- Expand automated test coverage for additional edge cases
  and user interactions.
- Improve application scalability, monitoring, and performance.

These improvements are outside the scope of the final
milestone but represent potential directions for future
development.