package com.group03.qa.steps.m3_sales;

import com.group03.qa.config.ConfigManager;
import org.junit.jupiter.api.Assumptions;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Back-dates a sale directly in the database, because no API or page can set the sold date.
 * Opt-in: scenarios that need it are skipped unless both properties are given:
 * -Ddb.mysql=path/to/mysql -Ddb.defaults=path/to/client-options.ini
 */
final class SalesDbSeeder {

    private static final DateTimeFormatter SQL_UTC =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneOffset.UTC);

    private SalesDbSeeder() {
    }

    static void requireDatabaseAccess() {
        Assumptions.assumeTrue(
                !ConfigManager.get("db.mysql").isBlank() && !ConfigManager.get("db.defaults").isBlank(),
                "Skipped: back-dating sales needs -Ddb.mysql and -Ddb.defaults");
    }

    static void setSoldAt(long saleId, Instant soldAt) {
        String sql = "UPDATE sales SET sold_at='" + SQL_UTC.format(soldAt) + "' WHERE id=" + saleId;
        try {
            Process process = new ProcessBuilder(
                    ConfigManager.get("db.mysql"),
                    "--defaults-file=" + ConfigManager.get("db.defaults"),
                    "qa_training_app", "-e", sql)
                    .inheritIO()
                    .start();
            if (process.waitFor() != 0) {
                throw new IllegalStateException("Failed to back-date sale " + saleId);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not run the mysql client", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while back-dating sale " + saleId, e);
        }
    }
}
