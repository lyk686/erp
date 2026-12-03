package com.chengchuan.erp;

import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.test.context.DynamicPropertyRegistry;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.*;
import java.util.*;

/** 仅测试使用：建立独立随机 MySQL 库，禁止测试连接业务库。 */
final class TestDatabase {
    private static final String DATABASE =
            "chengchuan_erp_test_" + UUID.randomUUID().toString().replace("-", "");
    private static final String ADMIN_URL =
            System.getenv()
                    .getOrDefault(
                            "ERP_TEST_ADMIN_DB_URL",
                            "jdbc:mysql://127.0.0.1:3306/?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai");
    private static final String USER = System.getenv().getOrDefault("ERP_TEST_DB_USER", "root");
    private static final String PASSWORD =
            System.getenv().getOrDefault("ERP_TEST_DB_PASSWORD", "root");
    private final JdbcTemplate jdbc;

    TestDatabase(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    static void configure(DynamicPropertyRegistry registry) {
        try (Connection connection = DriverManager.getConnection(ADMIN_URL, USER, PASSWORD);
                Statement statement = connection.createStatement()) {
            statement.execute(
                    "CREATE DATABASE `"
                            + DATABASE
                            + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            statement.execute("USE `" + DATABASE + "`");
            ScriptUtils.executeSqlScript(
                    connection, new FileSystemResource(Path.of("..", "sql", "schema.sql")));
        } catch (SQLException exception) {
            throw new IllegalStateException("无法建立独立测试库，请检查本地MySQL或ERP_TEST_*配置", exception);
        }
        java.net.URI address = java.net.URI.create(ADMIN_URL.substring("jdbc:".length()));
        String jdbcUrl =
                "jdbc:"
                        + address.getScheme()
                        + "://"
                        + address.getRawAuthority()
                        + "/"
                        + DATABASE
                        + (address.getRawQuery() == null ? "" : "?" + address.getRawQuery());
        registry.add("spring.datasource.url", () -> jdbcUrl);
        registry.add("spring.datasource.username", () -> USER);
        registry.add("spring.datasource.password", () -> PASSWORD);
        registry.add("spring.sql.init.mode", () -> "never");
    }

    static void dispose() throws SQLException {
        if (!DATABASE.matches("chengchuan_erp_test_[a-f0-9]{32}"))
            throw new IllegalStateException("测试库名称不合法");
        try (Connection connection = DriverManager.getConnection(ADMIN_URL, USER, PASSWORD);
                Statement statement = connection.createStatement()) {
            statement.execute("DROP DATABASE `" + DATABASE + "`");
        }
    }

    List<Map<String, Object>> rows(String sql, Object... args) {
        return jdbc.queryForList(sql, args);
    }

    Map<String, Object> one(String sql, Object... args) {
        return rows(sql, args).get(0);
    }

    int update(String sql, Object... args) {
        return jdbc.update(sql, args);
    }

    long count(String sql, Object... args) {
        return Objects.requireNonNull(jdbc.queryForObject(sql, Long.class, args));
    }

    BigDecimal sum(String sql, Object... args) {
        return jdbc.queryForObject(sql, BigDecimal.class, args);
    }

    long insert(String sql, Object... args) {
        GeneratedKeyHolder key = new GeneratedKeyHolder();
        jdbc.update(
                connection -> {
                    PreparedStatement statement =
                            connection.prepareStatement(sql, new String[] {"id"});
                    for (int i = 0; i < args.length; i++) statement.setObject(i + 1, args[i]);
                    return statement;
                },
                key);
        return Objects.requireNonNull(key.getKey()).longValue();
    }

    static long n(Map<String, Object> row, String field) {
        return ((Number) row.get(field)).longValue();
    }
}
