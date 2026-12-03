package com.chengchuan.erp;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.nio.file.*;

class ArchitectureTest {
    @Test
    void controllersAndServicesDoNotExecuteSqlOrAcceptUntypedBusinessBodies() throws Exception {
        Path root = Path.of("src/main/java/com/chengchuan/erp");
        for (String folder : new String[] {"controller", "service"}) {
            try (var files = Files.walk(root.resolve(folder))) {
                for (Path path : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                    String source = Files.readString(path);
                    assertFalse(source.contains("JdbcTemplate"), path.toString());
                    assertFalse(
                            source.matches(
                                    "(?s).*\"(?:SELECT |UPDATE |INSERT INTO |DELETE FROM ).*"),
                            path.toString());
                    assertFalse(source.contains("@RequestBody Map"), path.toString());
                }
            }
        }
        assertFalse(Files.exists(root.resolve("bootstrap/DemoData.java")));
        assertFalse(Files.exists(root.resolve("common/Db.java")));
        assertFalse(Files.exists(Path.of("src/main/resources/schema.sql")));
        assertTrue(
                Files.readString(Path.of("src/main/resources/application.yml"))
                        .contains("mode: never"));
    }
}
