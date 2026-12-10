package org.example.minishopify;

import java.io.IOException;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import org.example.minishopify.model.Product;
import org.example.minishopify.model.Shop;
import org.hibernate.SessionFactory;
import org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ModelSchemaTest {
    @Test
    void versionedPostgresqlSchemaMatchesHibernateMappings() throws IOException {
        StringWriter ddl = new StringWriter();
        Configuration configuration = new Configuration()
                .addAnnotatedClass(Shop.class)
                .addAnnotatedClass(Product.class)
                .setPhysicalNamingStrategy(new CamelCaseToUnderscoresNamingStrategy())
                .setProperty("hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect")
                .setProperty("hibernate.boot.allow_jdbc_metadata_access", "false")
                .setProperty("jakarta.persistence.schema-generation.database.action", "none")
                .setProperty("jakarta.persistence.schema-generation.scripts.action", "create")
                .setProperty("hibernate.hbm2ddl.schema-generation.script.append", "false")
                .setProperty("hibernate.format_sql", "true");
        configuration.getProperties().put(
                "jakarta.persistence.schema-generation.scripts.create-target", ddl);

        // Generate PostgreSQL DDL without connecting to a database.
        try (SessionFactory ignored = configuration.buildSessionFactory()) {
            // Building the factory runs Hibernate's schema script exporter.
        }

        String generated = ddl.toString().strip() + System.lineSeparator();
        Files.createDirectories(Path.of("target"));
        Files.writeString(Path.of("target", "generated-postgresql-schema.sql"), generated);
        Path snapshot = Path.of("schema and uml", "postgresql-schema.sql");
        if (Boolean.getBoolean("schema.update")) {
            Files.writeString(snapshot, generated);
        }
        assertEquals(normalize(Files.readString(snapshot)), normalize(generated),
                "ORM mappings changed. Review target/generated-postgresql-schema.sql, "
                        + "then regenerate the snapshot with -Dtest=ModelSchemaTest -Dschema.update=true test "
                        + "and update the diagrams.");
    }

    private String normalize(String sql) {
        return sql.replaceAll("\\s+", " ").trim();
    }
}
